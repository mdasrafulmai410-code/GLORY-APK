package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.WebPanelTab
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ConsoleBg
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.HeaderSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPanelsScreen(
    activeTab: WebPanelTab,
    useLiveServer: Boolean,
    serverUrl: String,
    vaultHtml: String?,
    onSelectTab: (WebPanelTab) -> Unit,
    onToggleSource: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var reloadCounter by remember { mutableIntStateOf(0) }
    val targetUrl = remember(activeTab, useLiveServer, serverUrl) {
        if (useLiveServer) {
            "${serverUrl.trimEnd('/')}${activeTab.serverRoute}"
        } else {
            "vault://${activeTab.assetFile}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Surface(
            color = HeaderSurface,
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(listOf(NeonCyan.copy(0.65f), NeonEmerald.copy(0.65f))),
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("web_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = NeonCyan,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.web_panels_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskFont,
                            letterSpacing = 1.sp,
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = if (useLiveServer) "Live: Protected Gateway (${activeTab.serverRoute})" else "Encrypted vault preview: ${activeTab.assetFile}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                        color = if (useLiveServer) NeonEmerald else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onToggleSource,
                    modifier = Modifier.testTag("web_toggle_source_button"),
                ) {
                    Icon(
                        imageVector = if (useLiveServer) Icons.Outlined.CloudQueue else Icons.Outlined.FolderOpen,
                        contentDescription = stringResource(R.string.cd_toggle_source),
                        tint = if (useLiveServer) NeonEmerald else NeonCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = { reloadCounter++ },
                    modifier = Modifier.testTag("web_reload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_web),
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Tabs for login.html, dashboard.html, index.html, admin.html
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WebPanelTab.entries.forEach { tab ->
                FilterChip(
                    selected = tab == activeTab,
                    onClick = { onSelectTab(tab) },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CardSurface,
                        labelColor = TextSecondary,
                        selectedContainerColor = NeonCyan.copy(alpha = 0.16f),
                        selectedLabelColor = NeonCyan,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = tab == activeTab,
                        borderColor = HairlineDivider,
                        selectedBorderColor = NeonCyan.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.testTag("web_tab_${tab.name.lowercase()}"),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ConsoleBg,
            border = BorderStroke(1.dp, HairlineDivider),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        setBackgroundColor(android.graphics.Color.parseColor("#05080D"))
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webViewClient = WebViewClient()
                    }
                },
                update = { webView ->
                    val tagKey = "$targetUrl|$reloadCounter|${vaultHtml?.hashCode() ?: 0}"
                    if (webView.tag != tagKey) {
                        webView.tag = tagKey
                        if (useLiveServer) {
                            webView.loadUrl(targetUrl)
                        } else {
                            val html = vaultHtml
                                ?: "<html><body style='background:#05080D;color:#E05263;font-family:monospace;padding:24px;'>Vault locked — Admin authentication required.</body></html>"
                            webView.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
