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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardActions
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation

// ============================================================================
// API KEY SHEET — EncryptedSharedPreferences inputs for Gemini, Serper keys
// ============================================================================

data class ApiKeyState(
    val geminiKey: String = "",
    val serperKey: String = "",
    val geminiStatus: KeyStatus = KeyStatus.NOT_SET,
    val serperStatus: KeyStatus = KeyStatus.NOT_SET
)

enum class KeyStatus { NOT_SET, VALIDATING, VALID, INVALID }

@Composable
fun ApiKeySheet(
    currentState: ApiKeyState,
    onSave: (String, String) -> Unit,  // geminiKey, serperKey
    onValidateGemini: (String) -> Unit,
    onValidateSerper: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    var geminiKey by remember { mutableStateOf(currentState.geminiKey) }
    var serperKey by remember { mutableStateOf(currentState.serperKey) }
    var showGemini by remember { mutableStateOf(false) }
    var showSerper by remember { mutableStateOf(false) }
    var geminiStatus by remember { mutableStateOf(currentState.geminiStatus) }
    var serperStatus by remember { mutableStateOf(currentState.serperStatus) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 380.dp, max = 550.dp)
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
                                .background(colors.inkCta.copy(alpha = 0.15f), RoundedCornerShape(999.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = colors.inkCta, modifier = Modifier.size(16.dp))
                        }
                        Text(text = "BYO API Keys", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(text = "Stored encrypted on device", color = colors.textSecondary, fontSize = 12.5.sp)
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(24.dp))
                }
            }

            // Info Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .background(colors.accentEmeraldTint, RoundedCornerShape(12.dp))
                    .border(1.dp, colors.accentEmerald.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = colors.accentEmerald, modifier = Modifier.size(16.dp).padding(end = 8.dp))
                    Text(
                        text = "Keys are encrypted with Android Keystore + EncryptedSharedPreferences. Never sent to our servers.",
                        color = colors.accentEmerald,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Gemini Key Field
            ApiKeyField(
                label = "Gemini API Key",
                subtitle = "For AI form filling & resume tailoring",
                icon = Icons.Default.Key,
                iconColor = colors.inkCta,
                value = geminiKey,
                onValueChange = { geminiKey = it },
                onValidateClick = { onValidateGemini(geminiKey) },
                status = geminiStatus,
                showPassword = showGemini,
                onShowPasswordToggle = { showGemini = !showGemini },
                isValidating = (geminiStatus == KeyStatus.VALIDATING),
                colors = colors
            )

            // Serper Key Field
            ApiKeyField(
                label = "Serper API Key",
                subtitle = "For live job search & keyword benchmarking",
                icon = Icons.Default.Key,
                iconColor = colors.accentEmerald,
                value = serperKey,
                onValueChange = { serperKey = it },
                onValidateClick = { onValidateSerper(serperKey) },
                status = serperStatus,
                showPassword = showSerper,
                onShowPasswordToggle = { showSerper = !showSerper },
                isValidating = (serperStatus == KeyStatus.VALIDATING),
                colors = colors
            )

            // Bottom Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cancel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceContainer, RoundedCornerShape(999.dp))
                        .border(1.dp, colors.borderHairline, RoundedCornerShape(999.dp))
                        .onClick(onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Cancel", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }

                // Save Keys — Primary Obsidian
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            color = if (geminiKey.isBlank() && serperKey.isBlank()) colors.textMuted else colors.inkCta,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .onClick { if (geminiKey.isNotBlank() || serperKey.isNotBlank()) onSave(geminiKey, serperKey) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Save Keys", color = colors.inkCtaText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================================
// API KEY FIELD — Input with validation status, show/hide toggle
// ============================================================================

@Composable
fun ApiKeyField(
    label: String,
    subtitle: String,
    icon: androidx.compose.material.icons.filled.ImageVector,
    iconColor: Color,
    value: String,
    onValueChange: (String) -> Unit,
    onValidateClick: () -> Unit,
    status: KeyStatus,
    showPassword: Boolean,
    onShowPasswordToggle: () -> Unit,
    isValidating: Boolean = false,
    modifier: Modifier = Modifier,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    val visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = label, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(text = subtitle, color = colors.textSecondary, fontSize = 11.sp)
                }
            }

            // Status Badge
            when (status) {
                KeyStatus.VALID -> {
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
                            Text(text = "Valid", color = colors.accentEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                KeyStatus.INVALID -> {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .background(Color(0xFFFEF2F2), RoundedCornerShape(999.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(12.dp).padding(end = 4.dp))
                            Text(text = "Invalid", color = Color(0xFFDC2626), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                KeyStatus.VALIDATING -> {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .background(colors.accentAmberTint, RoundedCornerShape(999.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = colors.accentAmber,
                            modifier = Modifier.size(16.dp).padding(horizontal = 4.dp)
                        )
                    }
                }
                else -> {}
            }
        }

        // Input Field
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainer, RoundedCornerShape(12.dp))
                .border(1.dp, colors.borderHairline, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 0.dp),
                visualTransformation = visualTransformation,
                colors = TextFieldDefaults.textFieldColors(
                    containerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    textColor = colors.textPrimary,
                    placeholderColor = colors.textMuted,
                    cursorColor = colors.accentEmerald
                ),
                textStyle = JobPilotTypography.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                keyboardOptions = KeyboardOptions.Default,
                keyboardActions = KeyboardActions(onDone = { /* handled */ }),
                placeholder = { Text("Enter API key", color = colors.textMuted, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace) },
                trailingIcon = {
                    IconButton(onClick = onShowPasswordToggle) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showPassword) "Hide key" else "Show key",
                            tint = colors.textMuted,
                            modifier = Modifier.size(20.dp).padding(end = 4.dp)
                        )
                    }
                }
            )
        }

        // Validate Button (only show if not validated)
        if (status == KeyStatus.NOT_SET || status == KeyStatus.INVALID) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(iconColor.copy(alpha = 0.1f), RoundedCornerShape(999.dp))
                    .border(1.dp, iconColor.copy(alpha = 0.3f), RoundedCornerShape(999.dp))
                    .onClick(onValidateClick),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isValidating) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = iconColor,
                            modifier = Modifier.size(16.dp).padding(end = 8.dp)
                        )
                    } else {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = iconColor, modifier = Modifier.size(16.dp).padding(end = 8.dp))
                    }
                    Text(text = "Validate Key", color = iconColor, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}