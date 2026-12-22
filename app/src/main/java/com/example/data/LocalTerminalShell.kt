package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import com.example.ui.LogKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TerminalOutput(
    val lines: List<Pair<String, LogKind>>,
    val clearRequested: Boolean = false,
    val openPortalRequested: Boolean = false,
    val openAdminRequested: Boolean = false,
    val openServerDialogRequested: Boolean = false,
    val startEngineRequested: Boolean = false,
    val stopEngineRequested: Boolean = false,
    val restartEngineRequested: Boolean = false,
)

class LocalTerminalShell(
    private val context: Context,
    private val localEngine: LocalGloryEngine,
    private val serverClient: ServerClient,
) {
    private val workspaceRoot: File = File(context.filesDir, "foysal_glory").apply { mkdirs() }
    private val startedAtMs: Long = System.currentTimeMillis()

    val promptPrefix: String = "foysal@android:~/foysal_glory $"

    private fun resolveSafeFile(rawName: String): File? {
        val cleaned = rawName.trim().removePrefix("./")
        if (cleaned.isEmpty() || cleaned.contains("..") || cleaned.startsWith("/") || cleaned.contains("\\")) {
            return null
        }
        val candidate = File(workspaceRoot, cleaned).canonicalFile
        val rootCanonical = workspaceRoot.canonicalFile
        return if (candidate.path.startsWith(rootCanonical.path + File.separator)) candidate else null
    }

    suspend fun execute(
        rawInput: String,
        serverUrl: String,
        deviceName: String,
        deviceId: String,
        isAdmin: Boolean,
        isEngineStarted: Boolean,
        commandHistory: List<String>,
        vaultFileList: List<ProjectFile>,
    ): TerminalOutput {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return TerminalOutput(emptyList())

        val parts = trimmed.split("\\s+".toRegex(), limit = 2)
        val cmd = parts[0].lowercase(Locale.US)
        val arg = parts.getOrNull(1)?.trim().orEmpty()

        return when (cmd) {
            "clear", "cls" -> TerminalOutput(emptyList(), clearRequested = true)
            "help", "?" -> helpOutput(isAdmin)
            "pwd" -> out("/data/data/${context.packageName}/files/foysal_glory", LogKind.DATA)
            "whoami" -> out(
                listOf(
                    "user   : ${if (isAdmin) "admin" else "foysal-user"}" to LogKind.SUCCESS,
                    "device : $deviceName" to LogKind.DATA,
                    "id     : $deviceId" to LogKind.DATA,
                ),
            )
            "date" -> out(SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US).format(Date()), LogKind.DATA)
            "uptime" -> {
                val secs = (System.currentTimeMillis() - startedAtMs) / 1000L
                val h = secs / 3600
                val m = (secs % 3600) / 60
                val s = secs % 60
                out(String.format(Locale.US, "up %02d:%02d:%02d — local workspace active", h, m, s), LogKind.DATA)
            }
            "uname" -> out(
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) ${Build.MANUFACTURER} ${Build.MODEL} ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"}",
                LogKind.DATA,
            )
            "df" -> storageOutput()
            "free" -> memoryOutput()
            "ls", "dir" -> listWorkspaceOutput()
            "mkdir" -> mkdirOutput(arg)
            "touch" -> touchOutput(arg)
            "rm" -> removeOutput(arg)
            "cat" -> catWorkspaceOutput(arg, isAdmin)
            "echo" -> echoOutput(arg)
            "history" -> {
                if (commandHistory.isEmpty()) {
                    out("No commands recorded yet.", LogKind.WARN)
                } else {
                    TerminalOutput(commandHistory.takeLast(15).mapIndexed { i, c -> "  ${i + 1}  $c" to LogKind.DATA })
                }
            }
            "net", "ip" -> networkOutput()
            "ping" -> {
                if (!isEngineStarted) {
                    out("LOCKED: Press START first to unlock Ping & Live Portal.", LogKind.WARN)
                } else {
                    pingBackendOutput(serverUrl, isAdmin)
                }
            }
            "curl" -> {
                if (!isEngineStarted) {
                    out("LOCKED: Press START first to run network requests.", LogKind.WARN)
                } else if (arg.isEmpty() && !isAdmin) {
                    curlOutput(serverUrl, hideUrl = true)
                } else {
                    curlOutput(arg.ifEmpty { serverUrl }, hideUrl = !isAdmin && arg.isEmpty())
                }
            }
            "portal", "web" -> {
                if (!isEngineStarted) {
                    out("LOCKED: Press START first to open the Live Portal.", LogKind.WARN)
                } else {
                    TerminalOutput(
                        listOf("Opening protected live portal..." to LogKind.INFO),
                        openPortalRequested = true,
                    )
                }
            }
            "admin" -> TerminalOutput(
                listOf("Opening Admin Panel..." to LogKind.INFO),
                openAdminRequested = true,
            )
            "server" -> {
                if (arg.isEmpty()) {
                    TerminalOutput(
                        listOf(
                            (if (isAdmin) "Opening Admin gateway settings..." else "Gateway address is protected by Admin.") to LogKind.INFO,
                        ),
                        openServerDialogRequested = true,
                    )
                } else {
                    out(
                        if (isAdmin) "Tip: Tap the status pill in the header to save '$arg'."
                        else "Permission denied: only Admin can change the gateway.",
                        LogKind.WARN,
                    )
                }
            }
            "start" -> TerminalOutput(emptyList(), startEngineRequested = true)
            "stop", "pause" -> TerminalOutput(emptyList(), stopEngineRequested = true)
            "restart" -> TerminalOutput(emptyList(), restartEngineRequested = true)
            "vault" -> {
                if (!isAdmin) {
                    out("Permission denied: vault is encrypted and restricted to Admin Panel.", LogKind.ERROR)
                } else {
                    TerminalOutput(
                        listOf("Encrypted vault (${vaultFileList.size} files unlocked in RAM):" to LogKind.INFO) +
                            vaultFileList.map { "  ${it.name} [${it.category.label}] ${it.sizeBytes}B" to LogKind.DATA },
                    )
                }
            }
            "python", "python3", "pip", "pip3" -> out(
                listOf(
                    "$cmd: CPython runtime is not bundled inside this APK." to LogKind.WARN,
                    "Tap START, then use 'ping' or 'portal' to access the protected live gateway." to LogKind.INFO,
                    "Or run Python inside Termux on your phone (Admin → Vault has the pip command)." to LogKind.DATA,
                ),
            )
            else -> out(
                "sh: $cmd: command not found — type 'help' or tap a quick key above.",
                LogKind.ERROR,
            )
        }
    }

    private fun helpOutput(isAdmin: Boolean): TerminalOutput {
        val lines = mutableListOf(
            "Foysal Glory Android Shell — built-in commands:" to LogKind.INFO,
            "  ls / dir         List local workspace files" to LogKind.DATA,
            "  pwd              Print working directory" to LogKind.DATA,
            "  cat <file>       View a local workspace file" to LogKind.DATA,
            "  echo <t> [> f]   Print text or write to workspace file" to LogKind.DATA,
            "  touch / mkdir    Create file or folder in workspace" to LogKind.DATA,
            "  rm <file>        Delete file from workspace" to LogKind.DATA,
            "  df -h / free -m  Show phone storage & RAM" to LogKind.DATA,
            "  uname / whoami   Device, OS & user info" to LogKind.DATA,
            "  net / ip         Network transport & latency check" to LogKind.DATA,
            "  ping             Ping live Glory backend" to LogKind.DATA,
            "  curl <url>       HTTP GET request via phone internet" to LogKind.DATA,
            "  portal           Open live Glory website in-app" to LogKind.DATA,
            "  start/stop/clear Control monitor & terminal" to LogKind.DATA,
            "  history          Show recent commands" to LogKind.DATA,
            "  admin            Open protected Admin Panel" to LogKind.DATA,
        )
        if (isAdmin) {
            lines.add("  vault            List decrypted vault files (Admin)" to LogKind.SUCCESS)
        }
        return TerminalOutput(lines)
    }

    private fun storageOutput(): TerminalOutput {
        return try {
            val stat = StatFs(workspaceRoot.absolutePath)
            val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
            val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            val usedGb = (totalGb - freeGb).coerceAtLeast(0.0)
            out(
                String.format(
                    Locale.US,
                    "Filesystem      Size   Used  Avail  Mount\n/data/user      %.1fG  %.1fG  %.1fG  ~/foysal_glory",
                    totalGb, usedGb, freeGb,
                ),
                LogKind.DATA,
            )
        } catch (e: Exception) {
            out("df error: ${e.message}", LogKind.ERROR)
        }
    }

    private fun memoryOutput(): TerminalOutput {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val totalMb = info.totalMem / (1024L * 1024L)
        val availMb = info.availMem / (1024L * 1024L)
        val rt = Runtime.getRuntime()
        val appUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
        return out(
            "Device RAM: ${totalMb - availMb}MB / ${totalMb}MB used (${availMb}MB free)\nApp Heap  : ${appUsedMb}MB used",
            LogKind.DATA,
        )
    }

    private fun listWorkspaceOutput(): TerminalOutput {
        localEngine.ensureWorkspaceInitialized()
        val entries = workspaceRoot.listFiles()?.sortedBy { it.name }.orEmpty()
        if (entries.isEmpty()) return out("(empty workspace)", LogKind.WARN)
        val lines = entries.map { f ->
            val type = if (f.isDirectory) "dir " else "file"
            val sz = if (f.isDirectory) "-" else "${f.length()}B"
            String.format(Locale.US, "%s  %8s  %s", type, sz, f.name) to LogKind.DATA
        }
        return TerminalOutput(listOf("~/foysal_glory (${entries.size} items):" to LogKind.INFO) + lines)
    }

    private fun mkdirOutput(arg: String): TerminalOutput {
        if (arg.isEmpty()) return out("usage: mkdir <folder_name>", LogKind.WARN)
        val target = resolveSafeFile(arg) ?: return out("mkdir: invalid path '$arg'", LogKind.ERROR)
        return if (target.exists()) {
            out("mkdir: '$arg' already exists", LogKind.WARN)
        } else if (target.mkdirs()) {
            out("created dir: ${target.name}", LogKind.SUCCESS)
        } else {
            out("mkdir: failed to create '$arg'", LogKind.ERROR)
        }
    }

    private fun touchOutput(arg: String): TerminalOutput {
        if (arg.isEmpty()) return out("usage: touch <filename>", LogKind.WARN)
        val target = resolveSafeFile(arg) ?: return out("touch: invalid path '$arg'", LogKind.ERROR)
        return try {
            target.parentFile?.mkdirs()
            if (!target.exists()) target.createNewFile() else target.setLastModified(System.currentTimeMillis())
            out("ready: ${target.name}", LogKind.SUCCESS)
        } catch (e: Exception) {
            out("touch: ${e.message}", LogKind.ERROR)
        }
    }

    private fun removeOutput(arg: String): TerminalOutput {
        if (arg.isEmpty()) return out("usage: rm <filename>", LogKind.WARN)
        val target = resolveSafeFile(arg) ?: return out("rm: invalid path '$arg'", LogKind.ERROR)
        return if (!target.exists()) {
            out("rm: '$arg': No such file", LogKind.ERROR)
        } else if (target.deleteRecursively()) {
            out("removed: ${target.name}", LogKind.SUCCESS)
        } else {
            out("rm: failed to delete '$arg'", LogKind.ERROR)
        }
    }

    private suspend fun catWorkspaceOutput(arg: String, isAdmin: Boolean): TerminalOutput =
        withContext(Dispatchers.IO) {
            if (arg.isEmpty()) return@withContext out("usage: cat <filename>", LogKind.WARN)
            val target = resolveSafeFile(arg)
            if (target == null || !target.exists() || !target.isFile) {
                return@withContext if (!isAdmin && (arg.endsWith(".py") || arg.endsWith(".html"))) {
                    out("cat: '$arg': Access denied (encrypted vault files are Admin-only).", LogKind.ERROR)
                } else {
                    out("cat: '$arg': No such file in ~/foysal_glory", LogKind.ERROR)
                }
            }
            val text = target.readText().take(8_000)
            val lines = text.lines().take(30)
            TerminalOutput(
                listOf("--- ${target.name} (${target.length()}B) ---" to LogKind.INFO) +
                    lines.map { it to LogKind.DATA },
            )
        }

    private fun echoOutput(arg: String): TerminalOutput {
        val redirIdx = arg.indexOf('>')
        if (redirIdx < 0) return out(arg, LogKind.DATA)
        val text = arg.substring(0, redirIdx).trim().trim('"', '\'')
        val fileName = arg.substring(redirIdx + 1).trim()
        val target = resolveSafeFile(fileName) ?: return out("echo: invalid target '$fileName'", LogKind.ERROR)
        return try {
            target.parentFile?.mkdirs()
            target.writeText(text + "\n")
            out("wrote ${text.length} chars to ${target.name}", LogKind.SUCCESS)
        } catch (e: Exception) {
            out("echo: ${e.message}", LogKind.ERROR)
        }
    }

    private suspend fun networkOutput(): TerminalOutput {
        val snap = localEngine.inspectNetworkAndStorage()
        return if (snap.connected) {
            out(
                "Network: ${snap.transport} • Online (${snap.latencyMs} ms, ${snap.probeStatus}) • Free storage: ${snap.freeStorageMb}MB",
                LogKind.SUCCESS,
            )
        } else {
            out("Network: ${snap.transport} • ${snap.probeStatus} • Free storage: ${snap.freeStorageMb}MB", LogKind.WARN)
        }
    }

    private suspend fun pingBackendOutput(serverUrl: String, @Suppress("UNUSED_PARAMETER") isAdmin: Boolean): TerminalOutput {
        val pingRes = serverClient.ping(serverUrl)
        val res = if (pingRes.ok) pingRes else serverClient.get(serverUrl, "/")
        return if (res.ok) {
            out("PONG from protected gateway — HTTP ${res.statusCode} (${res.latencyMs} ms)", LogKind.SUCCESS)
        } else {
            out("PING failed for protected gateway — ${res.error ?: "unreachable"} (${res.latencyMs} ms)", LogKind.ERROR)
        }
    }

    private suspend fun curlOutput(rawUrl: String, hideUrl: Boolean): TerminalOutput {
        val url = serverClient.normalizeBaseUrl(rawUrl)
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return out("curl: only http:// and https:// URLs are allowed.", LogKind.ERROR)
        }
        val res = serverClient.get(url, "/")
        return if (res.ok) {
            val preview = res.body.take(700).lines().take(18)
            val header = if (hideUrl) {
                "HTTP ${res.statusCode} • ${res.latencyMs} ms • ${res.body.length} bytes (protected gateway)"
            } else {
                "HTTP ${res.statusCode} • ${res.latencyMs} ms • ${res.body.length} bytes"
            }
            TerminalOutput(
                listOf(header to LogKind.SUCCESS) +
                    preview.map { it to LogKind.DATA },
            )
        } else {
            out("curl failed: ${res.error ?: "HTTP ${res.statusCode}"} (${res.latencyMs} ms)", LogKind.ERROR)
        }
    }

    private fun out(message: String, kind: LogKind): TerminalOutput =
        TerminalOutput(listOf(message to kind))

    private fun out(lines: List<Pair<String, LogKind>>): TerminalOutput =
        TerminalOutput(lines)
}
