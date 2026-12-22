package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.BuildConfig
import com.example.security.SecurePrefs
import com.example.security.SecurityGuard
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Locale

const val DEFAULT_TELEGRAM_URL = "https://t.me/cf0122"
const val DEFAULT_BRAND_TITLE = "FOYSAL GLORY PRO"
val DEFAULT_SERVER_URL: String
    get() = SecurityGuard.decodeProtectedGatewayUrl()

data class LicenseKey(
    val code: String,
    val label: String = "",
    val expiresAtMs: Long? = null, // null = lifetime
    val maxDevices: Int = 1,
    val isBanned: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val boundDeviceIds: List<String> = emptyList(),
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        return expiresAtMs != null && nowMs > expiresAtMs
    }
}

data class DeviceUser(
    val deviceId: String,
    val deviceName: String,
    val activeKey: String? = null,
    val firstSeenMs: Long = System.currentTimeMillis(),
    val lastSeenMs: Long = System.currentTimeMillis(),
    val isBanned: Boolean = false,
    val note: String = "",
)

data class AppUpdateConfig(
    val enabled: Boolean = false,
    val forceUpdate: Boolean = false,
    val versionName: String = BuildConfig.VERSION_NAME,
    val title: String = "New Update Available",
    val message: String = "A new version of Foysal Glory is available. Join our Telegram channel to download the latest APK.",
    val downloadUrl: String = DEFAULT_TELEGRAM_URL,
)

data class AppSettings(
    val telegramUrl: String = DEFAULT_TELEGRAM_URL,
    val brandTitle: String = DEFAULT_BRAND_TITLE,
    val serverUrl: String = DEFAULT_SERVER_URL,
    val adminPasswordHash: String = SecurityGuard.INITIAL_ADMIN_HASH,
)

sealed interface KeyVerifyResult {
    data class Success(val key: LicenseKey) : KeyVerifyResult
    data class Error(val message: String) : KeyVerifyResult
}

class AccessStore(private val context: Context) {

    private val prefs = SecurePrefs(context)

    val currentDeviceName: String = buildDeviceName()
    val currentDeviceId: String = buildDeviceId(context)

    private fun buildDeviceName(): String {
        val mfg = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.startsWith(mfg, ignoreCase = true) -> model
            mfg.isNotEmpty() -> "$mfg $model"
            model.isNotEmpty() -> model
            else -> "Android Device"
        }
    }

    @SuppressLint("HardwareIds")
    private fun buildDeviceId(context: Context): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID,
        ).orEmpty()
        val raw = "${androidId}_${Build.BOARD}_${Build.HARDWARE}_${Build.MODEL}"
        return "FYD-" + SecurityGuard.sha256Hex(raw).take(12).uppercase(Locale.US)
    }

    // ---- Keys ----

    fun loadKeys(): List<LicenseKey> {
        val raw = prefs.getString(KEY_LICENSES, "[]")
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val boundArr = o.optJSONArray("bound") ?: JSONArray()
                    val bound = buildList {
                        for (j in 0 until boundArr.length()) {
                            val d = boundArr.optString(j)
                            if (d.isNotBlank()) add(d)
                        }
                    }
                    add(
                        LicenseKey(
                            code = o.optString("code"),
                            label = o.optString("label"),
                            expiresAtMs = if (o.isNull("expiresAtMs")) null else o.optLong("expiresAtMs"),
                            maxDevices = o.optInt("maxDevices", 1).coerceAtLeast(1),
                            isBanned = o.optBoolean("isBanned", false),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            boundDeviceIds = bound,
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveKeys(keys: List<LicenseKey>) {
        val arr = JSONArray()
        keys.forEach { k ->
            val bound = JSONArray()
            k.boundDeviceIds.forEach { bound.put(it) }
            val o = JSONObject()
                .put("code", k.code)
                .put("label", k.label)
                .put("expiresAtMs", k.expiresAtMs ?: JSONObject.NULL)
                .put("maxDevices", k.maxDevices)
                .put("isBanned", k.isBanned)
                .put("createdAtMs", k.createdAtMs)
                .put("bound", bound)
            arr.put(o)
        }
        prefs.putString(KEY_LICENSES, arr.toString())
    }

    fun generateRandomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sr = SecureRandom()
        fun block(len: Int) = buildString(len) {
            repeat(len) { append(alphabet[sr.nextInt(alphabet.length)]) }
        }
        return "FYSL-${block(4)}-${block(4)}"
    }

    fun createKey(
        customCode: String,
        label: String,
        durationDays: Int?, // null = lifetime
        maxDevices: Int,
    ): Result<LicenseKey> {
        val code = customCode.trim().uppercase(Locale.US).ifEmpty { generateRandomCode() }
        val existing = loadKeys().toMutableList()
        if (existing.any { it.code.equals(code, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Key '$code' already exists."))
        }
        val now = System.currentTimeMillis()
        val expiresAt = durationDays?.let { now + it.toLong() * 86_400_000L }
        val created = LicenseKey(
            code = code,
            label = label.trim(),
            expiresAtMs = expiresAt,
            maxDevices = maxDevices.coerceIn(1, 50),
            isBanned = false,
            createdAtMs = now,
            boundDeviceIds = emptyList(),
        )
        existing.add(0, created)
        saveKeys(existing)
        return Result.success(created)
    }

    fun updateKey(updated: LicenseKey) {
        val list = loadKeys().map {
            if (it.code.equals(updated.code, ignoreCase = true)) updated else it
        }
        saveKeys(list)
    }

    fun deleteKey(code: String) {
        val list = loadKeys().filterNot { it.code.equals(code, ignoreCase = true) }
        saveKeys(list)
        val users = loadUsers().map {
            if (it.activeKey.equals(code, ignoreCase = true)) it.copy(activeKey = null) else it
        }
        saveUsers(users)
        if (getSavedActiveKey().equals(code, ignoreCase = true)) {
            clearSavedActiveKey()
        }
    }

    // ---- Users / Devices ----

    fun loadUsers(): List<DeviceUser> {
        val raw = prefs.getString(KEY_USERS, "[]")
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        DeviceUser(
                            deviceId = o.optString("deviceId"),
                            deviceName = o.optString("deviceName"),
                            activeKey = if (o.isNull("activeKey")) null else o.optString("activeKey").takeIf { it.isNotBlank() },
                            firstSeenMs = o.optLong("firstSeenMs", System.currentTimeMillis()),
                            lastSeenMs = o.optLong("lastSeenMs", System.currentTimeMillis()),
                            isBanned = o.optBoolean("isBanned", false),
                            note = o.optString("note"),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveUsers(users: List<DeviceUser>) {
        val arr = JSONArray()
        users.forEach { u ->
            arr.put(
                JSONObject()
                    .put("deviceId", u.deviceId)
                    .put("deviceName", u.deviceName)
                    .put("activeKey", u.activeKey ?: JSONObject.NULL)
                    .put("firstSeenMs", u.firstSeenMs)
                    .put("lastSeenMs", u.lastSeenMs)
                    .put("isBanned", u.isBanned)
                    .put("note", u.note),
            )
        }
        prefs.putString(KEY_USERS, arr.toString())
    }

    fun registerCurrentDevice() {
        val now = System.currentTimeMillis()
        val users = loadUsers().toMutableList()
        val idx = users.indexOfFirst { it.deviceId == currentDeviceId }
        if (idx >= 0) {
            users[idx] = users[idx].copy(
                deviceName = currentDeviceName,
                lastSeenMs = now,
            )
        } else {
            users.add(
                0,
                DeviceUser(
                    deviceId = currentDeviceId,
                    deviceName = currentDeviceName,
                    activeKey = null,
                    firstSeenMs = now,
                    lastSeenMs = now,
                    isBanned = false,
                    note = "This device",
                ),
            )
        }
        saveUsers(users)
    }

    fun updateUser(updated: DeviceUser) {
        val users = loadUsers().map {
            if (it.deviceId == updated.deviceId) updated else it
        }
        saveUsers(users)
    }

    fun deleteUser(deviceId: String) {
        val users = loadUsers().filterNot { it.deviceId == deviceId }
        saveUsers(users)
        val keys = loadKeys().map { key ->
            key.copy(boundDeviceIds = key.boundDeviceIds.filterNot { it == deviceId })
        }
        saveKeys(keys)
        if (deviceId == currentDeviceId) {
            clearSavedActiveKey()
        }
    }

    // ---- Active key & verification ----

    fun getSavedActiveKey(): String = prefs.getString(KEY_ACTIVE_LICENSE, "")

    fun clearSavedActiveKey() {
        prefs.remove(KEY_ACTIVE_LICENSE)
    }

    fun verifyAndBindKey(rawInput: String): KeyVerifyResult {
        val code = rawInput.trim().uppercase(Locale.US)
        if (code.isEmpty()) return KeyVerifyResult.Error("Please enter an access key.")

        val users = loadUsers().toMutableList()
        val currentUser = users.firstOrNull { it.deviceId == currentDeviceId }
        if (currentUser?.isBanned == true) {
            return KeyVerifyResult.Error("This device has been banned by the admin.")
        }

        val keys = loadKeys().toMutableList()
        val idx = keys.indexOfFirst { it.code.equals(code, ignoreCase = true) }
        if (idx < 0) {
            return KeyVerifyResult.Error("Invalid key. Tap GET KEY below to request access.")
        }
        val key = keys[idx]
        if (key.isBanned) {
            return KeyVerifyResult.Error("This key has been suspended by the admin.")
        }
        if (key.isExpired()) {
            return KeyVerifyResult.Error("This key has expired. Tap GET KEY for renewal.")
        }

        val alreadyBound = key.boundDeviceIds.contains(currentDeviceId)
        if (!alreadyBound && key.boundDeviceIds.size >= key.maxDevices) {
            return KeyVerifyResult.Error("Key device limit reached (${key.maxDevices}/${key.maxDevices}).")
        }

        val updatedKey = if (alreadyBound) {
            key
        } else {
            key.copy(boundDeviceIds = key.boundDeviceIds + currentDeviceId)
        }
        keys[idx] = updatedKey
        saveKeys(keys)

        val now = System.currentTimeMillis()
        val userIdx = users.indexOfFirst { it.deviceId == currentDeviceId }
        if (userIdx >= 0) {
            users[userIdx] = users[userIdx].copy(
                deviceName = currentDeviceName,
                activeKey = updatedKey.code,
                lastSeenMs = now,
            )
        } else {
            users.add(
                0,
                DeviceUser(
                    deviceId = currentDeviceId,
                    deviceName = currentDeviceName,
                    activeKey = updatedKey.code,
                    firstSeenMs = now,
                    lastSeenMs = now,
                ),
            )
        }
        saveUsers(users)
        prefs.putString(KEY_ACTIVE_LICENSE, updatedKey.code)
        return KeyVerifyResult.Success(updatedKey)
    }

    fun isCurrentKeyStillValid(): Boolean {
        val code = getSavedActiveKey()
        if (code.isEmpty()) return false
        val user = loadUsers().firstOrNull { it.deviceId == currentDeviceId }
        if (user?.isBanned == true) return false
        val key = loadKeys().firstOrNull { it.code.equals(code, ignoreCase = true) } ?: return false
        if (key.isBanned || key.isExpired()) return false
        return key.boundDeviceIds.contains(currentDeviceId)
    }

    // ---- Update announcement ----

    fun loadUpdateConfig(): AppUpdateConfig {
        val raw = prefs.getString(KEY_UPDATE_CONFIG, "")
        if (raw.isEmpty()) return AppUpdateConfig()
        return try {
            val o = JSONObject(raw)
            AppUpdateConfig(
                enabled = o.optBoolean("enabled", false),
                forceUpdate = o.optBoolean("forceUpdate", false),
                versionName = o.optString("versionName", BuildConfig.VERSION_NAME),
                title = o.optString("title", "New Update Available"),
                message = o.optString("message", "Join our Telegram channel to get the latest APK update."),
                downloadUrl = o.optString("downloadUrl", DEFAULT_TELEGRAM_URL).ifBlank { DEFAULT_TELEGRAM_URL },
            )
        } catch (_: Exception) {
            AppUpdateConfig()
        }
    }

    fun saveUpdateConfig(config: AppUpdateConfig) {
        val o = JSONObject()
            .put("enabled", config.enabled)
            .put("forceUpdate", config.forceUpdate)
            .put("versionName", config.versionName.trim())
            .put("title", config.title.trim())
            .put("message", config.message.trim())
            .put("downloadUrl", config.downloadUrl.trim().ifBlank { DEFAULT_TELEGRAM_URL })
        prefs.putString(KEY_UPDATE_CONFIG, o.toString())
    }

    // ---- App Settings & Admin Auth ----

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, "")
        if (raw.isEmpty()) return AppSettings()
        return try {
            val o = JSONObject(raw)
            val storedServer = o.optString("serverUrl", DEFAULT_SERVER_URL).ifBlank { DEFAULT_SERVER_URL }
            val migratedServer = if (storedServer == "http://127.0.0.1:20000") DEFAULT_SERVER_URL else storedServer
            AppSettings(
                telegramUrl = o.optString("telegramUrl", DEFAULT_TELEGRAM_URL).ifBlank { DEFAULT_TELEGRAM_URL },
                brandTitle = o.optString("brandTitle", DEFAULT_BRAND_TITLE).ifBlank { DEFAULT_BRAND_TITLE },
                serverUrl = migratedServer,
                adminPasswordHash = o.optString("adminPasswordHash", SecurityGuard.INITIAL_ADMIN_HASH)
                    .ifBlank { SecurityGuard.INITIAL_ADMIN_HASH },
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveSettings(settings: AppSettings) {
        val o = JSONObject()
            .put("telegramUrl", settings.telegramUrl.trim().ifBlank { DEFAULT_TELEGRAM_URL })
            .put("brandTitle", settings.brandTitle.trim().ifBlank { DEFAULT_BRAND_TITLE })
            .put("serverUrl", settings.serverUrl.trim().ifBlank { DEFAULT_SERVER_URL })
            .put("adminPasswordHash", settings.adminPasswordHash.ifBlank { SecurityGuard.INITIAL_ADMIN_HASH })
        prefs.putString(KEY_SETTINGS, o.toString())
    }

    fun verifyAdminPassword(password: String): Boolean {
        val currentHash = loadSettings().adminPasswordHash
        return SecurityGuard.verifyPassword(password, currentHash)
    }

    fun changeAdminPassword(currentPassword: String, newPassword: String): Result<Unit> {
        if (!verifyAdminPassword(currentPassword)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val trimmed = newPassword.trim()
        if (trimmed.length < 4) {
            return Result.failure(IllegalArgumentException("New password must be at least 4 characters."))
        }
        val updated = loadSettings().copy(adminPasswordHash = SecurityGuard.hashPassword(trimmed))
        saveSettings(updated)
        return Result.success(Unit)
    }

    companion object {
        private const val KEY_LICENSES = "licenses_json"
        private const val KEY_USERS = "users_json"
        private const val KEY_ACTIVE_LICENSE = "active_license_code"
        private const val KEY_UPDATE_CONFIG = "update_config_json"
        private const val KEY_SETTINGS = "app_settings_json"
    }
}
