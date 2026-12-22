package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.AppSettings
import com.example.data.AppUpdateConfig
import com.example.data.DeviceUser
import com.example.data.LicenseKey
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.signOutFromGoogle
import com.example.security.IntegrityReport
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ConsoleBg
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.InputSurface
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanDim
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldDim
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonRoseDim
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextDarkOnNeon
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTimestamp(ms: Long?): String {
    if (ms == null) return "Lifetime"
    return SimpleDateFormat("dd MMM yy, HH:mm", Locale.US).format(Date(ms))
}

@Composable
internal fun AdminKeysTab(
    keys: List<LicenseKey>,
    onGenerateRandomCode: () -> String,
    onCreateKey: (code: String, label: String, days: Int?, maxDevices: Int) -> Unit,
    onToggleKeyBan: (LicenseKey) -> Unit,
    onExtendKeyDays: (LicenseKey, Int) -> Unit,
    onDeleteKey: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareKey: (LicenseKey) -> Unit,
) {
    var codeInput by remember { mutableStateOf("") }
    var labelInput by remember { mutableStateOf("") }
    var maxDevices by remember { mutableIntStateOf(1) }
    val durations = listOf(1 to "1D", 7 to "7D", 30 to "30D", null to "Life")
    var selectedDurationIdx by remember { mutableIntStateOf(2) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "GENERATE NEW KEY",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonEmerald,
                        letterSpacing = 1.sp,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it.uppercase(Locale.US) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_new_key_code_input"),
                            placeholder = { Text("Auto or custom key", fontFamily = MonoFontFamily, color = TextMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = adminFieldColors(),
                        )
                        Surface(
                            onClick = { codeInput = onGenerateRandomCode() },
                            shape = RoundedCornerShape(12.dp),
                            color = NeonCyanDim,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("admin_random_key_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = "Generate random key code",
                                tint = NeonCyan,
                                modifier = Modifier.padding(14.dp).size(22.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_new_key_label_input"),
                        placeholder = { Text("User / buyer name (optional)", fontSize = 13.sp, color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = adminFieldColors(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        durations.forEachIndexed { idx, (_, title) ->
                            FilterChip(
                                selected = selectedDurationIdx == idx,
                                onClick = { selectedDurationIdx = idx },
                                label = { Text(title, fontFamily = MonoFontFamily, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonEmeraldDim,
                                    selectedLabelColor = NeonEmerald,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedDurationIdx == idx,
                                    borderColor = HairlineDivider,
                                    selectedBorderColor = NeonEmerald,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Max Devices: $maxDevices",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            color = TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { if (maxDevices > 1) maxDevices-- },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineDivider),
                            ) { Text("-", fontWeight = FontWeight.Bold, color = TextPrimary) }
                            OutlinedButton(
                                onClick = { if (maxDevices < 25) maxDevices++ },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineDivider),
                            ) { Text("+", fontWeight = FontWeight.Bold, color = TextPrimary) }
                        }
                    }

                    Button(
                        onClick = {
                            onCreateKey(codeInput, labelInput, durations[selectedDurationIdx].first, maxDevices)
                            codeInput = ""
                            labelInput = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_create_key_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald,
                            contentColor = TextDarkOnNeon,
                        ),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CREATE KEY", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (keys.isEmpty()) {
            item {
                EmptyStateCard("No keys created yet. Generate your first access key above.")
            }
        } else {
            items(keys, key = { it.code }) { key ->
                val isExpired = key.isExpired()
                val statusColor = when {
                    key.isBanned -> NeonRose
                    isExpired -> NeonAmber
                    else -> NeonEmerald
                }
                val statusLabel = when {
                    key.isBanned -> "BANNED"
                    isExpired -> "EXPIRED"
                    else -> "ACTIVE"
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ConsoleBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = key.code,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (key.label.isNotBlank()) {
                                    Text(
                                        text = key.label,
                                        fontSize = 12.sp,
                                        color = TextPrimary,
                                    )
                                }
                            }
                            StatusPill(statusLabel, statusColor)
                        }

                        Text(
                            text = "Devices: ${key.boundDeviceIds.size}/${key.maxDevices}  •  Exp: ${formatTimestamp(key.expiresAtMs)}",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { onCopyText(key.code, "Key copied") }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy key", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onShareKey(key) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share key", tint = NeonEmerald, modifier = Modifier.size(18.dp))
                            }
                            TextButton(onClick = { onExtendKeyDays(key, 7) }) {
                                Text("+7D", fontFamily = MonoFontFamily, color = NeonAmber, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onToggleKeyBan(key) }) {
                                Icon(
                                    imageVector = if (key.isBanned) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                    contentDescription = if (key.isBanned) "Unban key" else "Ban key",
                                    tint = if (key.isBanned) NeonEmerald else NeonRose,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { onDeleteKey(key.code) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete key", tint = NeonRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminUsersTab(
    users: List<DeviceUser>,
    keys: List<LicenseKey>,
    remoteSyncMessage: String?,
    isSyncingServer: Boolean,
    onUpdateUser: (DeviceUser) -> Unit,
    onDeleteUser: (String) -> Unit,
    onSyncServerAdmin: () -> Unit,
) {
    var editingUser by remember { mutableStateOf<DeviceUser?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "REGISTERED DEVICES (${users.size})",
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                )
                OutlinedButton(
                    onClick = onSyncServerAdmin,
                    enabled = !isSyncingServer,
                    modifier = Modifier.height(48.dp).testTag("admin_sync_users_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSyncingServer) "Syncing..." else "Sync Server", fontFamily = MonoFontFamily, fontSize = 11.sp, color = NeonCyan)
                }
            }
        }

        if (!remoteSyncMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeonCyanDim,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = remoteSyncMessage,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = NeonCyan,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }

        if (users.isEmpty()) {
            item { EmptyStateCard("No devices recorded yet.") }
        } else {
            items(users, key = { it.deviceId }) { user ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ConsoleBg,
                    border = BorderStroke(
                        1.dp,
                        if (user.isBanned) NeonRose.copy(alpha = 0.5f) else HairlineDivider,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = if (user.isBanned) NeonRose else NeonEmerald,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.deviceName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = user.deviceId,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    color = NeonCyan,
                                )
                            }
                            StatusPill(
                                label = if (user.isBanned) "BANNED" else if (user.activeKey != null) "ACTIVE" else "WAITING",
                                color = if (user.isBanned) NeonRose else if (user.activeKey != null) NeonEmerald else NeonAmber,
                            )
                        }

                        Text(
                            text = "Key: ${user.activeKey ?: "None"}  •  Last: ${formatTimestamp(user.lastSeenMs)}",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                        if (user.note.isNotBlank()) {
                            Text(
                                text = "Note: ${user.note}",
                                fontSize = 11.sp,
                                color = TextMuted,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { editingUser = user }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit device", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onUpdateUser(user.copy(isBanned = !user.isBanned)) }) {
                                Icon(
                                    imageVector = if (user.isBanned) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                    contentDescription = if (user.isBanned) "Unban device" else "Ban device",
                                    tint = if (user.isBanned) NeonEmerald else NeonRose,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { onDeleteUser(user.deviceId) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete device", tint = NeonRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        var name by remember(target.deviceId) { mutableStateOf(target.deviceName) }
        var note by remember(target.deviceId) { mutableStateOf(target.note) }
        var assignedKey by remember(target.deviceId) { mutableStateOf(target.activeKey.orEmpty()) }
        var banned by remember(target.deviceId) { mutableStateOf(target.isBanned) }

        AlertDialog(
            onDismissRequest = { editingUser = null },
            containerColor = CardSurface,
            title = { Text("Edit Device User", fontFamily = MonoFontFamily, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Device Name") },
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = assignedKey,
                        onValueChange = { assignedKey = it.uppercase(Locale.US) },
                        label = { Text("Assigned Key (${keys.size} avail)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Admin Note") },
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Ban Device", color = if (banned) NeonRose else TextSecondary)
                        Switch(
                            checked = banned,
                            onCheckedChange = { banned = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = NeonRose),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateUser(
                            target.copy(
                                deviceName = name.trim().ifBlank { target.deviceName },
                                activeKey = assignedKey.trim().ifBlank { null },
                                note = note.trim(),
                                isBanned = banned,
                            ),
                        )
                        editingUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = TextDarkOnNeon),
                ) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { editingUser = null }) { Text("CANCEL", color = TextSecondary) }
            },
        )
    }
}

@Composable
internal fun AdminSettingsTab(
    settings: AppSettings,
    updateConfig: AppUpdateConfig,
    onSaveUpdateConfig: (AppUpdateConfig) -> Unit,
    onSaveSettings: (telegramUrl: String, brandTitle: String, serverUrl: String) -> Unit,
    onChangePassword: (oldPass: String, newPass: String) -> Unit,
) {
    var updEnabled by remember(updateConfig) { mutableStateOf(updateConfig.enabled) }
    var updForce by remember(updateConfig) { mutableStateOf(updateConfig.forceUpdate) }
    var updVersion by remember(updateConfig) { mutableStateOf(updateConfig.versionName) }
    var updTitle by remember(updateConfig) { mutableStateOf(updateConfig.title) }
    var updMsg by remember(updateConfig) { mutableStateOf(updateConfig.message) }
    var updLink by remember(updateConfig) { mutableStateOf(updateConfig.downloadUrl) }

    var telegramUrl by remember(settings) { mutableStateOf(settings.telegramUrl) }
    var brandTitle by remember(settings) { mutableStateOf(settings.brandTitle) }
    var serverUrl by remember(settings) { mutableStateOf(settings.serverUrl) }

    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Optional Firebase Cloud Sync (Google Sign-In only for cloud sync, never blocks app entry)
        item {
            val ctx = LocalContext.current
            val scope = rememberCoroutineScope()
            val credManager = remember(ctx) { CredentialManager.create(ctx) }
            var cloudUserEmail by remember { mutableStateOf(Firebase.auth.currentUser?.email) }
            var cloudBusy by remember { mutableStateOf(false) }
            var cloudNote by remember { mutableStateOf<String?>(null) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "FIREBASE CLOUD SYNC",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonEmerald,
                    )
                    Text(
                        text = if (cloudUserEmail != null) {
                            "Connected: $cloudUserEmail"
                        } else {
                            "Optional — connect Google only when you want to sync live keys, users, and updates to Firebase."
                        },
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                    if (!cloudNote.isNullOrBlank()) {
                        Text(cloudNote.orEmpty(), fontSize = 11.sp, color = NeonAmber)
                    }
                    if (cloudUserEmail == null) {
                        Button(
                            onClick = {
                                cloudBusy = true
                                cloudNote = null
                                onGoogleSignInClicked(
                                    context = ctx,
                                    credentialManager = credManager,
                                    onAuthSuccess = {
                                        cloudBusy = false
                                        cloudUserEmail = Firebase.auth.currentUser?.email
                                        cloudNote = "Cloud sync enabled!"
                                    },
                                    onAuthError = { msg ->
                                        cloudBusy = false
                                        cloudNote = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        cloudBusy = false
                                        cloudNote = "Sign-in cancelled."
                                    },
                                )
                            },
                            enabled = !cloudBusy,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_cloud_signin_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = TextDarkOnNeon),
                        ) {
                            Text(if (cloudBusy) "CONNECTING..." else "CONNECT GOOGLE CLOUD", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                signOutFromGoogle(credManager, scope) {
                                    cloudUserEmail = null
                                    cloudNote = "Disconnected from cloud sync."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_cloud_signout_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.6f)),
                        ) {
                            Text("DISCONNECT GOOGLE SYNC", fontFamily = MonoFontFamily, color = NeonRose, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Update Announcement Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = NeonAmber)
                        Text("APP UPDATE NOTICE", fontFamily = MonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonAmber)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Show Update Popup", color = TextPrimary, fontSize = 13.sp)
                        Switch(checked = updEnabled, onCheckedChange = { updEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Force Update (Lock App)", color = TextPrimary, fontSize = 13.sp)
                        Switch(checked = updForce, onCheckedChange = { updForce = it })
                    }

                    OutlinedTextField(
                        value = updVersion,
                        onValueChange = { updVersion = it },
                        label = { Text("Latest Version") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = updTitle,
                        onValueChange = { updTitle = it },
                        label = { Text("Update Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = updMsg,
                        onValueChange = { updMsg = it },
                        label = { Text("Changelog / Notice") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = updLink,
                        onValueChange = { updLink = it },
                        label = { Text("Download / Telegram URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )

                    Button(
                        onClick = {
                            onSaveUpdateConfig(
                                AppUpdateConfig(
                                    enabled = updEnabled,
                                    forceUpdate = updForce,
                                    versionName = updVersion,
                                    title = updTitle,
                                    message = updMsg,
                                    downloadUrl = updLink,
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_update_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = TextDarkOnNeon),
                    ) {
                        Text("SAVE UPDATE NOTICE", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Global App Settings Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("APP CONFIGURATION", fontFamily = MonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonCyan)

                    OutlinedTextField(
                        value = brandTitle,
                        onValueChange = { brandTitle = it },
                        label = { Text("App Header Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = telegramUrl,
                        onValueChange = { telegramUrl = it },
                        label = { Text("Telegram Channel URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Backend Server URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    Button(
                        onClick = { onSaveSettings(telegramUrl, brandTitle, serverUrl) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_settings_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = TextDarkOnNeon),
                    ) {
                        Text("SAVE APP SETTINGS", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Change Admin Password Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("CHANGE ADMIN PASSWORD", fontFamily = MonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonViolet)
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = adminFieldColors(),
                    )
                    Button(
                        onClick = {
                            onChangePassword(oldPass, newPass)
                            oldPass = ""
                            newPass = ""
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_change_password_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = TextPrimary),
                    ) {
                        Text("UPDATE PASSWORD", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminVaultTab(
    vaultFileCount: Int,
    vaultUnlocked: Boolean,
    integrityReport: IntegrityReport,
    onOpenVaultFiles: () -> Unit,
    onOpenVaultWebPanels: () -> Unit,
    onCopyInstallCommand: () -> Unit,
    onLockNow: () -> Unit,
) {
    val requiredPackages = remember {
        listOf(
            "aiohttp>=3.9.0",
            "httpx>=0.25.0",
            "requests>=2.31.0",
            "pycryptodome>=3.20.0",
            "protobuf>=4.25.0",
            "protobuf-decoder>=0.2.0",
            "colorama>=0.4.6",
            "google-play-scraper>=1.2.4",
            "urllib3>=2.0.0",
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(26.dp))
                        Column {
                            Text("ENCRYPTED GLORY VAULT", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = NeonEmerald, fontSize = 13.sp)
                            Text("AES-256-GCM • Admin-only memory decryption", fontSize = 11.sp, color = TextSecondary)
                        }
                    }

                    Text(
                        text = if (vaultUnlocked) {
                            "$vaultFileCount sanitized files decrypted strictly in RAM. Plaintext scripts are removed from assets/ and never written to device storage. Secrets in token_cache.json and devices.json are redacted."
                        } else {
                            "Vault is currently locked."
                        },
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp,
                    )

                    Button(
                        onClick = onOpenVaultFiles,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_open_vault_files_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = TextDarkOnNeon),
                    ) {
                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("OPEN GLORY FILES ($vaultFileCount)", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenVaultWebPanels,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_open_vault_web_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonCyan),
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("OPEN ADMIN WEB PANELS", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = NeonCyan)
                    }
                }
            }
        }

        // Admin-only Python runtime requirements info
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "PYTHON RUNTIME PACKAGES (ADMIN ONLY)",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonAmber,
                    )
                    Text(
                        text = "Android APKs cannot execute Python scripts natively without an embedded Python engine. The APK runs device/network monitoring & connects to http://127.0.0.1:20000 (or your configured URL) when your Python runner is active.",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp,
                    )
                    Text(
                        text = requiredPackages.joinToString("\n") { "• $it" },
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = NeonCyan,
                        lineHeight = 16.sp,
                    )
                    OutlinedButton(
                        onClick = onCopyInstallCommand,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_copy_pip_command_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.7f)),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("COPY TERMUX PIP COMMAND", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeonAmber)
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ConsoleBg,
                border = BorderStroke(
                    1.dp,
                    if (integrityReport.ok) NeonCyan.copy(alpha = 0.4f) else NeonRose.copy(alpha = 0.6f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (integrityReport.ok) NeonCyan else NeonRose,
                        )
                        Text(
                            text = if (integrityReport.ok) "APK INTEGRITY: VERIFIED" else "APK INTEGRITY: WARNING",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (integrityReport.ok) NeonCyan else NeonRose,
                        )
                    }
                    if (integrityReport.ok) {
                        Text(
                            text = "Package identity, debuggable flags, and runtime debugger checks passed.",
                            fontSize = 12.sp,
                            color = TextSecondary,
                        )
                    } else {
                        integrityReport.reasons.forEach { reason ->
                            Text(text = "• $reason", fontSize = 12.sp, color = NeonRose)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    OutlinedButton(
                        onClick = onLockNow,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_lock_vault_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonRose, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("LOCK & WIPE VAULT CACHE", fontFamily = MonoFontFamily, color = NeonRose, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
    ) {
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun EmptyStateCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ConsoleBg,
        border = BorderStroke(1.dp, HairlineDivider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            fontFamily = MonoFontFamily,
            fontSize = 12.sp,
            color = TextMuted,
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = HairlineDivider,
    focusedContainerColor = InputSurface,
    unfocusedContainerColor = InputSurface,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = NeonCyan,
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = TextMuted,
)
