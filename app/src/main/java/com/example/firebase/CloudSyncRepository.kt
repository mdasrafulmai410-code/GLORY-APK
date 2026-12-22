package com.example.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.AppSettings
import com.example.data.AppUpdateConfig
import com.example.data.DEFAULT_BRAND_TITLE
import com.example.data.DEFAULT_TELEGRAM_URL
import com.example.data.DeviceUser
import com.example.data.LicenseKey
import com.example.security.SecurityGuard
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class PublicAppConfigDoc(
    val brandTitle: String = DEFAULT_BRAND_TITLE,
    val telegramUrl: String = DEFAULT_TELEGRAM_URL,
    val updateEnabled: Boolean = false,
    val forceUpdate: Boolean = false,
    val versionName: String = "1.0",
    val updateTitle: String = "New Update Available",
    val updateMessage: String = "A new update is available on our Telegram channel.",
    val downloadUrl: String = DEFAULT_TELEGRAM_URL,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val activeKey: String? = null,
    val note: String? = null,
    val banned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LicenseKeyDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val label: String = "",
    val expiresAtMs: Long? = null,
    val maxDevices: Long = 1L,
    val banned: Boolean = false,
    val boundDeviceIds: List<String> = emptyList(),
    val boundUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    companion object {
        // SHA-256 digests of verified owner admin emails (no plaintext email strings in DEX)
        private val OWNER_ADMIN_EMAIL_HASHES = setOf(
            "53084ae54bff7b220aa878bf71fda39ba8e8e2e40c5ce7c9d204d29ba097323b",
            "cf312fe3d61e3bdebe9268d6ebd314a70d4a36f36d732fddfdffa45136917df8",
        )
        private const val COL_USERS = "users"
        private const val COL_APP_CONFIG = "app_config"
        private const val DOC_PUBLIC_CONFIG = "public"
        private const val COL_ADMIN_PRIVATE = "admin_private"
        private const val DOC_GATEWAY = "gateway"
        private const val COL_KEYS = "license_keys"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isCloudAdminAccount(): Boolean {
        val user = auth.currentUser ?: return false
        val email = user.email?.trim()?.lowercase() ?: return false
        return SecurityGuard.sha256Hex(email) in OWNER_ADMIN_EMAIL_HASHES && user.isEmailVerified
    }

    fun observePublicConfig(): Flow<PublicAppConfigDoc?> = flow {
        val uid = requireUserId()
        val path = "$COL_APP_CONFIG/$DOC_PUBLIC_CONFIG"
        emitAll(
            db.collection(COL_APP_CONFIG).document(DOC_PUBLIC_CONFIG)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(PublicAppConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeUsersForAdmin(): Flow<List<DeviceUser>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COL_USERS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc ->
                            DeviceUser(
                                deviceId = doc.deviceId.ifBlank { doc.userId },
                                deviceName = doc.deviceName.ifBlank { doc.displayName },
                                activeKey = doc.activeKey,
                                firstSeenMs = doc.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                lastSeenMs = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                                isBanned = doc.banned,
                                note = doc.note.orEmpty().ifBlank { doc.email },
                            )
                        }
                        .sortedByDescending { it.lastSeenMs }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, COL_USERS)
                    }
                    throw error
                },
        )
    }

    fun observeKeysForAdmin(): Flow<List<LicenseKey>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COL_KEYS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LicenseKeyDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc ->
                            LicenseKey(
                                code = doc.code.ifBlank { doc.id },
                                label = doc.label,
                                expiresAtMs = doc.expiresAtMs,
                                maxDevices = doc.maxDevices.toInt().coerceIn(1, 50),
                                isBanned = doc.banned,
                                createdAtMs = doc.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                boundDeviceIds = doc.boundDeviceIds,
                            )
                        }
                        .sortedByDescending { it.createdAtMs }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, COL_KEYS)
                    }
                    throw error
                },
        )
    }

    suspend fun upsertOwnUserProfile(
        deviceId: String,
        deviceName: String,
        activeKey: String? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "$COL_USERS/$uid"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
            val docRef = db.collection(COL_USERS).document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to user.email?.take(160),
                    "displayName" to (user.displayName ?: "Foysal User").take(100),
                    "deviceId" to deviceId.take(64),
                    "deviceName" to deviceName.take(120),
                    "activeKey" to activeKey?.take(64),
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to (user.displayName ?: "Foysal User").take(100),
                    "deviceId" to deviceId.take(64),
                    "deviceName" to deviceName.take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                user.email?.take(160)?.let { updates["email"] = it }
                activeKey?.take(64)?.let { updates["activeKey"] = it }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePublicConfig(settings: AppSettings, update: AppUpdateConfig): Result<Unit> {
        val path = "$COL_APP_CONFIG/$DOC_PUBLIC_CONFIG"
        return try {
            requireUserId()
            val payload = mapOf(
                "brandTitle" to settings.brandTitle.trim().ifBlank { DEFAULT_BRAND_TITLE }.take(64),
                "telegramUrl" to settings.telegramUrl.trim().ifBlank { DEFAULT_TELEGRAM_URL }.take(200),
                "updateEnabled" to update.enabled,
                "forceUpdate" to update.forceUpdate,
                "versionName" to update.versionName.trim().ifBlank { "1.0" }.take(32),
                "updateTitle" to update.title.trim().take(100),
                "updateMessage" to update.message.trim().take(600),
                "downloadUrl" to update.downloadUrl.trim().ifBlank { DEFAULT_TELEGRAM_URL }.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection(COL_APP_CONFIG).document(DOC_PUBLIC_CONFIG).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePrivateGatewayUrl(serverUrl: String): Result<Unit> {
        val path = "$COL_ADMIN_PRIVATE/$DOC_GATEWAY"
        return try {
            requireUserId()
            val trimmed = serverUrl.trim().take(300)
            require(trimmed.length >= 8) { "Server URL is too short" }
            db.collection(COL_ADMIN_PRIVATE).document(DOC_GATEWAY)
                .set(
                    mapOf(
                        "serverUrl" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchPrivateGatewayUrl(): Result<String?> {
        val path = "$COL_ADMIN_PRIVATE/$DOC_GATEWAY"
        return try {
            requireUserId()
            val snap = db.collection(COL_ADMIN_PRIVATE).document(DOC_GATEWAY).get().await()
            Result.success(snap.getString("serverUrl"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun upsertLicenseKey(key: LicenseKey): Result<Unit> {
        val safeCode = key.code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val path = "$COL_KEYS/$safeCode"
        return try {
            requireUserId()
            val docRef = db.collection(COL_KEYS).document(safeCode)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "code" to safeCode,
                    "label" to key.label.trim().take(100),
                    "expiresAtMs" to key.expiresAtMs,
                    "maxDevices" to key.maxDevices.coerceIn(1, 50),
                    "banned" to key.isBanned,
                    "boundDeviceIds" to key.boundDeviceIds.take(50),
                    "boundUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "label" to key.label.trim().take(100),
                    "maxDevices" to key.maxDevices.coerceIn(1, 50),
                    "banned" to key.isBanned,
                    "boundDeviceIds" to key.boundDeviceIds.take(50),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                key.expiresAtMs?.let { updates["expiresAtMs"] = it }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLicenseKey(code: String): Result<Unit> {
        val safeCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val path = "$COL_KEYS/$safeCode"
        return try {
            requireUserId()
            db.collection(COL_KEYS).document(safeCode).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyAndBindKeyOnCloud(rawCode: String, deviceId: String): Result<LicenseKey> {
        val safeCode = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val path = "$COL_KEYS/$safeCode"
        return try {
            val uid = requireUserId()
            if (safeCode.length < 4) {
                return Result.failure(IllegalArgumentException("Invalid key format."))
            }
            val docRef = db.collection(COL_KEYS).document(safeCode)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Key not found on cloud server."))
            }
            val doc = snap.toObject(LicenseKeyDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Corrupted key record."))

            if (doc.banned) return Result.failure(IllegalStateException("This key has been banned by Admin."))
            val exp = doc.expiresAtMs
            if (exp != null && System.currentTimeMillis() > exp) {
                return Result.failure(IllegalStateException("This key has expired."))
            }

            val maxDevices = doc.maxDevices.toInt().coerceIn(1, 50)
            val nextDevices = (doc.boundDeviceIds + deviceId).distinct()
            val nextUids = (doc.boundUids + uid).distinct()
            if (nextDevices.size > maxDevices || nextUids.size > maxDevices) {
                return Result.failure(IllegalStateException("Key device limit reached ($maxDevices/$maxDevices)."))
            }

            if (deviceId !in doc.boundDeviceIds || uid !in doc.boundUids) {
                docRef.update(
                    mapOf(
                        "boundDeviceIds" to nextDevices,
                        "boundUids" to nextUids,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }

            Result.success(
                LicenseKey(
                    code = doc.code.ifBlank { safeCode },
                    label = doc.label,
                    expiresAtMs = doc.expiresAtMs,
                    maxDevices = maxDevices,
                    isBanned = doc.banned,
                    boundDeviceIds = nextDevices,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserByDeviceId(deviceId: String, banned: Boolean, note: String): Result<Unit> {
        return try {
            requireUserId()
            val query = db.collection(COL_USERS)
                .whereEqualTo("deviceId", deviceId)
                .limit(5)
                .get()
                .await()
            for (doc in query.documents) {
                doc.reference.update(
                    mapOf(
                        "banned" to banned,
                        "note" to note.take(300),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, COL_USERS)
            Result.failure(e)
        }
    }
}
