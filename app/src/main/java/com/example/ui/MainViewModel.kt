package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessStore
import com.example.data.AppSettings
import com.example.data.AppUpdateConfig
import com.example.data.DEFAULT_SERVER_URL
import com.example.data.DeviceUser
import com.example.data.KeyVerifyResult
import com.example.data.LicenseKey
import com.example.data.LocalGloryEngine
import com.example.data.LocalTerminalShell
import com.example.data.ProjectFile
import com.example.data.ServerClient
import com.example.data.VaultFilesRepository
import com.example.firebase.CloudSyncRepository
import com.example.security.IntegrityReport
import com.example.security.SecurityGuard
import com.example.service.FloatingAction
import com.example.service.FloatingControlBus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppScreen {
    CONSOLE,
    LIVE_PORTAL,
    ADMIN_PANEL,
    FILES,
    WEB_PANELS,
}

enum class ConnectionState {
    IDLE,
    CONNECTING,
    ONLINE,
    PAUSED,
    OFFLINE,
}

enum class LogKind {
    BOOT,
    INFO,
    SUCCESS,
    WARN,
    ERROR,
    COMMAND,
    DATA,
}

data class ConsoleEntry(
    val id: Long,
    val timestamp: String,
    val message: String,
    val kind: LogKind,
)

enum class WebPanelTab(val label: String, val assetFile: String, val serverRoute: String) {
    LOGIN("Login", "login.html", "/login"),
    DASHBOARD("Dashboard", "dashboard.html", "/dashboard"),
    INDEX("Indexer", "index.html", "/index"),
    ADMIN("Admin", "admin.html", "/admin-panel"),
}

data class MainUiState(
    val currentScreen: AppScreen = AppScreen.CONSOLE,
    val connectionState: ConnectionState = ConnectionState.IDLE,
    val logs: List<ConsoleEntry> = emptyList(),
    val commandInput: String = "",
    val commandHistory: List<String> = emptyList(),
    val serverUrl: String = DEFAULT_SERVER_URL,
    val lastLatencyMs: Long? = null,
    val lastError: String? = null,
    // Entry gates & announcements
    val showTelegramPrompt: Boolean = true,
    val isKeyUnlocked: Boolean = false,
    val keyError: String? = null,
    val showUpdateDialog: Boolean = false,
    val deviceName: String = "",
    val deviceId: String = "",
    // Admin & Access management
    val isAdminAuthenticated: Boolean = false,
    val adminAuthError: String? = null,
    val licenseKeys: List<LicenseKey> = emptyList(),
    val deviceUsers: List<DeviceUser> = emptyList(),
    val appSettings: AppSettings = AppSettings(),
    val updateConfig: AppUpdateConfig = AppUpdateConfig(),
    val integrityReport: IntegrityReport = IntegrityReport(true, emptyList()),
    val remoteSyncMessage: String? = null,
    val isSyncingServer: Boolean = false,
    // Admin-only encrypted vault
    val vaultUnlocked: Boolean = false,
    val files: List<ProjectFile> = emptyList(),
    val searchQuery: String = "",
    val selectedFile: ProjectFile? = null,
    val selectedFileContent: String = "",
    val isLoadingFile: Boolean = false,
    val activeWebTab: WebPanelTab = WebPanelTab.DASHBOARD,
    val useLiveServerForWeb: Boolean = false,
    val currentVaultHtml: String? = null,
    // Sheets & dialogs
    val isFloatingActive: Boolean = false,
    val localCycleCount: Int = 0,
    val showQuickHub: Boolean = false,
    val showServerDialog: Boolean = false,
    val statusMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val accessStore = AccessStore(application)
    val vaultRepo = VaultFilesRepository(application)
    val localEngine = LocalGloryEngine(application)
    private val cloudRepo = CloudSyncRepository(application)
    private val serverClient = ServerClient()
    private val terminalShell = LocalTerminalShell(application, localEngine, serverClient)
    private var engineJob: Job? = null
    private var publicSyncJob: Job? = null
    private var adminUsersSyncJob: Job? = null
    private var adminKeysSyncJob: Job? = null

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var nextLogId = 1L

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        accessStore.registerCurrentDevice()
        val settings = accessStore.loadSettings()
        val updateCfg = accessStore.loadUpdateConfig()
        val keyValid = accessStore.isCurrentKeyStillValid()

        _uiState.value = MainUiState(
            serverUrl = settings.serverUrl,
            deviceName = accessStore.currentDeviceName,
            deviceId = accessStore.currentDeviceId,
            isKeyUnlocked = keyValid,
            showTelegramPrompt = true,
            showUpdateDialog = false, // triggered after Telegram prompt if enabled
            licenseKeys = accessStore.loadKeys(),
            deviceUsers = accessStore.loadUsers(),
            appSettings = settings,
            updateConfig = updateCfg,
            integrityReport = IntegrityReport(true, emptyList()),
            isFloatingActive = FloatingControlBus.isOverlayRunning.value,
            localCycleCount = localEngine.readStoredCycles(),
            logs = listOf(
                ConsoleEntry(
                    id = 0L,
                    timestamp = "",
                    message = BOOT_MESSAGE,
                    kind = LogKind.BOOT,
                ),
            ),
        )

        // Defer disk/proc initialization off the main thread so the first frame renders without stalling
        viewModelScope.launch(Dispatchers.IO) {
            localEngine.ensureWorkspaceInitialized()
            val integrity = SecurityGuard.checkIntegrity(application)
            _uiState.update { it.copy(integrityReport = integrity) }
        }

        viewModelScope.launch {
            FloatingControlBus.isOverlayRunning.collect { running ->
                _uiState.update { it.copy(isFloatingActive = running) }
            }
        }
        viewModelScope.launch {
            FloatingControlBus.actions.collect { action ->
                when (action) {
                    FloatingAction.START -> onStartPressed()
                    FloatingAction.STOP -> onStopPressed()
                    FloatingAction.RESTART -> onRestartPressed()
                }
            }
        }
    }

    fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    private fun refreshStoreState() {
        val settings = accessStore.loadSettings()
        val updateCfg = accessStore.loadUpdateConfig()
        _uiState.update {
            it.copy(
                licenseKeys = accessStore.loadKeys(),
                deviceUsers = accessStore.loadUsers(),
                appSettings = settings,
                updateConfig = updateCfg,
                serverUrl = settings.serverUrl,
                isKeyUnlocked = it.isAdminAuthenticated || accessStore.isCurrentKeyStillValid(),
            )
        }
    }

    private fun appendLog(message: String, kind: LogKind = LogKind.INFO) {
        val entry = ConsoleEntry(
            id = nextLogId++,
            timestamp = timeFormat.format(Date()),
            message = message,
            kind = kind,
        )
        _uiState.update { state ->
            state.copy(logs = (state.logs + entry).takeLast(MAX_LOG_LINES))
        }
    }

    // ---- Telegram, Key Gate & Update Dialogs ----

    fun dismissTelegramPrompt() {
        val shouldShowUpdate = _uiState.value.updateConfig.enabled
        _uiState.update {
            it.copy(
                showTelegramPrompt = false,
                showUpdateDialog = shouldShowUpdate,
            )
        }
    }

    fun dismissUpdateDialog() {
        if (!_uiState.value.updateConfig.forceUpdate) {
            _uiState.update { it.copy(showUpdateDialog = false) }
        }
    }

    fun openUpdateDialogIfConfigured() {
        val cfg = _uiState.value.updateConfig
        if (cfg.enabled) {
            _uiState.update { it.copy(showUpdateDialog = true, showQuickHub = false) }
        } else {
            showToastMessage("You are on the latest version.")
        }
    }

    fun startPublicConfigListener() {
        if (publicSyncJob?.isActive == true) return
        publicSyncJob = viewModelScope.launch {
            cloudRepo.observePublicConfig()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    // Non-fatal: keep local encrypted settings on offline/rules-not-published state
                }
                .collect { doc ->
                    if (doc != null) {
                        val currentSettings = accessStore.loadSettings()
                        val updatedSettings = currentSettings.copy(
                            brandTitle = doc.brandTitle.ifBlank { currentSettings.brandTitle },
                            telegramUrl = doc.telegramUrl.ifBlank { currentSettings.telegramUrl },
                        )
                        val updatedNotice = AppUpdateConfig(
                            enabled = doc.updateEnabled,
                            forceUpdate = doc.forceUpdate,
                            versionName = doc.versionName,
                            title = doc.updateTitle,
                            message = doc.updateMessage,
                            downloadUrl = doc.downloadUrl,
                        )
                        accessStore.saveSettings(updatedSettings)
                        accessStore.saveUpdateConfig(updatedNotice)
                        _uiState.update { state ->
                            state.copy(
                                appSettings = updatedSettings,
                                updateConfig = updatedNotice,
                                showUpdateDialog = state.showUpdateDialog ||
                                    (!state.showTelegramPrompt && doc.updateEnabled),
                            )
                        }
                    }
                }
        }
    }

    fun startCloudSyncForUser() {
        startPublicConfigListener()
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) return

        // Register/update current user's device profile in Firestore
        viewModelScope.launch {
            cloudRepo.upsertOwnUserProfile(
                deviceId = accessStore.currentDeviceId,
                deviceName = accessStore.currentDeviceName,
            )
        }

        // If signed in as verified Admin account, also sync hidden gateway & live rosters
        if (cloudRepo.isCloudAdminAccount()) {
            startAdminCloudListeners()
        }
    }

    private fun startAdminCloudListeners() {
        if (!cloudRepo.isCloudAdminAccount()) return

        viewModelScope.launch {
            cloudRepo.fetchPrivateGatewayUrl().onSuccess { remoteUrl ->
                if (!remoteUrl.isNullOrBlank()) {
                    val updated = accessStore.loadSettings().copy(serverUrl = remoteUrl)
                    accessStore.saveSettings(updated)
                    _uiState.update { it.copy(appSettings = updated, serverUrl = remoteUrl) }
                }
            }
        }

        adminUsersSyncJob?.cancel()
        adminUsersSyncJob = viewModelScope.launch {
            cloudRepo.observeUsersForAdmin()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { cloudUsers ->
                    if (cloudUsers.isNotEmpty()) {
                        _uiState.update { it.copy(deviceUsers = cloudUsers) }
                    }
                }
        }

        adminKeysSyncJob?.cancel()
        adminKeysSyncJob = viewModelScope.launch {
            cloudRepo.observeKeysForAdmin()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { cloudKeys ->
                    if (cloudKeys.isNotEmpty()) {
                        _uiState.update { it.copy(licenseKeys = cloudKeys) }
                    }
                }
        }
    }

    fun stopCloudSync() {
        publicSyncJob?.cancel()
        adminUsersSyncJob?.cancel()
        adminKeysSyncJob?.cancel()
        publicSyncJob = null
        adminUsersSyncJob = null
        adminKeysSyncJob = null
    }

    fun verifyAccessKey(rawKey: String) {
        when (val result = accessStore.verifyAndBindKey(rawKey)) {
            is KeyVerifyResult.Success -> {
                refreshStoreState()
                _uiState.update {
                    it.copy(
                        isKeyUnlocked = true,
                        keyError = null,
                        statusMessage = "Access unlocked!",
                    )
                }
                appendLog("Key verified for ${accessStore.currentDeviceName}", LogKind.SUCCESS)
                if (Firebase.auth.currentUser != null) {
                    viewModelScope.launch {
                        cloudRepo.upsertOwnUserProfile(
                            deviceId = accessStore.currentDeviceId,
                            deviceName = accessStore.currentDeviceName,
                            activeKey = result.key.code,
                        )
                    }
                }
            }
            is KeyVerifyResult.Error -> {
                val localErr = result.message
                if (Firebase.auth.currentUser == null) {
                    _uiState.update { it.copy(keyError = localErr) }
                } else {
                    viewModelScope.launch {
                        cloudRepo.verifyAndBindKeyOnCloud(rawKey, accessStore.currentDeviceId)
                            .onSuccess { cloudKey ->
                                accessStore.updateKey(cloudKey)
                                accessStore.verifyAndBindKey(cloudKey.code)
                                refreshStoreState()
                                _uiState.update {
                                    it.copy(
                                        isKeyUnlocked = true,
                                        keyError = null,
                                        statusMessage = "Cloud key verified!",
                                    )
                                }
                                appendLog("Cloud key verified for ${accessStore.currentDeviceName}", LogKind.SUCCESS)
                                cloudRepo.upsertOwnUserProfile(
                                    deviceId = accessStore.currentDeviceId,
                                    deviceName = accessStore.currentDeviceName,
                                    activeKey = cloudKey.code,
                                )
                            }
                            .onFailure { cloudErr ->
                                _uiState.update {
                                    it.copy(keyError = cloudErr.message ?: localErr)
                                }
                            }
                    }
                }
            }
        }
    }

    // ---- Navigation ----

    fun navigateTo(screen: AppScreen) {
        if ((screen == AppScreen.FILES || screen == AppScreen.WEB_PANELS) && !_uiState.value.isAdminAuthenticated) {
            appendLog("Access denied: Glory vault files are admin-only.", LogKind.ERROR)
            showToastMessage("Admin access required")
            _uiState.update { it.copy(currentScreen = AppScreen.ADMIN_PANEL, showQuickHub = false) }
            return
        }
        if (screen == AppScreen.WEB_PANELS) {
            val tab = _uiState.value.activeWebTab
            _uiState.update {
                it.copy(
                    currentScreen = screen,
                    showQuickHub = false,
                    currentVaultHtml = vaultRepo.getRawHtml(tab.assetFile),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                currentScreen = screen,
                showQuickHub = false,
                adminAuthError = if (screen == AppScreen.ADMIN_PANEL) null else it.adminAuthError,
            )
        }
    }

    fun openAdminPanel() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.ADMIN_PANEL,
                showQuickHub = false,
                adminAuthError = null,
            )
        }
    }

    private fun isEngineStartedNow(): Boolean {
        val state = _uiState.value.connectionState
        return state == ConnectionState.ONLINE || state == ConnectionState.CONNECTING
    }

    fun openLivePortal() {
        if (!isEngineStartedNow()) {
            appendLog("LOCKED: Tap START first to open the Live Portal.", LogKind.WARN)
            showToastMessage("Tap START first to unlock Ping & Portal")
            return
        }
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.LIVE_PORTAL,
                showQuickHub = false,
            )
        }
    }

    fun pingAndOpenLivePortal() {
        if (!isEngineStartedNow()) {
            appendLog("LOCKED: Tap START first to unlock Ping & Live Portal.", LogKind.WARN)
            showToastMessage("Tap START first to unlock Ping & Portal")
            return
        }
        val target = _uiState.value.serverUrl
        appendLog("Opening protected live portal...", LogKind.INFO)
        openLivePortal()
        viewModelScope.launch {
            val pingRes = serverClient.ping(target)
            val res = if (pingRes.ok) pingRes else serverClient.get(target, "/")
            if (res.ok) {
                _uiState.update {
                    it.copy(
                        connectionState = ConnectionState.ONLINE,
                        lastLatencyMs = res.latencyMs,
                        lastError = null,
                    )
                }
                appendLog("Portal online (${res.latencyMs} ms) — HTTP ${res.statusCode}", LogKind.SUCCESS)
            } else {
                appendLog("Portal check warning: ${res.error ?: "unreachable"}", LogKind.WARN)
            }
        }
    }

    fun setQuickHubVisible(visible: Boolean) {
        _uiState.update { it.copy(showQuickHub = visible) }
    }

    fun setServerDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showServerDialog = visible, showQuickHub = false) }
    }

    fun updateCommandInput(value: String) {
        _uiState.update { it.copy(commandInput = value) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showToastMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    // ---- Admin Authentication & Vault ----

    fun loginAdmin(password: String) {
        if (accessStore.verifyAdminPassword(password)) {
            _uiState.update { it.copy(adminAuthError = null, isAdminAuthenticated = true) }
            viewModelScope.launch {
                val res = vaultRepo.unlockForAdmin()
                res.onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            vaultUnlocked = true,
                            files = list,
                            statusMessage = "Admin unlocked — ${list.size} vault files ready",
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            vaultUnlocked = false,
                            files = emptyList(),
                            statusMessage = "Vault decrypt error: ${err.message}",
                        )
                    }
                }
            }
            refreshStoreState()
        } else {
            _uiState.update { it.copy(adminAuthError = "Incorrect admin password.") }
        }
    }

    fun logoutAdmin() {
        vaultRepo.clearCache()
        _uiState.update {
            it.copy(
                isAdminAuthenticated = false,
                vaultUnlocked = false,
                files = emptyList(),
                selectedFile = null,
                selectedFileContent = "",
                currentVaultHtml = null,
                adminAuthError = null,
                currentScreen = AppScreen.CONSOLE,
                isKeyUnlocked = accessStore.isCurrentKeyStillValid(),
                statusMessage = "Admin locked & vault wiped from memory",
            )
        }
    }

    fun generateRandomKeyCode(): String = accessStore.generateRandomCode()

    fun createLicenseKey(code: String, label: String, days: Int?, maxDevices: Int) {
        if (!_uiState.value.isAdminAuthenticated) return
        accessStore.createKey(code, label, days, maxDevices).onSuccess { key ->
            refreshStoreState()
            showToastMessage("Created key ${key.code}")
            if (cloudRepo.isCloudAdminAccount()) {
                viewModelScope.launch { cloudRepo.upsertLicenseKey(key) }
            }
        }.onFailure { err ->
            showToastMessage(err.message ?: "Failed to create key")
        }
    }

    fun toggleKeyBan(key: LicenseKey) {
        if (!_uiState.value.isAdminAuthenticated) return
        val updated = key.copy(isBanned = !key.isBanned)
        accessStore.updateKey(updated)
        refreshStoreState()
        if (cloudRepo.isCloudAdminAccount()) {
            viewModelScope.launch { cloudRepo.upsertLicenseKey(updated) }
        }
    }

    fun extendKeyDays(key: LicenseKey, extraDays: Int) {
        if (!_uiState.value.isAdminAuthenticated) return
        val base = maxOf(key.expiresAtMs ?: System.currentTimeMillis(), System.currentTimeMillis())
        val updated = key.copy(expiresAtMs = base + extraDays.toLong() * 86_400_000L)
        accessStore.updateKey(updated)
        refreshStoreState()
        showToastMessage("Extended ${key.code} by +${extraDays}d")
        if (cloudRepo.isCloudAdminAccount()) {
            viewModelScope.launch { cloudRepo.upsertLicenseKey(updated) }
        }
    }

    fun deleteLicenseKey(code: String) {
        if (!_uiState.value.isAdminAuthenticated) return
        accessStore.deleteKey(code)
        refreshStoreState()
        showToastMessage("Deleted key $code")
        if (cloudRepo.isCloudAdminAccount()) {
            viewModelScope.launch { cloudRepo.deleteLicenseKey(code) }
        }
    }

    fun updateDeviceUser(user: DeviceUser) {
        if (!_uiState.value.isAdminAuthenticated) return
        accessStore.updateUser(user)
        refreshStoreState()
        showToastMessage("Updated ${user.deviceName}")
        if (cloudRepo.isCloudAdminAccount()) {
            viewModelScope.launch {
                cloudRepo.adminUpdateUserByDeviceId(user.deviceId, user.isBanned, user.note)
            }
        }
    }

    fun deleteDeviceUser(deviceId: String) {
        if (!_uiState.value.isAdminAuthenticated) return
        accessStore.deleteUser(deviceId)
        refreshStoreState()
        showToastMessage("Device removed")
    }

    fun saveUpdateConfig(config: AppUpdateConfig) {
        if (!_uiState.value.isAdminAuthenticated) return
        accessStore.saveUpdateConfig(config)
        refreshStoreState()
        showToastMessage("Update announcement saved")
        if (cloudRepo.isCloudAdminAccount()) {
            viewModelScope.launch {
                cloudRepo.savePublicConfig(accessStore.loadSettings(), config)
                    .onSuccess { showToastMessage("Update pushed live to all users!") }
            }
        }
    }

    fun saveAdminSettings(telegramUrl: String, brandTitle: String, serverUrl: String) {
        if (!_uiState.value.isAdminAuthenticated) return
        val normalizedServer = serverClient.normalizeBaseUrl(serverUrl).ifEmpty { DEFAULT_SERVER_URL }
        val updated = accessStore.loadSettings().copy(
            telegramUrl = telegramUrl.trim().ifBlank { "https://t.me/cf0122" },
            brandTitle = brandTitle.trim().ifBlank { "FOYSAL GLORY PRO" },
            serverUrl = normalizedServer,
        )
        accessStore.saveSettings(updated)
        refreshStoreState()
        showToastMessage("App settings updated")
        if (cloudRepo.isCloudAdminAccount()) {
            viewModelScope.launch {
                cloudRepo.savePublicConfig(updated, accessStore.loadUpdateConfig())
                cloudRepo.savePrivateGatewayUrl(normalizedServer)
                    .onSuccess { showToastMessage("Settings synced to Firebase cloud!") }
            }
        }
    }

    fun changeAdminPassword(oldPassword: String, newPassword: String) {
        if (!_uiState.value.isAdminAuthenticated) return
        accessStore.changeAdminPassword(oldPassword, newPassword).onSuccess {
            refreshStoreState()
            showToastMessage("Admin password updated")
        }.onFailure { err ->
            showToastMessage(err.message ?: "Password update failed")
        }
    }

    fun syncAdminFromServer() {
        if (!_uiState.value.isAdminAuthenticated) return
        val target = _uiState.value.serverUrl
        _uiState.update { it.copy(isSyncingServer = true, remoteSyncMessage = "Syncing with protected backend...") }
        viewModelScope.launch {
            val usersRes = serverClient.adminUsers(target)
            val statsRes = serverClient.adminStats(target)
            val msg = if (usersRes.ok || statsRes.ok) {
                "Server responded (${usersRes.latencyMs} ms): HTTP ${usersRes.statusCode} / stats ${statsRes.statusCode}"
            } else {
                "Server offline (${usersRes.error ?: "unreachable"}). Showing local encrypted device list."
            }
            _uiState.update { it.copy(isSyncingServer = false, remoteSyncMessage = msg) }
        }
    }

    // ---- Server & Console Operations ----

    fun saveServerUrl(rawUrl: String, testNow: Boolean = true) {
        if (!_uiState.value.isAdminAuthenticated) {
            showToastMessage("Only Admin can change the gateway.")
            return
        }
        val normalized = serverClient.normalizeBaseUrl(rawUrl).ifEmpty { DEFAULT_SERVER_URL }
        val updated = accessStore.loadSettings().copy(serverUrl = normalized)
        accessStore.saveSettings(updated)
        _uiState.update {
            it.copy(
                appSettings = updated,
                serverUrl = normalized,
                showServerDialog = false,
                lastError = null,
            )
        }
        appendLog("Protected gateway endpoint updated by Admin.", LogKind.INFO)
        if (testNow) onStartPressed()
    }

    fun onStartPressed() {
        if (engineJob?.isActive == true) {
            appendLog("FOYSAL engine is already active.", LogKind.INFO)
            return
        }
        val target = _uiState.value.serverUrl
        _uiState.update { it.copy(connectionState = ConnectionState.CONNECTING, lastError = null) }
        FloatingControlBus.updateStatus("STARTING")
        appendLog("Launching FOYSAL protected session...", LogKind.INFO)
        localEngine.appendLocalLog("START pressed")

        engineJob = viewModelScope.launch {
            val created = localEngine.ensureWorkspaceInitialized()
            if (created.isNotEmpty()) {
                appendLog("Initialized local storage: ${created.joinToString(", ")}", LogKind.DATA)
            } else {
                val files = localEngine.listWorkspaceFiles()
                appendLog("Local workspace ready (${files.size} files in app storage).", LogKind.DATA)
            }

            // Connect silently to protected live gateway (URL hidden from regular users)
            val pingRes = serverClient.ping(target)
            val liveRes = if (pingRes.ok) pingRes else serverClient.get(target, "/")
            if (liveRes.ok) {
                appendLog("Protected gateway connected (${liveRes.latencyMs} ms, HTTP ${liveRes.statusCode}) — Ping unlocked.", LogKind.SUCCESS)
            } else {
                appendLog("Gateway standby (${liveRes.error ?: "offline"}) — monitoring device & internet.", LogKind.WARN)
            }

            var cycles = localEngine.readStoredCycles()
            while (isActive) {
                val snap = localEngine.inspectNetworkAndStorage()
                cycles++
                localEngine.recordCycleSnapshot(snap, cycles)
                if (snap.connected) {
                    _uiState.update {
                        it.copy(
                            connectionState = ConnectionState.ONLINE,
                            lastLatencyMs = snap.latencyMs,
                            lastError = null,
                            localCycleCount = cycles,
                        )
                    }
                    FloatingControlBus.updateStatus("ACTIVE")
                    val line = "Cycle #$cycles • ${snap.transport} • ${snap.latencyMs}ms • Storage free: ${snap.freeStorageMb}MB"
                    appendLog(line, LogKind.SUCCESS)
                    localEngine.appendLocalLog(line)
                } else {
                    _uiState.update {
                        it.copy(
                            connectionState = ConnectionState.OFFLINE,
                            lastError = snap.probeStatus,
                            localCycleCount = cycles,
                        )
                    }
                    FloatingControlBus.updateStatus("OFFLINE")
                    val line = "No internet (${snap.probeStatus}) • Local storage ready (${snap.freeStorageMb}MB free)"
                    appendLog(line, LogKind.WARN)
                    localEngine.appendLocalLog(line)
                }
                delay(6000L)
            }
        }
    }

    fun onStopPressed() {
        engineJob?.cancel()
        engineJob = null
        val current = _uiState.value
        _uiState.update { it.copy(connectionState = ConnectionState.IDLE) }
        FloatingControlBus.updateStatus("IDLE")
        appendLog("On-device engine stopped — session saved to phone storage.", LogKind.WARN)
        localEngine.appendLocalLog("STOP pressed")
        if (current.serverUrl.isNotBlank() && current.connectionState == ConnectionState.ONLINE) {
            viewModelScope.launch {
                serverClient.pauseAll(current.serverUrl, pause = true)
            }
        }
    }

    fun onRestartPressed() {
        engineJob?.cancel()
        engineJob = null
        appendLog("Restarting on-device engine...", LogKind.INFO)
        FloatingControlBus.updateStatus("RESTARTING")
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.IDLE,
                lastError = null,
            )
        }
        onStartPressed()
    }

    fun clearLogs() {
        _uiState.update {
            it.copy(
                logs = listOf(
                    ConsoleEntry(
                        id = nextLogId++,
                        timestamp = "",
                        message = BOOT_MESSAGE,
                        kind = LogKind.BOOT,
                    ),
                ),
                statusMessage = "Console cleared",
            )
        }
    }

    fun buildPlainLogs(): String = _uiState.value.logs.joinToString("\n") { entry ->
        if (entry.timestamp.isEmpty()) entry.message else "[${entry.timestamp}] ${entry.message}"
    }

    fun recallLastCommand() {
        val last = _uiState.value.commandHistory.lastOrNull() ?: return
        _uiState.update { it.copy(commandInput = last) }
    }

    fun submitCommand(rawOverride: String? = null) {
        val raw = (rawOverride ?: _uiState.value.commandInput).trim()
        if (raw.isEmpty()) return

        _uiState.update { state ->
            state.copy(
                commandInput = if (rawOverride == null) "" else state.commandInput,
                commandHistory = (state.commandHistory + raw).takeLast(40),
                showQuickHub = false,
            )
        }
        appendLog("foysal@android:~/foysal_glory $ $raw", LogKind.COMMAND)
        localEngine.appendLocalLog("$ $raw")

        val snapshotState = _uiState.value
        val startedNow = snapshotState.connectionState == ConnectionState.ONLINE ||
            snapshotState.connectionState == ConnectionState.CONNECTING
        viewModelScope.launch {
            val result = terminalShell.execute(
                rawInput = raw,
                serverUrl = snapshotState.serverUrl,
                deviceName = snapshotState.deviceName,
                deviceId = snapshotState.deviceId,
                isAdmin = snapshotState.isAdminAuthenticated,
                isEngineStarted = startedNow,
                commandHistory = snapshotState.commandHistory,
                vaultFileList = snapshotState.files,
            )
            if (result.clearRequested) {
                clearLogs()
                return@launch
            }
            result.lines.forEach { (text, kind) -> appendLog(text, kind) }
            when {
                result.openPortalRequested -> openLivePortal()
                result.openAdminRequested -> openAdminPanel()
                result.openServerDialogRequested -> setServerDialogVisible(true)
                result.startEngineRequested -> onStartPressed()
                result.stopEngineRequested -> onStopPressed()
                result.restartEngineRequested -> onRestartPressed()
            }
        }
    }



    fun selectFile(file: ProjectFile) {
        if (!_uiState.value.isAdminAuthenticated) return
        _uiState.update { it.copy(selectedFile = file, isLoadingFile = true, selectedFileContent = "") }
        viewModelScope.launch {
            val content = vaultRepo.readFileContent(file.name)
            _uiState.update { it.copy(isLoadingFile = false, selectedFileContent = content) }
        }
    }

    fun closeFileViewer() {
        _uiState.update { it.copy(selectedFile = null, selectedFileContent = "") }
    }

    fun selectWebTab(tab: WebPanelTab) {
        _uiState.update {
            it.copy(
                activeWebTab = tab,
                currentVaultHtml = vaultRepo.getRawHtml(tab.assetFile),
            )
        }
    }

    fun toggleWebSource() {
        _uiState.update { it.copy(useLiveServerForWeb = !it.useLiveServerForWeb) }
    }

    override fun onCleared() {
        publicSyncJob?.cancel()
        publicSyncJob = null
        stopCloudSync()
        engineJob?.cancel()
        vaultRepo.clearCache()
        super.onCleared()
    }

    companion object {
        const val BOOT_MESSAGE = "Terminal Ready - Tap START."
        private const val MAX_LOG_LINES = 250
    }
}
