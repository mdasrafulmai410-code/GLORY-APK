package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ConnectionState
import com.example.ui.ConsoleEntry
import com.example.ui.LogKind
import com.example.ui.MainUiState
import com.example.ui.theme.ConsoleBg
import com.example.ui.theme.DotGreen
import com.example.ui.theme.DotRed
import com.example.ui.theme.DotYellow
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.HeaderSurface
import com.example.ui.theme.InputSurface
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanDim
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonEmeraldDim
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonMint
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonRoseBorder
import com.example.ui.theme.NeonRoseDim
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextDarkOnNeon
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ConsoleScreen(
    state: MainUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    onCommandChange: (String) -> Unit,
    onSendCommand: () -> Unit,
    onRunQuickCommand: (String) -> Unit,
    onRecallHistory: () -> Unit,
    onCopyLogs: () -> Unit,
    onOpenServerDialog: () -> Unit,
    onOpenQuickHub: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenTelegram: () -> Unit,
    onOpenLivePortal: () -> Unit,
    onToggleFloating: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(state.logs.size) {
        if (state.logs.isNotEmpty()) {
            listState.animateScrollToItem(state.logs.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        // Subtle atmospheric botanical/smoky background matching the reference screenshot
        Image(
            painter = painterResource(id = R.drawable.img_ambient_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.65f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .widthIn(max = 720.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeaderBar(
                brandTitle = state.appSettings.brandTitle,
                connectionState = state.connectionState,
                isFloatingActive = state.isFloatingActive,
                onOpenQuickHub = onOpenQuickHub,
                onOpenServerDialog = onOpenServerDialog,
                onOpenAdminPanel = onOpenAdminPanel,
                onToggleFloating = onToggleFloating,
            )

            val isActiveSession = state.connectionState == ConnectionState.ONLINE ||
                state.connectionState == ConnectionState.CONNECTING
            AnimatedVisibility(
                visible = isActiveSession,
                enter = fadeIn(tween(260)) + expandVertically(spring(dampingRatio = 0.78f)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(220)),
            ) {
                FoysalActiveHudCard(
                    connectionState = state.connectionState,
                    cycleCount = state.localCycleCount,
                    latencyMs = state.lastLatencyMs,
                    onOpenTelegram = onOpenTelegram,
                    onOpenLivePortal = onOpenLivePortal,
                )
            }

            LiveConsoleCard(
                connectionState = state.connectionState,
                logs = state.logs,
                listState = listState,
                onCopyLogs = onCopyLogs,
                onOpenServerDialog = onOpenServerDialog,
                onOpenQuickHub = onOpenQuickHub,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            ActionButtonsRow(
                connectionState = state.connectionState,
                onStart = onStart,
                onStop = onStop,
                onRestart = onRestart,
            )

            TermuxQuickKeysBar(
                onRunCommand = onRunQuickCommand,
            )

            CommandInputBar(
                value = state.commandInput,
                onValueChange = onCommandChange,
                onSend = onSendCommand,
                onRecallHistory = onRecallHistory,
            )
        }
    }
}

@Composable
private fun HeaderBar(
    brandTitle: String,
    connectionState: ConnectionState,
    isFloatingActive: Boolean,
    onOpenQuickHub: () -> Unit,
    onOpenServerDialog: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onToggleFloating: () -> Unit,
) {
    val headerBorder = Brush.horizontalGradient(
        colors = listOf(NeonEmerald, NeonCyan, NeonViolet, NeonEmerald)
    )
    val statusText = when (connectionState) {
        ConnectionState.IDLE -> stringResource(R.string.status_ready)
        ConnectionState.CONNECTING -> stringResource(R.string.status_connecting)
        ConnectionState.ONLINE -> stringResource(R.string.status_online)
        ConnectionState.PAUSED -> stringResource(R.string.console_state_paused)
        ConnectionState.OFFLINE -> stringResource(R.string.status_offline)
    }
    val statusColor = when (connectionState) {
        ConnectionState.ONLINE -> NeonEmerald
        ConnectionState.CONNECTING -> NeonAmber
        ConnectionState.PAUSED -> NeonRose
        ConnectionState.OFFLINE -> NeonCyan
        ConnectionState.IDLE -> NeonCyan
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HeaderSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, headerBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.6.dp,
                        brush = Brush.sweepGradient(listOf(NeonCyan, NeonViolet, NeonEmerald, NeonCyan)),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onOpenQuickHub)
                    .testTag("header_avatar_button"),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_foysal_emblem),
                    contentDescription = stringResource(R.string.cd_brand_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = brandTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.width(4.dp))

            // Floating Overlay Window toggle button
            IconButton(
                onClick = onToggleFloating,
                modifier = Modifier.testTag("header_floating_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = if (isFloatingActive) "Close floating bubble" else "Open floating bubble",
                    tint = if (isFloatingActive) NeonEmerald else NeonCyan,
                    modifier = Modifier.size(22.dp),
                )
            }

            // Glowing circular ADMIN badge replacing VIP
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1A1E3D), Color(0xFF0A0E1A))
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(NeonCyan, NeonViolet, NeonMagenta)),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onOpenAdminPanel)
                    .testTag("admin_badge_button"),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = "Open Admin Panel",
                        tint = NeonCyan,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.admin_badge_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.sp,
                            lineHeight = 8.sp,
                            letterSpacing = 0.3.sp,
                        ),
                        color = NeonCyan,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Outlined • Ready status pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenServerDialog)
                    .testTag("status_pill_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGroteskFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = statusColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoysalActiveHudCard(
    connectionState: ConnectionState,
    cycleCount: Int,
    latencyMs: Long?,
    onOpenTelegram: () -> Unit,
    onOpenLivePortal: () -> Unit,
) {
    val pulseTransition = rememberInfiniteTransition(label = "foysal_hud_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val isOnline = connectionState == ConnectionState.ONLINE
    val statusBadge = if (isOnline) "ACTIVE" else "SYNCING"
    val statusAccent = if (isOnline) NeonEmerald else NeonAmber
    val hudBorder = Brush.horizontalGradient(
        listOf(
            NeonEmerald.copy(alpha = pulseAlpha),
            NeonCyan,
            NeonViolet.copy(alpha = 0.9f),
            NeonMagenta.copy(alpha = pulseAlpha),
        )
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HeaderSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.5.dp, hudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("foysal_active_hud_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            NeonEmerald.copy(alpha = 0.10f),
                            NeonCyan.copy(alpha = 0.06f),
                            NeonViolet.copy(alpha = 0.08f),
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(listOf(NeonCyan, NeonEmerald, NeonGold, NeonViolet, NeonCyan)),
                            shape = CircleShape,
                        )
                        .padding(2.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_foysal_emblem),
                        contentDescription = stringResource(R.string.cd_brand_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "FOYSAL",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.2.sp,
                                fontSize = 16.sp,
                            ),
                            color = TextPrimary,
                        )
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Verified Foysal session",
                            tint = NeonCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = statusBadge,
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    val subtitle = buildString {
                        append("Protected Session")
                        if (cycleCount > 0) append(" • #$cycleCount")
                        if (latencyMs != null) append(" • ${latencyMs}ms")
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 10.5.sp,
                        ),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onOpenTelegram,
                    shape = RoundedCornerShape(12.dp),
                    color = NeonCyanDim.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hud_telegram_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TELEGRAM",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.sp,
                            color = NeonCyan,
                            maxLines = 1,
                        )
                    }
                }

                Surface(
                    onClick = onOpenLivePortal,
                    shape = RoundedCornerShape(12.dp),
                    color = NeonEmeraldDim.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, NeonEmerald),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hud_ping_portal_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NetworkCheck,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PING PORTAL",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.sp,
                            color = NeonEmerald,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveConsoleCard(
    connectionState: ConnectionState,
    logs: List<ConsoleEntry>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onCopyLogs: () -> Unit,
    onOpenServerDialog: () -> Unit,
    onOpenQuickHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val frameBorder = Brush.verticalGradient(
        colors = listOf(
            NeonCyan,
            NeonEmerald.copy(alpha = 0.9f),
            NeonCyan.copy(alpha = 0.85f),
            NeonViolet,
            NeonMagenta,
        )
    )
    val stateLabel = when (connectionState) {
        ConnectionState.IDLE -> stringResource(R.string.console_state_idle)
        ConnectionState.CONNECTING -> "SYNC"
        ConnectionState.ONLINE -> stringResource(R.string.console_state_active)
        ConnectionState.PAUSED -> stringResource(R.string.console_state_paused)
        ConnectionState.OFFLINE -> stringResource(R.string.console_state_error)
    }
    val stateColor = when (connectionState) {
        ConnectionState.ONLINE -> NeonEmerald
        ConnectionState.CONNECTING -> NeonAmber
        ConnectionState.PAUSED -> NeonRose
        ConnectionState.OFFLINE -> NeonRose
        ConnectionState.IDLE -> NeonCyan
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ConsoleBg.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, frameBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sub-header bar with traffic lights, LIVE CONSOLE, IDLE, copy & profile icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HeaderSurface.copy(alpha = 0.72f))
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(DotRed))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(DotYellow))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(DotGreen))
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = stringResource(R.string.console_title),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFont,
                        letterSpacing = 1.1.sp,
                        fontSize = 11.sp,
                    ),
                    color = TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )

                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFont,
                        letterSpacing = 0.9.sp,
                    ),
                    color = stateColor,
                )

                IconButton(
                    onClick = onCopyLogs,
                    modifier = Modifier.testTag("copy_logs_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_logs),
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = onOpenServerDialog,
                    modifier = Modifier.testTag("server_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = stringResource(R.string.cd_open_server_settings),
                        tint = NeonPink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = HairlineDivider)

            // Main obsidian terminal viewport with centered winged-crest watermark
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(ConsoleBg),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_console_watermark),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .align(Alignment.Center)
                        .alpha(0.26f),
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 12.dp,
                        bottom = 72.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    items(logs, key = { it.id }) { entry ->
                        ConsoleLogLine(entry = entry)
                    }
                }

                // Floating circular rainbow-ring emblem button in bottom-right corner
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .minimumInteractiveComponentSize()
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF0E1B26), Color(0xFF04070B))
                            )
                        )
                        .border(
                            width = 2.5.dp,
                            brush = Brush.sweepGradient(
                                listOf(NeonCyan, NeonEmerald, NeonGold, NeonMagenta, NeonViolet, NeonCyan)
                            ),
                            shape = CircleShape,
                        )
                        .clickable(onClick = onOpenQuickHub)
                        .testTag("quick_hub_fab"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "FY",
                            style = TextStyle(
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp,
                                color = TextPrimary,
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(NeonGold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleLogLine(entry: ConsoleEntry) {
    if (entry.kind == LogKind.BOOT) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = NeonCyan, fontWeight = FontWeight.Medium)) {
                    append("Terminal Ready")
                }
                withStyle(SpanStyle(color = TextSecondary)) {
                    append(" - Tap ")
                }
                withStyle(SpanStyle(color = NeonEmerald, fontWeight = FontWeight.Bold)) {
                    append("START")
                }
                withStyle(SpanStyle(color = TextSecondary)) {
                    append(".")
                }
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        )
        return
    }

    val color = when (entry.kind) {
        LogKind.INFO -> NeonCyan
        LogKind.SUCCESS -> NeonEmerald
        LogKind.WARN -> NeonAmber
        LogKind.ERROR -> NeonRose
        LogKind.COMMAND -> NeonMint
        LogKind.DATA -> TextPrimary.copy(alpha = 0.90f)
        LogKind.BOOT -> NeonCyan
    }

    Text(
        text = buildAnnotatedString {
            if (entry.timestamp.isNotEmpty() && entry.kind != LogKind.DATA) {
                withStyle(SpanStyle(color = TextMuted)) {
                    append("[${entry.timestamp}] ")
                }
            }
            withStyle(
                SpanStyle(
                    color = color,
                    fontWeight = if (entry.kind == LogKind.COMMAND || entry.kind == LogKind.SUCCESS) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    },
                )
            ) {
                append(entry.message)
            }
        },
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 12.sp,
            lineHeight = 17.sp,
        ),
    )
}

@Composable
private fun ActionButtonsRow(
    connectionState: ConnectionState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
) {
    val isActive = connectionState == ConnectionState.ONLINE || connectionState == ConnectionState.CONNECTING

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NeonPillButton(
            label = stringResource(R.string.action_start),
            icon = Icons.Filled.PlayArrow,
            accent = NeonEmerald,
            container = NeonEmeraldDim,
            borderColor = NeonEmerald,
            onClick = onStart,
            modifier = Modifier
                .weight(1f)
                .testTag("start_button"),
        )
        NeonPillButton(
            label = stringResource(R.string.action_stop),
            icon = Icons.Filled.Stop,
            accent = if (isActive) NeonRose else NeonRose.copy(alpha = 0.65f),
            container = NeonRoseDim,
            borderColor = if (isActive) NeonRose else NeonRoseBorder,
            onClick = onStop,
            modifier = Modifier
                .weight(1f)
                .testTag("stop_button"),
        )
        NeonPillButton(
            label = stringResource(R.string.action_restart),
            icon = Icons.Filled.Refresh,
            accent = NeonCyan,
            container = NeonCyanDim,
            borderColor = NeonCyan,
            onClick = onRestart,
            modifier = Modifier
                .weight(1f)
                .testTag("restart_button"),
        )
    }
}

@Composable
private fun NeonPillButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = container.copy(alpha = 0.88f),
        border = BorderStroke(1.3.dp, borderColor),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFont,
                    fontSize = 12.sp,
                    letterSpacing = 1.0.sp,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val TermuxQuickCommands = listOf(
    "ls",
    "pwd",
    "ping",
    "net",
    "df -h",
    "free -m",
    "uname",
    "curl",
    "portal",
    "history",
    "help",
    "clear",
)

@Composable
private fun TermuxQuickKeysBar(
    onRunCommand: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        items(TermuxQuickCommands) { cmd ->
            val accent = when (cmd) {
                "clear" -> NeonRose
                "ping", "net", "portal", "curl" -> NeonCyan
                else -> NeonEmerald
            }
            val tagSlug = cmd.replace(" ", "_").replace("-", "")
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onRunCommand(cmd) }
                    .testTag("termux_chip_$tagSlug"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HeaderSurface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = cmd,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.3.sp,
                        ),
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onRecallHistory: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = InputSurface.copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(NeonEmerald.copy(alpha = 0.5f), HairlineDivider, NeonCyan.copy(alpha = 0.5f))
            ),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "~ $",
                style = TextStyle(
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = NeonEmerald,
                ),
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = stringResource(R.string.command_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 13.sp,
                        ),
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 13.5.sp,
                        color = TextPrimary,
                    ),
                    cursorBrush = SolidColor(NeonEmerald),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_input"),
                )
            }

            // Recall last command from Termux history (48dp touch target)
            IconButton(
                onClick = onRecallHistory,
                modifier = Modifier.testTag("recall_command_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.cd_recall_command),
                    tint = NeonCyan.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp),
                )
            }

            // Solid mint circular send button (48dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSend)
                    .testTag("send_command_button"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(NeonEmerald, NeonMint))
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send_command),
                        tint = TextDarkOnNeon,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
