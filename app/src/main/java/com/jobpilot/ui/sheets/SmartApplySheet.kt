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
import androidx.compose.material.icons.filled.ArrowDown
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.foundation.layout.size

// ============================================================================
// SMART APPLY SHEET — WebView with JS field detection, "Auto-Fill with AI"
// ============================================================================

@Composable
fun SmartApplySheet(
    formUrl: String,
    onAutoFill: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean = false,
    fieldDetectionStatus: FieldDetectionStatus = FieldDetectionStatus.IDLE,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    val sheetHeight by remember { mutableStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 300.dp, max = 600.dp)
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
                .fillMaxHeight(),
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
                    Text(text = "Smart Apply", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Auto-fill form with AI", color = colors.textSecondary, fontSize = 12.5.sp)
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(24.dp))
                }
            }

            // WebView Placeholder (actual WebView via AndroidView)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                WebViewPlaceholder(
                    url = formUrl,
                    isLoading = isLoading,
                    fieldDetectionStatus = fieldDetectionStatus,
                    colors = colors
                )
            }

            // Field Detection Status Banner
            when (fieldDetectionStatus) {
                FieldDetectionStatus.DETECTING -> {
                    DetectionBanner(
                        message = "Detecting form fields…",
                        icon = Icons.Default.AutoFixHigh,
                        color = colors.accentAmber,
                        colors = colors
                    )
                }
                FieldDetectionStatus.DETECTED -> {
                    DetectionBanner(
                        message = "12 fields detected — ready to auto-fill",
                        icon = Icons.Default.Check,
                        color = colors.accentEmerald,
                        colors = colors
                    )
                }
                FieldDetectionStatus.ERROR -> {
                    DetectionBanner(
                        message = "Could not detect fields — try manual fill",
                        icon = Icons.Default.Close,
                        color = Color(0xFFDC2626),
                        colors = colors
                    )
                }
                else -> {}
            }

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Auto-Fill with AI — Primary Emerald
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accentEmerald, RoundedCornerShape(999.dp))
                        .onClick(onAutoFill),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text(text = "Auto-Fill with AI", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Submit Application — Obsidian
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.inkCta, RoundedCornerShape(999.dp))
                        .onClick(onSubmit),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Submit Application", color = colors.inkCtaText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = colors.inkCtaText, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

// ============================================================================
// WEBVIEW PLACEHOLDER — Replace with actual AndroidView(WebView)
// ============================================================================

@Composable
fun WebViewPlaceholder(
    url: String,
    isLoading: Boolean,
    fieldDetectionStatus: FieldDetectionStatus,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainer, RoundedCornerShape(16.dp))
            .border(1.dp, colors.borderHairline, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = colors.accentEmerald,
                    modifier = Modifier.size(32.dp)
                )
                Text(text = "Loading form…", color = colors.textSecondary, fontSize = 13.sp)
            } else {
                Icon(
                    imageVector = Icons.Default.ArrowDown,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(48.dp)
                )
                Text(text = "WebView: $url", color = colors.textSecondary, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                Text(text = "Replace with AndroidView(WebView) for production", color = colors.textMuted, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))

                // Field detection indicator
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Form Fields", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        when (fieldDetectionStatus) {
                            FieldDetectionStatus.DETECTED -> {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .background(colors.accentEmeraldTint, RoundedCornerShape(999.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = colors.accentEmerald, modifier = Modifier.size(12.dp).padding(end = 4.dp))
                                        Text(text = "12 detected", color = colors.accentEmerald, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            FieldDetectionStatus.DETECTING -> {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .background(colors.accentAmberTint, RoundedCornerShape(999.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        color = colors.accentAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// DETECTION BANNER
// ============================================================================

@Composable
fun DetectionBanner(
    message: String,
    icon: androidx.compose.material.icons.filled.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp).padding(end = 8.dp))
            Text(text = message, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

enum class FieldDetectionStatus {
    IDLE, DETECTING, DETECTED, ERROR
}