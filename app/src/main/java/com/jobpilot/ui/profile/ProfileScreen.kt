package com.jobpilot.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.data.db.entities.ResumeProfileEntity
import com.jobpilot.ui.components.StatusBar
import com.jobpilot.ui.theme.AppearanceMode
import com.jobpilot.ui.theme.JobPilotColors
import com.jobpilot.ui.theme.JobPilotShapes
import com.jobpilot.ui.theme.LocalJobPilotColors
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onNavigateToHome: () -> Unit,
    onNavigateToApplications: () -> Unit,
    onNavigateToReferrals: () -> Unit
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle(ProfileViewModel.ProfileStats(0, 0, 0, 0.0))
    val appearanceMode by viewModel.appearanceMode.collectAsStateWithLifecycle(AppearanceMode.SYSTEM)
    val dailyScanEnabled by viewModel.dailyScanEnabled.collectAsStateWithLifecycle(true)
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle(true)
    val dailyCap by viewModel.dailyApplicationCap.collectAsStateWithLifecycle(20)
    val latestResume by viewModel.latestResume.collectAsStateWithLifecycle(null)
    val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle("")
    val serperApiKey by viewModel.serperApiKey.collectAsStateWithLifecycle("")
    val gmailConnected by viewModel.gmailConnected.collectAsStateWithLifecycle(false)
    val gmailAccount by viewModel.gmailAccount.collectAsStateWithLifecycle("")
    val colors = LocalJobPilotColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Status Bar
        StatusBar()

        // Scrollable Content
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 100.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Stats Section
            ProfileSection(title = "Stats", icon = Icons.Default.Person) {
                StatsGrid(stats = stats)
            }

            // Appearance Section
            ProfileSection(title = "Appearance", icon = Icons.Default.Palette) {
                AppearanceSelector(
                    currentMode = appearanceMode,
                    onModeSelected = { viewModel.setAppearanceMode(it) }
                )
            }

            // Notifications Section
            ProfileSection(title = "Notifications", icon = Icons.Default.Notifications) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToggleRow(
                        title = "Daily Background Scan",
                        subtitle = "Automatically discover new jobs daily",
                        checked = dailyScanEnabled,
                        onCheckedChange = { viewModel.setDailyScanEnabled(it) }
                    )
                    ToggleRow(
                        title = "Push Notifications",
                        subtitle = "Receive updates on applications and referrals",
                        checked = notificationsEnabled,
                        onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                    )
                    SliderRow(
                        title = "Daily Application Cap",
                        subtitle = "Maximum applications sent per day",
                        value = dailyCap.toFloat(),
                        min = 5f,
                        max = 50f,
                        onValueChange = { viewModel.setDailyApplicationCap(it.toInt()) }
                    )
                }
            }

            // API Keys Section
            ProfileSection(title = "API Keys", icon = Icons.Default.Key) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ApiKeyRow(
                        title = "Gemini API Key",
                        subtitle = "For resume tailoring and chat",
                        value = geminiApiKey,
                        onValueChange = { newValue ->
                            // Update in ViewModel
                        },
                        onSaveClick = { viewModel.saveApiKeys(geminiApiKey, serperApiKey) }
                    )
                    ApiKeyRow(
                        title = "Serper API Key",
                        subtitle = "For hidden job discovery",
                        value = serperApiKey,
                        onValueChange = { newValue ->
                            // Update in ViewModel
                        },
                        onSaveClick = { viewModel.saveApiKeys(geminiApiKey, serperApiKey) }
                    )
                }
            }

            // Resume Section
            ProfileSection(title = "Resume", icon = Icons.Default.Description) {
                ResumeCard(
                    resume = latestResume,
                    onUploadClick = { /* Handle upload */ }
                )
            }

            // Gmail OAuth Section
            ProfileSection(title = "Gmail", icon = Icons.Default.Email) {
                GmailCard(
                    connected = gmailConnected,
                    account = gmailAccount,
                    onConnectClick = { viewModel.startGmailOAuth(LocalContext.current as android.app.Activity) },
                    onDisconnectClick = { viewModel.disconnectGmail() },
                    remainingSends = viewModel.getRemainingDailySends()
                )
            }

            // About Section
            ProfileSection(title = "About", icon = Icons.Default.Info) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("JobPilot v0.1.0", color = colors.textSecondary, fontSize = 14.sp)
                    Text("Free, personal, BYO-API job hunting automation", color = colors.textMuted, fontSize = 12.sp)
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        androidx.compose.material3.TextButton(onClick = { /* Privacy policy */ }) {
                            Text("Privacy Policy", color = colors.textPrimary, fontSize = 13.sp)
                        }
                        androidx.compose.material3.TextButton(onClick = { /* Terms */ }) {
                            Text("Terms of Service", color = colors.textPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSection(
    title: String,
    icon: androidx.compose.material.icons.filled.ImageVector,
    content: @Composable () -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = JobPilotShapes.large,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.textPrimary
        ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentEmerald,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(12.dp))
            content()
        }
    }
}

@Composable
fun StatsGrid(stats: ProfileViewModel.ProfileStats, colors: JobPilotColors = LocalJobPilotColors.current) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            title = "Jobs Found",
            value = stats.jobsDiscovered.toString(),
            icon = Icons.Default.Search,
            color = colors.accentEmerald
        )
        StatCard(
            title = "Apps Sent",
            value = stats.applicationsSent.toString(),
            icon = Icons.Default.Send,
            color = colors.accentAmber
        )
        StatCard(
            title = "Referrals",
            value = stats.referralsSent.toString(),
            icon = Icons.Default.Mail,
            color = colors.tertiary
        )
        StatCard(
            title = "Response Rate",
            value = "${String.format("%.1f", stats.responseRate)}%",
            icon = Icons.Default.TrendingUp,
            color = colors.primary
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: androidx.compose.material.icons.filled.ImageVector,
    color: Color,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(80.dp)
            .background(
                color = colors.surfaceContainerLowest,
                shape = JobPilotShapes.medium
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(4.dp))
            Text(
                text = value,
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                color = colors.textSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun AppearanceSelector(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    val modes = listOf(
        AppearanceMode.LIGHT to "Light" to Icons.Default.WbSunny,
        AppearanceMode.DARK to "Dark" to Icons.Default.Nightlight,
        AppearanceMode.SYSTEM to "System" to Icons.Default.SettingsSystemDaydream
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        modes.forEach { (mode, label, icon) ->
            val isSelected = mode == currentMode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(
                        color = if (isSelected) color.copy(alpha = 0.1f) else colors.surfaceContainerLowest,
                        shape = JobPilotShapes.medium
                    )
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) color else colors.borderHairline,
                        shape = JobPilotShapes.medium
                    )
                    .onClick { onModeSelected(mode) },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) color else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        color = if (isSelected) color else colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = colors.textSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                thumbColor = colors.inkCta,
                trackColor = colors.accentEmerald
            )
        )
    }
}

@Composable
fun SliderRow(
    title: String,
    subtitle: String,
    value: Float,
    min: Float,
    max: Float,
    onValueChange: (Float) -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(text = subtitle, color = colors.textSecondary, fontSize = 12.sp)
            }
            Text(text = value.toInt().toString(), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = min..max,
            steps = ((max - min) / 5).toInt(),
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = colors.inkCta,
                activeTrackColor = colors.accentEmerald,
                inactiveTrackColor = colors.borderStrong
            )
        )
    }
}

@Composable
fun ApiKeyRow(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    var text by remember { mutableStateOf(value) }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(text = subtitle, color = colors.textSecondary, fontSize = 12.sp)
            }
            androidx.compose.material3.FilledButton(
                onClick = onSaveClick,
                shape = RoundedCornerShape(999.dp),
                colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                    containerColor = colors.inkCta,
                    contentColor = colors.inkCtaText
                )
            ) {
                Text("Save", fontWeight = FontWeight.Medium, fontSize = 12.sp)
            }
        }
        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.height(8.dp))
        TextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Enter API key", color = colors.textMuted) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions.Default,
            colors = TextFieldDefaults.textFieldColors(
                containerColor = colors.surfaceContainerLowest,
                focusedIndicatorColor = colors.accentEmerald,
                unfocusedIndicatorColor = colors.borderHairline,
                textColor = colors.textPrimary,
                placeholderColor = colors.textMuted
            )
        )
    }
}

@Composable
fun ResumeCard(
    resume: ResumeProfileEntity?,
    onUploadClick: () -> Unit,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        if (resume != null && resume.fullName.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = resume.fullName, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(text = "${resume.email} • ${resume.phone}", color = colors.textSecondary, fontSize = 12.sp)
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = onUploadClick,
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.accentEmerald,
                        borderColor = colors.accentEmerald
                    )
                ) {
                    Text("Update", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }
            }
        } else {
            androidx.compose.material3.FilledButton(
                onClick = onUploadClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
                colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                    containerColor = colors.inkCta,
                    contentColor = colors.inkCtaText
                )
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.width(8.dp))
                    Text("Upload Resume", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun GmailCard(
    connected: Boolean,
    account: String,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    remainingSends: Int,
    colors: JobPilotColors = LocalJobPilotColors.current
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        if (connected) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colors.accentEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(text = "Connected", color = colors.accentEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(text = account, color = colors.textSecondary, fontSize = 12.sp)
                    Text(text = "$remainingSends sends remaining today", color = colors.textMuted, fontSize = 11.sp)
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = onDisconnectClick,
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.error,
                        borderColor = colors.error
                    )
                ) {
                    Text("Disconnect", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }
            }
        } else {
            androidx.compose.material3.FilledButton(
                onClick = onConnectClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
                colors = androidx.compose.material3.ButtonDefaults.filledButtonColors(
                    containerColor = colors.inkCta,
                    contentColor = colors.inkCtaText
                )
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.width(8.dp))
                    Text("Connect Gmail", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Text(
                text = "Required for sending applications and referrals",
                color = colors.textMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}