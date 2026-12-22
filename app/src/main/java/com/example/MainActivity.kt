package com.example

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LicenseKey
import com.example.firebase.FoysalGoogleAuthScreen
import com.example.service.FloatingBubbleService
import com.example.service.FloatingControlBus
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.KeyGateScreen
import com.example.ui.screens.LivePortalScreen
import com.example.ui.screens.QuickHubSheet
import com.example.ui.screens.ServerConfigDialog
import com.example.ui.screens.TelegramJoinDialog
import com.example.ui.screens.UpdateNoticeDialog
import com.example.ui.screens.WebPanelsScreen
import com.example.ui.theme.FoysalGloryTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var activeViewModel: MainViewModel? = null

    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (Settings.canDrawOverlays(this)) {
            FloatingBubbleService.start(this, activeViewModel?.uiState?.value?.connectionState?.name ?: "IDLE")
            activeViewModel?.showToastMessage("Floating bubble enabled")
        } else {
            activeViewModel?.showToastMessage("Allow 'Display over other apps' to use floating mode.")
        }
    }

    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        startFloatingBubbleAfterPermissionCheck()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setContent {
            FoysalGloryTheme {
                val firebaseReady = remember {
                    try {
                        FirebaseApp.getApps(this@MainActivity).isNotEmpty()
                    } catch (_: Throwable) {
                        false
                    }
                }
                var currentUser by remember {
                    mutableStateOf(
                        if (firebaseReady) {
                            try {
                                Firebase.auth.currentUser
                            } catch (_: Throwable) {
                                null
                            }
                        } else {
                            null
                        },
                    )
                }
                DisposableEffect(firebaseReady) {
                    if (!firebaseReady) {
                        return@DisposableEffect onDispose {}
                    }
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose {
                        try {
                            Firebase.auth.removeAuthStateListener(listener)
                        } catch (_: Throwable) {
                        }
                    }
                }

                if (currentUser == null) {
                    FoysalGoogleAuthScreen(
                        onAuthSuccess = {
                            if (firebaseReady) {
                                currentUser = try {
                                    Firebase.auth.currentUser
                                } catch (_: Throwable) {
                                    null
                                }
                            }
                        },
                        onOpenTelegram = { url -> openExternalUrl(url) },
                        configError = if (!firebaseReady) {
                            "Firebase configuration is missing in this APK build. Verify app/google-services.json and rebuild."
                        } else {
                            null
                        },
                    )
                } else {
                    key(currentUser?.uid) {
                        val viewModel: MainViewModel = viewModel()
                        LaunchedEffect(currentUser?.uid) {
                            activeViewModel = viewModel
                            viewModel.startCloudSyncForUser()
                        }
                        val state by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(state.statusMessage) {
                    state.statusMessage?.let { msg ->
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        viewModel.clearStatusMessage()
                    }
                }

                val isEngineStarted = state.connectionState == com.example.ui.ConnectionState.ONLINE ||
                    state.connectionState == com.example.ui.ConnectionState.CONNECTING

                when (state.currentScreen) {
                    AppScreen.ADMIN_PANEL -> {
                        AdminPanelScreen(
                            isAuthenticated = state.isAdminAuthenticated,
                            authError = state.adminAuthError,
                            keys = state.licenseKeys,
                            users = state.deviceUsers,
                            settings = state.appSettings,
                            updateConfig = state.updateConfig,
                            vaultFileCount = state.files.size,
                            vaultUnlocked = state.vaultUnlocked,
                            integrityReport = state.integrityReport,
                            serverStatusText = state.connectionState.name,
                            remoteSyncMessage = state.remoteSyncMessage,
                            isSyncingServer = state.isSyncingServer,
                            onLogin = viewModel::loginAdmin,
                            onLogout = viewModel::logoutAdmin,
                            onBack = { viewModel.navigateTo(AppScreen.CONSOLE) },
                            onGenerateRandomCode = viewModel::generateRandomKeyCode,
                            onCreateKey = viewModel::createLicenseKey,
                            onToggleKeyBan = viewModel::toggleKeyBan,
                            onExtendKeyDays = viewModel::extendKeyDays,
                            onDeleteKey = viewModel::deleteLicenseKey,
                            onCopyText = { text, toast ->
                                copyText("Foysal Glory", text)
                                viewModel.showToastMessage(toast)
                            },
                            onShareKey = { key -> shareLicenseKey(key, state.appSettings.brandTitle, state.appSettings.telegramUrl) },
                            onUpdateUser = viewModel::updateDeviceUser,
                            onDeleteUser = viewModel::deleteDeviceUser,
                            onSyncServerAdmin = viewModel::syncAdminFromServer,
                            onSaveUpdateConfig = viewModel::saveUpdateConfig,
                            onSaveSettings = viewModel::saveAdminSettings,
                            onChangePassword = viewModel::changeAdminPassword,
                            onOpenVaultFiles = { viewModel.navigateTo(AppScreen.FILES) },
                            onOpenVaultWebPanels = { viewModel.navigateTo(AppScreen.WEB_PANELS) },
                        )
                    }

                    AppScreen.FILES -> {
                        if (state.isAdminAuthenticated) {
                            FilesScreen(
                                files = state.files,
                                searchQuery = state.searchQuery,
                                selectedFile = state.selectedFile,
                                selectedContent = state.selectedFileContent,
                                isLoadingContent = state.isLoadingFile,
                                formatSize = viewModel::formatSize,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectFile = viewModel::selectFile,
                                onCloseFile = viewModel::closeFileViewer,
                                onCopyContent = { file, text ->
                                    copyText(file.name, text)
                                    viewModel.showToastMessage("Copied ${file.name}")
                                },
                                onShareContent = { file, text ->
                                    shareText(file.name, text)
                                },
                                onBack = { viewModel.navigateTo(AppScreen.ADMIN_PANEL) },
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.openAdminPanel() }
                        }
                    }

                    AppScreen.WEB_PANELS -> {
                        if (state.isAdminAuthenticated) {
                            WebPanelsScreen(
                                activeTab = state.activeWebTab,
                                useLiveServer = state.useLiveServerForWeb,
                                serverUrl = state.serverUrl,
                                vaultHtml = state.currentVaultHtml,
                                onSelectTab = viewModel::selectWebTab,
                                onToggleSource = viewModel::toggleWebSource,
                                onBack = { viewModel.navigateTo(AppScreen.ADMIN_PANEL) },
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.openAdminPanel() }
                        }
                    }

                    AppScreen.LIVE_PORTAL -> {
                        if (isEngineStarted) {
                            LivePortalScreen(
                                brandTitle = state.appSettings.brandTitle,
                                portalUrl = state.serverUrl,
                                onBack = { viewModel.navigateTo(AppScreen.CONSOLE) },
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                viewModel.navigateTo(AppScreen.CONSOLE)
                                viewModel.showToastMessage("Tap START first to unlock Ping & Portal")
                            }
                        }
                    }

                    AppScreen.CONSOLE -> {
                        if (!state.isKeyUnlocked && !state.isAdminAuthenticated) {
                            KeyGateScreen(
                                brandTitle = state.appSettings.brandTitle,
                                deviceName = state.deviceName,
                                deviceId = state.deviceId,
                                telegramUrl = state.appSettings.telegramUrl,
                                errorMessage = state.keyError,
                                onVerifyKey = viewModel::verifyAccessKey,
                                onGetKeyClick = { openExternalUrl(state.appSettings.telegramUrl) },
                                onOpenAdminClick = viewModel::openAdminPanel,
                                onCopyDeviceId = {
                                    copyText("Device ID", "${state.deviceName} (${state.deviceId})")
                                    viewModel.showToastMessage("Device ID copied")
                                },
                            )
                        } else {
                            ConsoleScreen(
                                state = state,
                                onStart = viewModel::onStartPressed,
                                onStop = viewModel::onStopPressed,
                                onRestart = viewModel::onRestartPressed,
                                onCommandChange = viewModel::updateCommandInput,
                                onSendCommand = { viewModel.submitCommand() },
                                onRunQuickCommand = { cmd -> viewModel.submitCommand(cmd) },
                                onRecallHistory = viewModel::recallLastCommand,
                                onCopyLogs = {
                                    copyText("Foysal Glory Console", viewModel.buildPlainLogs())
                                    viewModel.showToastMessage("Console logs copied")
                                },
                                onOpenServerDialog = { viewModel.setServerDialogVisible(true) },
                                onOpenQuickHub = { viewModel.setQuickHubVisible(true) },
                                onOpenAdminPanel = viewModel::openAdminPanel,
                                onOpenTelegram = { openExternalUrl(state.appSettings.telegramUrl) },
                                onOpenLivePortal = viewModel::pingAndOpenLivePortal,
                                onToggleFloating = ::toggleFloatingBubble,
                            )
                        }
                    }
                }

                // Immediate Telegram channel join prompt on launch
                if (state.showTelegramPrompt) {
                    TelegramJoinDialog(
                        brandTitle = state.appSettings.brandTitle,
                        telegramUrl = state.appSettings.telegramUrl,
                        onJoinClick = { openExternalUrl(state.appSettings.telegramUrl) },
                        onContinueClick = viewModel::dismissTelegramPrompt,
                    )
                }

                // Update announcement dialog (if enabled by Admin)
                if (!state.showTelegramPrompt && state.showUpdateDialog && state.currentScreen != AppScreen.ADMIN_PANEL) {
                    UpdateNoticeDialog(
                        config = state.updateConfig,
                        onUpdateClick = { openExternalUrl(state.updateConfig.downloadUrl) },
                        onDismiss = viewModel::dismissUpdateDialog,
                    )
                }

                if (state.showQuickHub && state.currentScreen == AppScreen.CONSOLE) {
                    QuickHubSheet(
                        brandTitle = state.appSettings.brandTitle,
                        serverUrl = state.serverUrl,
                        isAdmin = state.isAdminAuthenticated,
                        isEngineStarted = isEngineStarted,
                        isFloatingActive = state.isFloatingActive,
                        onDismiss = { viewModel.setQuickHubVisible(false) },
                        onOpenAdminPanel = viewModel::openAdminPanel,
                        onOpenTelegram = { openExternalUrl(state.appSettings.telegramUrl) },
                        onCheckUpdate = viewModel::openUpdateDialogIfConfigured,
                        onToggleFloating = {
                            viewModel.setQuickHubVisible(false)
                            toggleFloatingBubble()
                        },
                        onOpenServerConfig = { viewModel.setServerDialogVisible(true) },
                        onPingAndOpenSite = viewModel::pingAndOpenLivePortal,
                        onRunCommand = { cmd -> viewModel.submitCommand(cmd) },
                        onClearLogs = viewModel::clearLogs,
                    )
                }

                if (state.showServerDialog) {
                    ServerConfigDialog(
                        currentUrl = state.serverUrl,
                        isAdmin = state.isAdminAuthenticated,
                        lastError = state.lastError,
                        onDismiss = { viewModel.setServerDialogVisible(false) },
                        onOpenAdminPanel = viewModel::openAdminPanel,
                        onSaveAndConnect = { url -> viewModel.saveServerUrl(url, testNow = true) },
                    )
                }
                    }
                }
            }
        }
    }

    private fun toggleFloatingBubble() {
        if (FloatingControlBus.isOverlayRunning.value) {
            FloatingBubbleService.stop(this)
            activeViewModel?.showToastMessage("Floating bubble closed")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        startFloatingBubbleAfterPermissionCheck()
    }

    private fun startFloatingBubbleAfterPermissionCheck() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            )
            overlayPermissionLauncher.launch(intent)
        } else {
            FloatingBubbleService.start(this, activeViewModel?.uiState?.value?.connectionState?.name ?: "IDLE")
            activeViewModel?.showToastMessage("Floating bubble enabled — minimize to multitask")
        }
    }

    private fun openExternalUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        val parsed = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            null
        }
        val scheme = parsed?.scheme?.lowercase(Locale.US)
        if (parsed == null || (scheme != "http" && scheme != "https")) {
            activeViewModel?.showToastMessage("Invalid URL configured.")
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, parsed))
        } catch (_: Exception) {
            activeViewModel?.showToastMessage("No app available to open link.")
        }
    }

    private fun copyText(label: String, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun shareText(title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text.take(100_000))
        }
        startActivity(Intent.createChooser(sendIntent, "Share $title"))
    }

    private fun shareLicenseKey(key: LicenseKey, brand: String, telegramUrl: String) {
        val expiry = key.expiresAtMs?.let {
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(it))
        } ?: "Lifetime"
        val message = buildString {
            appendLine("$brand Access Key")
            appendLine("Key: ${key.code}")
            if (key.label.isNotBlank()) appendLine("User: ${key.label}")
            appendLine("Expires: $expiry")
            appendLine("Channel: $telegramUrl")
        }
        shareText("$brand Key", message)
    }
}
