package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.HeaderSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickHubSheet(
    brandTitle: String,
    serverUrl: String,
    isAdmin: Boolean,
    isEngineStarted: Boolean,
    isFloatingActive: Boolean,
    onDismiss: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenTelegram: () -> Unit,
    onCheckUpdate: () -> Unit,
    onToggleFloating: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onPingAndOpenSite: () -> Unit,
    onRunCommand: (String) -> Unit,
    onClearLogs: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HeaderSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "$brandTitle HUB",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFont,
                    letterSpacing = 1.4.sp,
                ),
                color = NeonCyan,
            )
            Text(
                text = "Gateway: Protected • Encrypted",
                style = MaterialTheme.typography.bodySmall,
                color = if (isEngineStarted) NeonEmerald else TextSecondary,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HubTile(
                    title = "Admin Panel",
                    subtitle = "Keys, users & vault",
                    icon = Icons.Rounded.AdminPanelSettings,
                    accent = NeonViolet,
                    onClick = onOpenAdminPanel,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_admin_tile"),
                )
                HubTile(
                    title = "Get Key",
                    subtitle = "Telegram channel",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    accent = NeonCyan,
                    onClick = {
                        onDismiss()
                        onOpenTelegram()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_telegram_tile"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HubTile(
                    title = if (isAdmin) "Server URL" else "Gateway",
                    subtitle = if (isAdmin) "Admin endpoint" else "Protected & hidden",
                    icon = Icons.Outlined.Dns,
                    accent = NeonEmerald,
                    onClick = onOpenServerConfig,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_server_tile"),
                )
                HubTile(
                    title = "Check Update",
                    subtitle = "Version notices",
                    icon = Icons.Outlined.SystemUpdate,
                    accent = NeonAmber,
                    onClick = onCheckUpdate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_update_tile"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HubTile(
                    title = if (isEngineStarted) "Ping Server" else "Ping (Locked)",
                    subtitle = if (isEngineStarted) "Open live portal" else "Tap START first",
                    icon = if (isEngineStarted) Icons.Outlined.NetworkCheck else Icons.Rounded.Lock,
                    accent = if (isEngineStarted) NeonCyan else NeonAmber,
                    onClick = onPingAndOpenSite,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_ping_tile"),
                )
                HubTile(
                    title = "Show Help",
                    subtitle = "Console commands",
                    icon = Icons.Outlined.Terminal,
                    accent = NeonEmerald,
                    onClick = { onRunCommand("help") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_help_tile"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HubTile(
                    title = if (isFloatingActive) "Floating ON" else "Floating Mode",
                    subtitle = if (isFloatingActive) "Tap to close" else "Use over apps",
                    icon = Icons.Rounded.PictureInPictureAlt,
                    accent = if (isFloatingActive) NeonEmerald else NeonCyan,
                    onClick = onToggleFloating,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_floating_tile"),
                )
                HubTile(
                    title = "Clear Console",
                    subtitle = "Reset terminal",
                    icon = Icons.Outlined.CleaningServices,
                    accent = NeonRose,
                    onClick = {
                        onClearLogs()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_clear_tile"),
                )
            }
        }
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
