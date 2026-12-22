package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.os.Debug
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.BuildConfig
import com.example.R
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class IntegrityReport(
    val ok: Boolean,
    val reasons: List<String>,
)

object SecurityGuard {

    private const val EXPECTED_PKG_PREFIX = "com.aistudio.foysalglory"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "foysal_glory_prefs_master_key"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_DEFAULT_ITERS = 12000
    private const val PBKDF2_KEY_BITS = 256

    // Salted PBKDF2-HMAC-SHA256 digest of the initial owner passcode (no plaintext stored)
    const val INITIAL_ADMIN_HASH =
        "pbkdf2\$12000\$oXz2BwOrfv2DFE1UNDwezA==\$D2mm8sG1MsV4R6n8uz0CkLaCJ9FYcERvtnBeXxeqXew="

    // Split & XOR-masked AES-256 vault key segments (reconstructed strictly at runtime for admin use)
    private fun partA(): ByteArray = byteArrayOf(32, 87, 71, 49, -27, -59, -70, -102, 95, -13, 46, -93, -75, 110, -93, 52)
    private fun partB(): ByteArray = byteArrayOf(115, -43, -81, 92, -90, -53, 116, -103, 27, 83, 59, -103, 32, -80, 92, 108)
    private fun maskA(): ByteArray = byteArrayOf(-116, -56, -64, -11, 14, -9, -55, 11, 27, -127, -100, -114, 42, -13, -127, -17)
    private fun maskB(): ByteArray = byteArrayOf(-42, -78, -27, 25, -79, -88, -122, -121, -82, -87, 120, 31, -31, 27, 33, 79)

    // XOR-masked default backend gateway URL (never stored as plaintext string literal in DEX)
    private fun encodedGatewayBytes(): ByteArray = byteArrayOf(
        50, 11, -48, -71, -99, 41, 23, 114, -28, -56, -75, -126, 119, 87, 7, -23, -59,
        -67, -115, 118, 92, 86, -66, -128, -94, -123, 115, 37, 19, -24, -60, -68, -107,
        113, 106, 28, -2, -99, -86, -100, 75, 43, 27, -16, -49, -11, 97, 85, 58,
    )

    fun decodeProtectedGatewayUrl(): String {
        val enc = encodedGatewayBytes()
        val out = ByteArray(enc.size)
        return try {
            for (i in enc.indices) {
                val mask = (i * 37 + 0x5A) and 0xFF
                out[i] = ((enc[i].toInt() and 0xFF) xor mask).toByte()
            }
            String(out, Charsets.UTF_8)
        } finally {
            out.fill(0)
            enc.fill(0)
        }
    }

    private fun hasHookingArtifacts(): Boolean {
        val suspects = arrayOf(
            "de.robv.android.xposed.XposedBridge",
            "com.saurik.substrate.MS$2",
        )
        for (cls in suspects) {
            try {
                Class.forName(cls)
                return true
            } catch (_: Throwable) {
                // Expected on clean devices
            }
        }
        return try {
            val maps = java.io.File("/proc/self/maps")
            if (maps.canRead()) {
                val text = maps.readText()
                text.contains("frida", ignoreCase = true) || text.contains("xposed", ignoreCase = true)
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    @Suppress("DEPRECATION")
    fun signingCertDigestShort(context: Context): String {
        return try {
            val pm = context.packageManager
            val certBytes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
                info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) "unknown"
            else MessageDigest.getInstance("SHA-256").digest(certBytes)
                .take(6).joinToString(":") { "%02X".format(it) }
        } catch (_: Exception) {
            "unknown"
        }
    }

    fun checkIntegrity(context: Context): IntegrityReport {
        val reasons = mutableListOf<String>()
        if (!context.packageName.startsWith(EXPECTED_PKG_PREFIX)) {
            reasons.add("Package mismatch detected")
        }
        val isDebuggableFlag = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!BuildConfig.DEBUG && isDebuggableFlag) {
            reasons.add("Tampered debuggable release binary")
        }
        if (!BuildConfig.DEBUG && (Debug.isDebuggerConnected() || Debug.waitingForDebugger())) {
            reasons.add("Active debugger attached")
        }
        if (!BuildConfig.DEBUG && hasHookingArtifacts()) {
            reasons.add("Runtime hooking framework detected")
        }
        return IntegrityReport(ok = reasons.isEmpty(), reasons = reasons)
    }

    fun hashPassword(password: String, iterations: Int = PBKDF2_DEFAULT_ITERS): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, PBKDF2_KEY_BITS)
        val hash = try {
            SecretKeyFactory.getInstance(PBKDF2_ALGO).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        return "pbkdf2\$$iterations\$$saltB64\$$hashB64"
    }

    fun verifyPassword(input: String, storedHash: String): Boolean {
        if (input.isEmpty()) return false
        val parts = storedHash.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = try {
            Base64.decode(parts[2], Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val expected = try {
            Base64.decode(parts[3], Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val spec = PBEKeySpec(input.toCharArray(), salt, iterations, expected.size * 8)
        val actual = try {
            SecretKeyFactory.getInstance(PBKDF2_ALGO).generateSecret(spec).encoded
        } catch (_: Exception) {
            return false
        } finally {
            spec.clearPassword()
        }
        return MessageDigest.isEqual(actual, expected)
    }

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun decryptVaultBytes(context: Context): ByteArray {
        val pA = partA()
        val pB = partB()
        val mA = maskA()
        val mB = maskB()
        val key = ByteArray(32)
        try {
            for (i in 0 until 16) {
                key[i] = (pA[i].toInt() xor mA[i].toInt()).toByte()
                key[i + 16] = (pB[i].toInt() xor mB[i].toInt()).toByte()
            }
            val payload = context.resources.openRawResource(R.raw.glory_vault).use { it.readBytes() }
            require(payload.size > GCM_IV_BYTES + 16) { "Corrupted vault payload" }
            val iv = payload.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            return cipher.doFinal(ciphertext)
        } finally {
            key.fill(0)
            pA.fill(0)
            pB.fill(0)
            mA.fill(0)
            mB.fill(0)
        }
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun encryptString(plain: String): String {
        val key = getOrCreateMasterKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decryptString(encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val data = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}

class SecurePrefs(context: Context, prefsName: String = "foysal_secure_store") {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun putString(key: String, value: String) {
        val encrypted = try {
            SecurityGuard.encryptString(value)
        } catch (_: Exception) {
            return
        }
        prefs.edit().putString(key, encrypted).apply()
    }

    fun getString(key: String, default: String = ""): String {
        val stored = prefs.getString(key, null) ?: return default
        return SecurityGuard.decryptString(stored) ?: default
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}
