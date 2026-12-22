package com.example.data

import android.content.Context
import com.example.security.SecurityGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

enum class FileCategory(val label: String) {
    ALL("All"),
    PYTHON("Python"),
    PROTO("Protobuf"),
    HTML("HTML"),
    DATA("Config"),
}

data class ProjectFile(
    val name: String,
    val category: FileCategory,
    val sizeBytes: Long,
    val lineCount: Int,
    val summary: String,
)

class VaultFilesRepository(private val context: Context) {

    @Volatile
    private var unlockedBytes: Map<String, ByteArray>? = null

    @Volatile
    private var cachedList: List<ProjectFile>? = null

    fun isUnlocked(): Boolean = unlockedBytes != null

    suspend fun unlockForAdmin(): Result<List<ProjectFile>> = withContext(Dispatchers.IO) {
        try {
            val zipBytes = SecurityGuard.decryptVaultBytes(context)
            val entries = linkedMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && !entry.name.contains("..") && !entry.name.startsWith("/")) {
                        entries[entry.name] = zis.readBytes()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            zipBytes.fill(0)
            unlockedBytes = entries
            val list = entries.map { (name, bytes) ->
                val text = bytes.toString(Charsets.UTF_8)
                val lines = text.count { it == '\n' } + 1
                ProjectFile(
                    name = name,
                    category = categorize(name),
                    sizeBytes = bytes.size.toLong(),
                    lineCount = lines,
                    summary = describeFile(name),
                )
            }.sortedWith(compareBy({ it.category.ordinal }, { it.name.lowercase() }))
            cachedList = list
            Result.success(list)
        } catch (e: Exception) {
            clearCache()
            Result.failure(e)
        }
    }

    fun listFiles(): List<ProjectFile> = cachedList.orEmpty()

    suspend fun readFileContent(fileName: String, maxChars: Int = 120_000): String =
        withContext(Dispatchers.IO) {
            val bytes = unlockedBytes?.get(fileName) ?: return@withContext "// Vault locked — Admin access required."
            val text = bytes.toString(Charsets.UTF_8)
            if (text.length > maxChars) {
                text.take(maxChars) + "\n\n// ... preview truncated (${bytes.size} bytes total) ..."
            } else {
                text
            }
        }

    fun getRawHtml(fileName: String): String? {
        val bytes = unlockedBytes?.get(fileName) ?: return null
        return bytes.toString(Charsets.UTF_8)
    }

    fun clearCache() {
        unlockedBytes?.values?.forEach { it.fill(0) }
        unlockedBytes = null
        cachedList = null
    }

    private fun categorize(name: String): FileCategory {
        val lower = name.lowercase()
        return when {
            lower.endsWith("_pb2.py") -> FileCategory.PROTO
            lower.endsWith(".py") -> FileCategory.PYTHON
            lower.endsWith(".html") -> FileCategory.HTML
            else -> FileCategory.DATA
        }
    }

    private fun describeFile(name: String): String = when (name) {
        "app.py" -> "Flask backend server, key auth, admin APIs & sockets"
        "br_engine.py" -> "Core BR match engine & session dispatcher"
        "guest_generator.py" -> "Guest account generator & device profile helper"
        "message_ids.py" -> "Protocol message ID registry constants"
        "RXT_X.py" -> "RXT protocol helper module X"
        "RXT_XT.py" -> "RXT protocol helper module XT"
        "StartMatch_pb2.py" -> "Protobuf schema for match start requests"
        "reqClan_pb2.py" -> "Protobuf schema for clan request payloads"
        "infoClan_pb2.py" -> "Protobuf schema for clan info responses"
        "RXTFF_pb2.py" -> "Protobuf bindings for RXTFF messages"
        "RXTTeam_pb2.py" -> "Protobuf bindings for RXTTeam packets"
        "thunderFF_pb2.py" -> "Protobuf bindings for ThunderFF frames"
        "dashboard.html" -> "Operator control dashboard web interface"
        "admin.html" -> "Server-side admin management web console"
        "login.html" -> "Web portal login screen template"
        "index.html" -> "Landing page HTML template"
        "requirements.txt" -> "Python pip dependencies manifest"
        "clan_history.json" -> "Clan glory sync history snapshot"
        "clan_state.json" -> "Tracked clan account state IDs"
        "devices.json" -> "Sanitized device profiles (IPs & IDs redacted)"
        "token_cache.json" -> "Sanitized cache structure (tokens & secrets redacted)"
        else -> "Encrypted vault resource"
    }
}
