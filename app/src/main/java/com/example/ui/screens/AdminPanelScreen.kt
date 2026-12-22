package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.AppUpdateConfig
import com.example.data.DeviceUser
import com.example.data.LicenseKey
import com.example.security.IntegrityReport
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ConsoleBg
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.HeaderSurface
import com.example.ui.theme.InputSurface
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonRoseDim
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextDarkOnNeon
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminPanelScreen(
    isAuthenticated: Boolean,
    authError: String?,
    keys: List<LicenseKey>,
    users: List<DeviceUser>,
    settings: AppSettings,
    updateConfig: AppUpdateConfig,
    vaultFileCount: Int,
    vaultUnlocked: Boolean,
    integrityReport: IntegrityReport,
    serverStatusText: String,
    remoteSyncMessage: String?,
    isSyncingServer: Boolean,
    onLogin: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onGenerateRandomCode: () -> String,
    onCreateKey: (code: String, label: String, days: Int?, maxDevices: Int) -> Unit,
    onToggleKeyBan: (LicenseKey) -> Unit,
    onExtendKeyDays: (LicenseKey, Int) -> Unit,
    onDeleteKey: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareKey: (LicenseKey) -> Unit,
    onUpdateUser: (DeviceUser) -> Unit,
    onDeleteUser: (String) -> Unit,
    onSyncServerAdmin: () -> Unit,
    onSaveUpdateConfig: (AppUpdateConfig) -> Unit,
    onSaveSettings: (telegramUrl: String, brandTitle: String, serverUrl: String) -> Unit,
    onChangePassword: (oldPass: String, newPass: String) -> Unit,
    onOpenVaultFiles: () -> Unit,
    onOpenVaultWebPanels: () -> Unit,
) {
    BackHandler(onBack = onBack)

    if (!isAuthenticated) {
        AdminLoginGate(
            authError = authError,
            onLogin = onLogin,
            onBack = onBack,
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val activeKeysCount = remember(keys) { keys.count { !it.isBanned && !it.isExpired() } }
    val bannedUsersCount = remember(users) { users.count { it.isBanned } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        // Header bar
        Surface(
            color = HeaderSurface,
            border = BorderStroke(1.dp, HairlineDivider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_panel_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = "Vault: ${if (vaultUnlocked) "Unlocked ($vaultFileCount files)" else "Locked"} • Server: $serverStatusText",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = if (vaultUnlocked) NeonEmerald else TextMuted,
                    )
                }
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier.testTag("admin_logout_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Lock admin session and clear vault",
                        tint = NeonRose,
                    )
                }
            }
        }

        // Top stats strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdminStatTile(
                label = "USERS",
                value = users.size.toString(),
                accent = NeonCyan,
                modifier = Modifier.weight(1f),
            )
            AdminStatTile(
                label = "ACTIVE KEYS",
                value = activeKeysCount.toString(),
                accent = NeonEmerald,
                modifier = Modifier.weight(1f),
            )
            AdminStatTile(
                label = "BANNED",
                value = bannedUsersCount.toString(),
                accent = NeonRose,
                modifier = Modifier.weight(1f),
            )
            AdminStatTile(
                label = "VAULT",
                value = if (vaultUnlocked) "$vaultFileCount" else "LOCK",
                accent = NeonViolet,
                modifier = Modifier.weight(1f),
            )
        }

        // Tabs
        val tabs = listOf(
            "Keys" to Icons.Rounded.Key,
            "Users" to Icons.Rounded.People,
            "Settings" to Icons.Rounded.Settings,
            "Vault" to Icons.Rounded.FolderSpecial,
        )
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = HeaderSurface,
            contentColor = NeonCyan,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                    color = NeonEmerald,
                )
            },
            divider = {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HairlineDivider),
                )
            },
        ) {
            tabs.forEachIndexed { idx, (title, icon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("admin_tab_${title.lowercase()}"),
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = title,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    },
                    selectedContentColor = NeonEmerald,
                    unselectedContentColor = TextMuted,
                )
            }
        }

        when (selectedTab) {
            0 -> AdminKeysTab(
                keys = keys,
                onGenerateRandomCode = onGenerateRandomCode,
                onCreateKey = onCreateKey,
                onToggleKeyBan = onToggleKeyBan,
                onExtendKeyDays = onExtendKeyDays,
                onDeleteKey = onDeleteKey,
                onCopyText = onCopyText,
                onShareKey = onShareKey,
            )
            1 -> AdminUsersTab(
                users = users,
                keys = keys,
                remoteSyncMessage = remoteSyncMessage,
                isSyncingServer = isSyncingServer,
                onUpdateUser = onUpdateUser,
                onDeleteUser = onDeleteUser,
                onSyncServerAdmin = onSyncServerAdmin,
            )
            2 -> AdminSettingsTab(
                settings = settings,
                updateConfig = updateConfig,
                onSaveUpdateConfig = onSaveUpdateConfig,
                onSaveSettings = onSaveSettings,
                onChangePassword = onChangePassword,
            )
            3 -> AdminVaultTab(
                vaultFileCount = vaultFileCount,
                vaultUnlocked = vaultUnlocked,
                integrityReport = integrityReport,
                onOpenVaultFiles = onOpenVaultFiles,
                onOpenVaultWebPanels = onOpenVaultWebPanels,
                onCopyInstallCommand = {
                    onCopyText(
                        "pkg update -y && pkg install python -y && pip install aiohttp>=3.9.0 httpx>=0.25.0 requests>=2.31.0 pycryptodome>=3.20.0 protobuf>=4.25.0 protobuf-decoder>=0.2.0 colorama>=0.4.6 google-play-scraper>=1.2.4 urllib3>=2.0.0",
                        "Pip install command copied",
                    )
                },
                onLockNow = onLogout,
            )
        }
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Text(
                text = label,
                fontFamily = MonoFontFamily,
                fontSize = 9.sp,
                color = TextMuted,
                letterSpacing = 0.6.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AdminLoginGate(
    authError: String?,
    onLogin: (String) -> Unit,
    onBack: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .testTag("admin_login_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = TextPrimary,
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .padding(horizontal = 24.dp)
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(listOf(NeonViolet, NeonMagenta, NeonCyan)),
                    shape = RoundedCornerShape(22.dp),
                ),
            shape = RoundedCornerShape(22.dp),
            color = ConsoleBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(30.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "ADMIN ACCESS",
                    fontFamily = MonoFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    letterSpacing = 1.5.sp,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Protected area for managing keys, devices, update notices, and the encrypted Glory vault.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = TextSecondary,
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(18.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input"),
                    label = { Text("Admin Password", fontFamily = MonoFontFamily) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = NeonCyan,
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Hide password" else "Show password",
                                tint = TextMuted,
                            )
                        }
                    },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onLogin(password) }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = HairlineDivider,
                        focusedContainerColor = InputSurface,
                        unfocusedContainerColor = InputSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonCyan,
                    ),
                )

                if (!authError.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NeonRoseDim,
                        border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = authError,
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = NeonRose,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = { onLogin(password) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_login_submit_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = TextDarkOnNeon,
                    ),
                ) {
                    Text(
                        text = "UNLOCK ADMIN PANEL",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }
    }
}
