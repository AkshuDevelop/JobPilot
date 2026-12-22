package com.jobpilot.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.AppearanceMode
import com.jobpilot.app.data.model.DashboardStats
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.SectionHeaderLabel
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

@Composable
fun ProfileScreen(
    resumeProfile: ResumeProfileEntity?,
    stats: DashboardStats,
    settings: UserSettings,
    keyVaultStatus: KeyVaultStatus,
    isUploadingResume: Boolean,
    onAppearanceChange: (AppearanceMode) -> Unit,
    onRemoteOnlyChange: (Boolean) -> Unit,
    onNcrOnlyChange: (Boolean) -> Unit,
    onAutoScanChange: (Boolean) -> Unit,
    onDailyCapChange: (Int) -> Unit,
    onTargetRolesChange: (String) -> Unit,
    onOpenApiKeys: () -> Unit,
    onUploadResume: () -> Unit,
    onConnectOrDisconnectGmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    var rolesDraft by remember { mutableStateOf(settings.targetRoles) }
    LaunchedEffect(settings.targetRoles) {
        if (settings.targetRoles != rolesDraft) rolesDraft = settings.targetRoles
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.statusBarsPadding()) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                IdentityGlassCard(
                    resumeProfile = resumeProfile,
                    keyVaultStatus = keyVaultStatus
                )
            }
        }

        item(key = "bento_stats") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBentoCard(
                        value = stats.jobsScanned.toString(),
                        label = "Jobs Scanned",
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        value = stats.readyToSend.toString(),
                        label = "Ready to Send",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBentoCard(
                        value = stats.applicationsSent.toString(),
                        label = "Apps Sent",
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        value = stats.referralsSent.toString(),
                        label = "Referrals Sent",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "look_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeaderLabel("Look")
                ArchitecturalCard(contentPadding = 14.dp) {
                    val modes = listOf(AppearanceMode.SYSTEM, AppearanceMode.LIGHT, AppearanceMode.DARK)
                    SegmentedPillControl(
                        options = listOf("System", "Light", "Dark"),
                        selectedIndex = modes.indexOf(settings.appearanceMode).coerceAtLeast(0),
                        onSelect = { onAppearanceChange(modes[it]) }
                    )
                }
            }
        }

        item(key = "byo_engine") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeaderLabel("BYO Engine")
                ArchitecturalCard(contentPadding = 0.dp) {
                    EngineRow(
                        icon = Icons.Outlined.Key,
                        title = "Gemini API Key",
                        subtitle = if (keyVaultStatus.hasGeminiKey) "Stored in Encrypted Vault" else "Required for scoring & tailoring",
                        badge = if (keyVaultStatus.hasGeminiKey) "Active" else "Add",
                        badgeActive = keyVaultStatus.hasGeminiKey,
                        onClick = onOpenApiKeys
                    )
                    HorizontalDivider(color = colors.borderHairline, thickness = 0.75.dp)
                    EngineRow(
                        icon = Icons.Outlined.Search,
                        title = "Serper API Key",
                        subtitle = if (keyVaultStatus.hasSerperKey) "Google dorks & benchmarks on" else "Optional — enables hidden-job dorks",
                        badge = if (keyVaultStatus.hasSerperKey) "Active" else "Add",
                        badgeActive = keyVaultStatus.hasSerperKey,
                        onClick = onOpenApiKeys
                    )
                    HorizontalDivider(color = colors.borderHairline, thickness = 0.75.dp)
                    EngineRow(
                        icon = Icons.Outlined.Description,
                        title = "Master Resume PDF",
                        subtitle = when {
                            isUploadingResume -> "Extracting & caching profile..."
                            resumeProfile != null -> resumeProfile.sourceFileName.ifBlank { "Cached in local database" }
                            else -> "Upload once — cached locally"
                        },
                        badge = if (resumeProfile != null) "Replace" else "Upload",
                        badgeActive = resumeProfile != null,
                        onClick = onUploadResume
                    )
                    HorizontalDivider(color = colors.borderHairline, thickness = 0.75.dp)
                    EngineRow(
                        icon = Icons.Outlined.MailOutline,
                        title = "Gmail OAuth (gmail.send)",
                        subtitle = if (keyVaultStatus.gmailConnected) {
                            keyVaultStatus.gmailEmail.ifBlank { "Connected" }
                        } else {
                            "Send-only permission — never reads inbox"
                        },
                        badge = if (keyVaultStatus.gmailConnected) "Disconnect" else "Connect",
                        badgeActive = keyVaultStatus.gmailConnected,
                        onClick = onConnectOrDisconnectGmail
                    )
                }
            }
        }

        item(key = "job_preferences") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeaderLabel("Job Preferences")
                ArchitecturalCard(contentPadding = 16.dp) {
                    ToggleRow(
                        title = "Remote roles only",
                        checked = settings.remoteOnly,
                        onCheckedChange = onRemoteOnlyChange
                    )
                    HorizontalDivider(
                        color = colors.borderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    ToggleRow(
                        title = "Delhi NCR only",
                        checked = settings.ncrOnly,
                        onCheckedChange = onNcrOnlyChange
                    )
                    HorizontalDivider(
                        color = colors.borderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    ToggleRow(
                        title = "Auto-scan every 12h",
                        checked = settings.autoScanEnabled,
                        onCheckedChange = onAutoScanChange
                    )
                    HorizontalDivider(
                        color = colors.borderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Daily email cap",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${stats.emailsSentToday} sent today",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StepCircleButton(icon = Icons.Rounded.Remove) {
                                onDailyCapChange((settings.dailyEmailCap - 5).coerceAtLeast(5))
                            }
                            Text(
                                text = settings.dailyEmailCap.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            StepCircleButton(icon = Icons.Rounded.Add) {
                                onDailyCapChange((settings.dailyEmailCap + 5).coerceAtMost(100))
                            }
                        }
                    }
                    HorizontalDivider(
                        color = colors.borderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                    Text(
                        text = "Target roles",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.tile)
                            .border(0.75.dp, colors.borderHairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (rolesDraft.isEmpty()) {
                            Text(
                                text = "Android Developer, Software Engineer Intern...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                        BasicTextField(
                            value = rolesDraft,
                            onValueChange = {
                                rolesDraft = it
                                onTargetRolesChange(it)
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.textPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IdentityGlassCard(
    resumeProfile: ResumeProfileEntity?,
    keyVaultStatus: KeyVaultStatus
) {
    val colors = JobPilotTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (colors.isDark) {
                        listOf(Color(0xFF23221E), Color(0xFF191816))
                    } else {
                        listOf(Color(0xFFFFFFFF), Color(0xFFF1EFE9))
                    }
                )
            )
            .border(0.75.dp, colors.borderStrong, shape)
    ) {
        // Subtle architectural skyline canvas
        val barColor = if (colors.isDark) Color(0x14FAF8F4) else Color(0x0D181817)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val heights = listOf(0.32f, 0.56f, 0.42f, 0.72f, 0.50f, 0.80f, 0.44f, 0.62f, 0.36f)
            val slotW = size.width / (heights.size + 1.5f)
            heights.forEachIndexed { idx, factor ->
                val rectW = slotW * 0.68f
                val rectH = size.height * factor * 0.72f
                val left = size.width - (heights.size - idx) * slotW * 0.88f
                drawRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - rectH),
                    size = Size(rectW, rectH)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (keyVaultStatus.gmailConnected) "Gmail Connected" else "Gmail Disconnected",
                    containerColor = if (keyVaultStatus.gmailConnected) colors.emeraldTint else colors.tile,
                    contentColor = if (keyVaultStatus.gmailConnected) colors.emerald else colors.textMuted,
                    dotColor = if (keyVaultStatus.gmailConnected) colors.emerald else colors.textMuted
                )
            }
            Column {
                Text(
                    text = resumeProfile?.fullName?.ifBlank { "Personal Profile" } ?: "Personal Profile",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        resumeProfile != null -> listOf(resumeProfile.email, resumeProfile.location)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                            .ifBlank { resumeProfile.sourceFileName }
                        else -> "Upload your Master Resume PDF to populate your profile"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatBentoCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    ArchitecturalCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = 16.dp
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
            color = colors.textPrimary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted
        )
    }
}

@Composable
private fun EngineRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    badgeActive: Boolean,
    onClick: () -> Unit
) {
    val colors = JobPilotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.tile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        StatusPill(
            text = badge,
            containerColor = if (badgeActive) colors.emeraldTint else colors.tile,
            contentColor = if (badgeActive) colors.emerald else colors.textPrimary
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = JobPilotTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.ctaText,
                checkedTrackColor = colors.cta,
                uncheckedThumbColor = colors.textMuted,
                uncheckedTrackColor = colors.tile
            )
        )
    }
}

@Composable
private fun StepCircleButton(
    icon: ImageVector,
    onClick: () -> Unit
) {
    val colors = JobPilotTheme.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.tile)
            .border(0.75.dp, colors.borderHairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}
