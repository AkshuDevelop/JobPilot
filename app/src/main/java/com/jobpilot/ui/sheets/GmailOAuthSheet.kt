package com.jobpilot.ui.sheets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.ui.theme.JobPilotAnimation
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.IconButton

// ============================================================================
// GMAIL OAUTH SHEET — Google Sign-In flow, gmail.send scope, token status
// ============================================================================

data class GmailOAuthState(
    val isConnected: Boolean = false,
    val email: String? = null,
    val scopes: List<String> = emptyList(),
    val status: OAuthStatus = OAuthStatus.DISCONNECTED
)

enum class OAuthStatus { DISCONNECTED, CONNECTING, CONNECTED, ERROR, REVOKED }

@Composable
fun GmailOAuthSheet(
    state: GmailOAuthState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 350.dp, max = 500.dp)
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(colors.surfaceContainerLowest, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .border(width = 1.dp, color = colors.borderStrong, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .shadow(Shadow(
                ambient = Color.Transparent,
                spot = Color.Black.copy(alpha = 0.2f),
                blurRadius = 44.dp,
                offset = androidx.compose.ui.geometry.Offset(0f, -18f)
            )),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        color = colors.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.borderStrong, RoundedCornerShape(999.dp))
                )
            }

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.accentAmber.copy(alpha = 0.15f), RoundedCornerShape(999.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Mail, contentDescription = null, tint = colors.accentAmber, modifier = Modifier.size(16.dp))
                        }
                        Text(text = "Gmail OAuth", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(text = "Send referrals via Gmail API", color = colors.textSecondary, fontSize = 12.5.sp)
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(24.dp))
                }
            }

            // Connection Status Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when (state.status) {
                        OAuthStatus.CONNECTED -> colors.accentEmeraldTint
                        OAuthStatus.CONNECTING -> colors.accentAmberTint
                        OAuthStatus.ERROR -> Color(0xFFFEF2F2)
                        else -> colors.surfaceContainerLow
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.ui.graphics.BorderStroke(
                    width = 1.dp,
                    color = when (state.status) {
                        OAuthStatus.CONNECTED -> colors.accentEmerald.copy(alpha = 0.3f)
                        OAuthStatus.CONNECTING -> colors.accentAmber.copy(alpha = 0.3f)
                        OAuthStatus.ERROR -> Color(0xFFDC2626).copy(alpha = 0.3f)
                        else -> colors.borderHairline
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Status Indicator
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(statusColor(state.status, colors))
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = statusLabel(state.status),
                                    color = statusColor(state.status, colors),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                state.email?.let {
                                    Text(text = it, color = colors.textSecondary, fontSize = 12.5.sp)
                                }
                            }
                        }

                        // Connect/Disconnect Button
                        if (state.status == OAuthStatus.CONNECTED) {
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFFEF2F2), RoundedCornerShape(999.dp))
                                    .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.3f), RoundedCornerShape(999.dp))
                                    .onClick(onDisconnect),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Settings, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                    Text(text = "Disconnect", color = Color(0xFFDC2626), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.accentAmber, RoundedCornerShape(999.dp))
                                    .onClick(onConnect),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.status == OAuthStatus.CONNECTING) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(text = "Connect Gmail", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Scopes
                    if (state.scopes.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "Granted Scopes", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            state.scopes.forEach { scope ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = scope, color = colors.textSecondary, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = colors.accentEmerald, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    // Error Message
                    if (state.status == OAuthStatus.ERROR) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(Color(0xFFFEF2F2), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp).padding(end = 8.dp))
                                Text(text = "Connection failed. Please try again.", color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            // Info Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InfoRow(
                    icon = Icons.Default.Mail,
                    iconColor = colors.accentEmerald,
                    title = "Send Referral Emails",
                    description = "JobPilot will send referral requests on your behalf using the Gmail API",
                    colors = colors
                )

                InfoRow(
                    icon = Icons.Default.Settings,
                    iconColor = colors.accentAmber,
                    title = "gmail.send Scope Only",
                    description = "Minimal permission — only allows sending emails, no read access to your inbox",
                    colors = colors
                )

                InfoRow(
                    icon = Icons.Default.Sync,
                    iconColor = colors.inkCta,
                    title = "Secure Token Storage",
                    description = "OAuth tokens encrypted with Android Keystore. Revocable anytime from Google Account settings",
                    colors = colors
                )
            }

            // Bottom Action (only if not connected)
            if (state.status != OAuthStatus.CONNECTED) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(200.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.accentAmber, RoundedCornerShape(999.dp))
                            .onClick(onConnect),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.status == OAuthStatus.CONNECTING) {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = "Connect Gmail", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// INFO ROW
// ============================================================================

@Composable
fun InfoRow(
    icon: androidx.compose.material.icons.filled.ImageVector,
    iconColor: Color,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(16.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = description, color = colors.textSecondary, fontSize = 11.5.sp)
        }
    }
}

// ============================================================================
// HELPERS
// ============================================================================

private fun statusLabel(status: OAuthStatus): String {
    return when (status) {
        OAuthStatus.DISCONNECTED -> "Not Connected"
        OAuthStatus.CONNECTING -> "Connecting…"
        OAuthStatus.CONNECTED -> "Connected"
        OAuthStatus.ERROR -> "Connection Error"
        OAuthStatus.REVOKED -> "Access Revoked"
    }
}

private fun statusColor(status: OAuthStatus, colors: JobPilotColors): Color {
    return when (status) {
        OAuthStatus.DISCONNECTED -> colors.textMuted
        OAuthStatus.CONNECTING -> colors.accentAmber
        OAuthStatus.CONNECTED -> colors.accentEmerald
        OAuthStatus.ERROR -> Color(0xFFDC2626)
        OAuthStatus.REVOKED -> colors.accentAmber
    }
}