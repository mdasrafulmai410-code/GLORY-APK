package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DeviceNetworkSnapshot(
    val connected: Boolean,
    val transport: String,
    val latencyMs: Long,
    val probeStatus: String,
    val freeStorageMb: Long,
    val totalStorageMb: Long,
)

class LocalGloryEngine(context: Context) {

    private val appContext = context.applicationContext
    private val workspaceDir = File(appContext.filesDir, "foysal_glory").apply { mkdirs() }
    private val sessionFile = File(workspaceDir, "runtime_state.json")
    private val historyFile = File(workspaceDir, "session_history.json")
    private val logFile = File(workspaceDir, "console_log.txt")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    val workspacePath: String get() = workspaceDir.absolutePath

    fun ensureWorkspaceInitialized(): List<String> {
        val created = mutableListOf<String>()
        if (!sessionFile.exists()) {
            val initObj = JSONObject()
                .put("engine", "foysal_local_on_device")
                .put("status", "IDLE")
                .put("startedAt", JSONObject.NULL)
                .put("cycles", 0)
            sessionFile.writeText(initObj.toString(2))
            created.add(sessionFile.name)
        }
        if (!historyFile.exists()) {
            historyFile.writeText("[]")
            created.add(historyFile.name)
        }
        if (!logFile.exists()) {
            logFile.writeText("")
            created.add(logFile.name)
        }
        return created
    }

    fun listWorkspaceFiles(): List<Pair<String, Long>> {
        return workspaceDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedBy { it.name }
            ?.map { it.name to it.length() }
            .orEmpty()
    }

    fun appendLocalLog(line: String) {
        try {
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            if (logFile.length() > 512_000L) {
                logFile.writeText("")
            }
            logFile.appendText("[$stamp] $line\n")
        } catch (_: Exception) {
            // Best-effort local log persistence
        }
    }

    fun recordCycleSnapshot(snapshot: DeviceNetworkSnapshot, cycle: Int) {
        try {
            val stateObj = JSONObject()
                .put("engine", "foysal_local_on_device")
                .put("status", if (snapshot.connected) "ACTIVE" else "NO_INTERNET")
                .put("updatedAt", System.currentTimeMillis())
                .put("cycles", cycle)
                .put("transport", snapshot.transport)
                .put("latencyMs", snapshot.latencyMs)
                .put("freeStorageMb", snapshot.freeStorageMb)
            sessionFile.writeText(stateObj.toString(2))

            val arr = try {
                JSONArray(historyFile.readText())
            } catch (_: Exception) {
                JSONArray()
            }
            arr.put(
                JSONObject()
                    .put("t", System.currentTimeMillis())
                    .put("cycle", cycle)
                    .put("transport", snapshot.transport)
                    .put("latencyMs", snapshot.latencyMs)
                    .put("ok", snapshot.connected),
            )
            // Keep latest 50 snapshots in local storage
            val trimmed = JSONArray()
            val startIdx = (arr.length() - 50).coerceAtLeast(0)
            for (i in startIdx until arr.length()) trimmed.put(arr.get(i))
            historyFile.writeText(trimmed.toString())
        } catch (_: Exception) {
            // Ignore write race errors
        }
    }

    fun readStoredCycles(): Int {
        return try {
            JSONObject(sessionFile.readText()).optInt("cycles", 0)
        } catch (_: Exception) {
            0
        }
    }

    fun resetWorkspace() {
        try {
            logFile.writeText("")
            historyFile.writeText("[]")
            sessionFile.writeText(
                JSONObject()
                    .put("engine", "foysal_local_on_device")
                    .put("status", "IDLE")
                    .put("cycles", 0)
                    .toString(2),
            )
        } catch (_: Exception) {
        }
    }

    suspend fun inspectNetworkAndStorage(): DeviceNetworkSnapshot = withContext(Dispatchers.IO) {
        val (freeMb, totalMb) = readStorageStats()
        val transport = detectTransportType()
        if (transport == "OFFLINE") {
            return@withContext DeviceNetworkSnapshot(
                connected = false,
                transport = transport,
                latencyMs = -1L,
                probeStatus = "No active internet",
                freeStorageMb = freeMb,
                totalStorageMb = totalMb,
            )
        }

        val start = System.currentTimeMillis()
        val probeResult = try {
            val req = Request.Builder()
                .url("https://clients3.google.com/generate_204")
                .head()
                .build()
            httpClient.newCall(req).execute().use { res ->
                val elapsed = System.currentTimeMillis() - start
                Triple(res.isSuccessful || res.code == 204, elapsed, "HTTP ${res.code}")
            }
        } catch (e: Exception) {
            Triple(false, System.currentTimeMillis() - start, e.message ?: "Probe failed")
        }

        DeviceNetworkSnapshot(
            connected = probeResult.first,
            transport = transport,
            latencyMs = probeResult.second,
            probeStatus = probeResult.third,
            freeStorageMb = freeMb,
            totalStorageMb = totalMb,
        )
    }

    private fun detectTransportType(): String {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "OFFLINE"
        val network = cm.activeNetwork ?: return "OFFLINE"
        val caps = cm.getNetworkCapabilities(network) ?: return "OFFLINE"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Online"
        }
    }

    private fun readStorageStats(): Pair<Long, Long> {
        return try {
            val stat = StatFs(workspaceDir.absolutePath)
            val freeMb = (stat.availableBytes / (1024L * 1024L))
            val totalMb = (stat.totalBytes / (1024L * 1024L))
            freeMb to totalMb
        } catch (_: Exception) {
            0L to 0L
        }
    }
}
