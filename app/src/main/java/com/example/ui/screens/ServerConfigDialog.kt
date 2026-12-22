package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.theme.CardSurface
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.HeaderSurface
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextDarkOnNeon
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ServerConfigDialog(
    currentUrl: String,
    isAdmin: Boolean,
    lastError: String?,
    onDismiss: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSaveAndConnect: (String) -> Unit,
) {
    var draftUrl by remember(currentUrl) { mutableStateOf(currentUrl) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = HeaderSurface,
            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isAdmin) stringResource(R.string.server_config_title) else "Protected Gateway",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFont,
                        letterSpacing = 0.8.sp,
                    ),
                    color = NeonCyan,
                )

                if (isAdmin) {
                    Text(
                        text = "Admin-only endpoint configuration. Regular users never see this address.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )

                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        singleLine = true,
                        label = { Text("Server Base URL") },
                        placeholder = { Text("https://your-server-domain") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFont,
                            color = TextPrimary,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = HairlineDivider,
                            focusedLabelColor = NeonEmerald,
                            unfocusedLabelColor = TextMuted,
                            cursorColor = NeonEmerald,
                            focusedContainerColor = CardSurface,
                            unfocusedContainerColor = CardSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_url_input"),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "FOYSAL SECURE RELAY",
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald,
                            )
                            Text(
                                text = "Endpoint: •••••••••• (Hidden by Admin)",
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 12.sp,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Only Admin can view or change the gateway URL.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                if (!lastError.isNullOrBlank()) {
                    Text(
                        text = "Last status: $lastError",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = NeonCyan,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, HairlineDivider),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("server_cancel_button"),
                    ) {
                        Text("Close", color = TextSecondary)
                    }
                    if (isAdmin) {
                        Button(
                            onClick = { onSaveAndConnect(draftUrl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonEmerald,
                                contentColor = TextDarkOnNeon,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("server_connect_button"),
                        ) {
                            Text(
                                text = "Save & Ping",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenAdminPanel()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = TextDarkOnNeon,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("server_admin_login_button"),
                        ) {
                            Text(
                                text = "Admin Login",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
