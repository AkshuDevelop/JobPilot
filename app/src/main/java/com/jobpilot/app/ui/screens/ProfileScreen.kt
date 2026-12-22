package com.jobpilot.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonSearch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.AiProviderType
import com.jobpilot.app.data.model.AppearanceMode
import com.jobpilot.app.data.model.DashboardStats
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SectionHeaderLabel
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    resumeProfile: ResumeProfileEntity?,
    stats: DashboardStats,
    settings: UserSettings,
    keyVaultStatus: KeyVaultStatus,
    appSigningSha1: String,
    isUploadingResume: Boolean,
    onAppearanceChange: (AppearanceMode) -> Unit,
    onPreferredLocationsChange: (String) -> Unit,
    onIncludeRemoteChange: (Boolean) -> Unit,
    onExpandNearbyChange: (Boolean) -> Unit,
    onAutoScanChange: (Boolean) -> Unit,
    onDailyCapChange: (Int) -> Unit,
    onTargetRolesChange: (String) -> Unit,
    onOpenApiKeys: () -> Unit,
    onEditAutofillProfile: () -> Unit,
    onOpenPortalLogins: () -> Unit,
    onOpenPortalLogin: (PortalType) -> Unit,
    onUploadResume: () -> Unit,
    onConnectOrDisconnectGmail: () -> Unit,
    onCopySha1Feedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    val clipboard = LocalClipboardManager.current

    var rolesDraft by remember { mutableStateOf(settings.targetRoles) }
    LaunchedEffect(settings.targetRoles) {
        if (settings.targetRoles != rolesDraft) rolesDraft = settings.targetRoles
    }

    var locationsDraft by remember { mutableStateOf(settings.preferredLocations) }
    LaunchedEffect(settings.preferredLocations) {
        if (settings.preferredLocations != locationsDraft) locationsDraft = settings.preferredLocations
    }

    val quickCities = listOf("Bangalore", "Delhi", "Hyderabad", "Mumbai", "Pune", "Chennai")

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
                Spacer(Modifier.height(10.dp))
                val ap = settings.applicantProfile
                val apSummary = listOf(
                    ap.college,
                    ap.cgpa.takeIf { it.isNotBlank() }?.let { "CGPA $it" }.orEmpty(),
                    ap.twelfthPercentage.takeIf { it.isNotBlank() }?.let { "12th $it%" }.orEmpty(),
                    ap.tenthPercentage.takeIf { it.isNotBlank() }?.let { "10th $it%" }.orEmpty()
                ).filter { it.isNotBlank() }.joinToString(" · ")
                    .ifBlank { "Add college, CGPA, 12th/10th marks & links for Smart Apply" }
                ArchitecturalCard(contentPadding = 0.dp) {
                    EngineRow(
                        icon = Icons.Outlined.Description,
                        title = "Personal & Autofill Profile",
                        subtitle = apSummary,
                        badge = "Edit",
                        badgeActive = ap.fullName.isNotBlank(),
                        onClick = onEditAutofillProfile
                    )
                }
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
                val signedInTotal = PortalType.entries.count { it.name in settings.connectedPortals }
                ArchitecturalCard(contentPadding = 0.dp) {
                    EngineRow(
                        icon = Icons.Outlined.PersonSearch,
                        title = "Connected Portals & Logins",
                        subtitle = "$signedInTotal / ${PortalType.entries.size} signed in · LinkedIn, Naukri, Internshala, Indeed…",
                        badge = "$signedInTotal/${PortalType.entries.size}",
                        badgeActive = signedInTotal > 0,
                        onClick = onOpenPortalLogins
                    )
                }
            }
        }

        item(key = "byo_engine") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeaderLabel("BYO Engine")
                val activeAiLabel = when (settings.primaryAiProvider) {
                    AiProviderType.NVIDIA_NIM -> "NVIDIA NIM · ${settings.nvidiaModel.substringAfterLast('/')}"
                    AiProviderType.GEMINI -> "Gemini · ${settings.geminiModel}"
                }
                val hasAnyAiKey = keyVaultStatus.hasNvidiaKey || keyVaultStatus.hasGeminiKey
                ArchitecturalCard(contentPadding = 0.dp) {
                    EngineRow(
                        icon = Icons.Outlined.Key,
                        title = "AI Providers & Models",
                        subtitle = if (hasAnyAiKey) activeAiLabel else "Add NVIDIA NIM or Gemini key",
                        badge = if (hasAnyAiKey) "Active" else "Add",
                        badgeActive = hasAnyAiKey,
                        onClick = onOpenApiKeys
                    )
                    HorizontalDivider(color = colors.borderHairline, thickness = 0.75.dp)
                    EngineRow(
                        icon = Icons.Outlined.Search,
                        title = "Serper API Key",
                        subtitle = if (keyVaultStatus.hasSerperKey) "Google dorks & LinkedIn finder on" else "Optional — enables hidden-job dorks",
                        badge = if (keyVaultStatus.hasSerperKey) "Active" else "Add",
                        badgeActive = keyVaultStatus.hasSerperKey,
                        onClick = onOpenApiKeys
                    )
                    HorizontalDivider(color = colors.borderHairline, thickness = 0.75.dp)
                    EngineRow(
                        icon = Icons.Outlined.PersonSearch,
                        title = "Apollo.io API Key",
                        subtitle = if (keyVaultStatus.hasApolloKey) "Referral contact lookup enabled" else "Optional — finds referrer emails",
                        badge = if (keyVaultStatus.hasApolloKey) "Active" else "Add",
                        badgeActive = keyVaultStatus.hasApolloKey,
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
                            "Send-only permission — or use Gmail App fallback"
                        },
                        badge = if (keyVaultStatus.gmailConnected) "Disconnect" else "Connect",
                        badgeActive = keyVaultStatus.gmailConnected,
                        onClick = onConnectOrDisconnectGmail
                    )
                }

                // Live Gmail OAuth status & SHA-1 fingerprint card
                ArchitecturalCard(
                    containerColor = if (keyVaultStatus.gmailConnected) colors.emeraldTint else colors.amberTint,
                    borderColor = if (keyVaultStatus.gmailConnected) {
                        colors.emerald.copy(alpha = 0.25f)
                    } else {
                        colors.amber.copy(alpha = 0.25f)
                    },
                    contentPadding = 14.dp
                ) {
                    if (keyVaultStatus.gmailConnected) {
                        Text(
                            text = "GMAIL CONNECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.emerald
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = keyVaultStatus.gmailEmail.ifBlank { "Connected" },
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.emerald
                        )
                        Spacer(Modifier.height(8.dp))
                        SecondaryPillButton(
                            text = "Disconnect Gmail",
                            onClick = onConnectOrDisconnectGmail,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        var showOAuthGuide by remember { mutableStateOf(false) }
                        Text(
                            text = "GMAIL NOT CONNECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.amber
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Package: com.jobpilot.app",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.amber
                        )
                        Text(
                            text = "SHA-1: ${appSigningSha1.ifBlank { "Unavailable on this build" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.amber
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (showOAuthGuide) "Hide 3-step setup guide" else "Show 3-step setup guide",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.amber,
                            modifier = Modifier.clickable { showOAuthGuide = !showOAuthGuide }
                        )
                        if (showOAuthGuide) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "1. Copy package com.jobpilot.app and SHA-1 below.\n2. Google Cloud Console → APIs & Services → enable Gmail API → Credentials → Create OAuth client ID (Android) with package + SHA-1.\n3. Wait 2–5 min and tap Connect Gmail — or use Open in Gmail App immediately (attaches tailored PDF with zero setup).",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.amber.copy(alpha = 0.92f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SecondaryPillButton(
                                text = "Copy Pkg",
                                leadingIcon = Icons.Outlined.ContentCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString("com.jobpilot.app"))
                                    onCopySha1Feedback()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (appSigningSha1.isNotBlank()) {
                                SecondaryPillButton(
                                    text = "Copy SHA-1",
                                    leadingIcon = Icons.Outlined.ContentCopy,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(appSigningSha1))
                                        onCopySha1Feedback()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryPillButton(
                            text = "Connect Gmail",
                            onClick = onConnectOrDisconnectGmail,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item(key = "connected_portals") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeaderLabel("Connected Portals")
                ArchitecturalCard(contentPadding = 0.dp) {
                    PortalType.entries.forEachIndexed { idx, portal ->
                        val connected = portal.name in settings.connectedPortals
                        if (idx > 0) {
                            HorizontalDivider(color = colors.borderHairline, thickness = 0.75.dp)
                        }
                        EngineRow(
                            icon = Icons.Outlined.PersonSearch,
                            title = portal.label,
                            subtitle = if (connected) "Session cookies active" else "Sign in for full JD & referral access",
                            badge = if (connected) "Connected" else "Sign in",
                            badgeActive = connected,
                            onClick = { onOpenPortalLogin(portal) }
                        )
                    }
                }
            }
        }

        item(key = "job_preferences") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeaderLabel("Job Preferences")
                ArchitecturalCard(contentPadding = 16.dp) {
                    Text(
                        text = "Preferred locations",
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
                        if (locationsDraft.isEmpty()) {
                            Text(
                                text = "Bangalore, Delhi, Hyderabad, Mumbai, Pune",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                        BasicTextField(
                            value = locationsDraft,
                            onValueChange = {
                                locationsDraft = it
                                onPreferredLocationsChange(it)
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.textPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCities.forEach { city ->
                            val active = locationsDraft.contains(city, ignoreCase = true)
                            StatusPill(
                                text = if (active) city else "+ $city",
                                containerColor = if (active) colors.cta else colors.tile,
                                contentColor = if (active) colors.ctaText else colors.textPrimary,
                                modifier = Modifier.clickable {
                                    val list = LocationClusterHelper.parseLocationList(locationsDraft).toMutableList()
                                    val idx = list.indexOfFirst { it.equals(city, ignoreCase = true) }
                                    if (idx >= 0) list.removeAt(idx) else list.add(city)
                                    val updated = list.joinToString(", ")
                                    locationsDraft = updated
                                    onPreferredLocationsChange(updated)
                                }
                            )
                        }
                    }

                    HorizontalDivider(
                        color = colors.borderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    ToggleRow(
                        title = "Include Remote roles",
                        checked = settings.includeRemote,
                        onCheckedChange = onIncludeRemoteChange
                    )
                    HorizontalDivider(
                        color = colors.borderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Expand nearby cities",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            val hint = remember(locationsDraft) { LocationClusterHelper.formatExpandedHint(locationsDraft) }
                            if (hint.isNotBlank()) {
                                Text(
                                    text = hint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Switch(
                            checked = settings.expandNearbyCities,
                            onCheckedChange = onExpandNearbyChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.ctaText,
                                checkedTrackColor = colors.cta,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = colors.tile
                            )
                        )
                    }
                    HorizontalDivider(
                        color = colors.borderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    ToggleRow(
                        title = "Every 5 hours with job alerts",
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
                                text = "AI ML Intern, GenAI LLM Intern, Android Developer, SDE Intern, Backend, Full-Stack",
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
