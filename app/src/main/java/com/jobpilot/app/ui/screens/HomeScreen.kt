package com.jobpilot.app.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.data.model.JobValidityChecker
import com.jobpilot.app.data.model.JobValidityStatus
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.ui.components.ActionTile
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.CompanyMonogram
import com.jobpilot.app.ui.components.EmptyStateAction
import com.jobpilot.app.ui.components.EmptyStateCard
import com.jobpilot.app.ui.components.MatchScorePill
import com.jobpilot.app.ui.components.RedFlagPill
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.components.SwipeToDeleteContainer
import com.jobpilot.app.ui.components.ValidityPill
import com.jobpilot.app.ui.sheets.JobFilterState
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun HomeScreen(
    jobs: List<JobWithApplication>,
    settings: UserSettings,
    filterState: JobFilterState,
    keyVaultStatus: KeyVaultStatus,
    chatCount: Int,
    canRestoreDeleted: Boolean,
    portalsNeedingLogin: List<String> = emptyList(),
    isScanning: Boolean,
    isRescoring: Boolean,
    isSendingChat: Boolean,
    tailoringJobId: Long?,
    onScanSources: () -> Unit,
    onScoreAllJobs: () -> Unit,
    onRestoreLastDeleted: () -> Unit,
    onOpenPortalLogins: () -> Unit = {},
    onOpenPastePost: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenSetupKeys: () -> Unit,
    onOpenChatHistory: () -> Unit,
    onSendChat: (String) -> Unit,
    onSmartApplyJob: (JobWithApplication) -> Unit,
    onFindReferral: (JobWithApplication) -> Unit,
    onOpenLink: (JobWithApplication) -> Unit,
    onToggleSaveJob: (JobWithApplication) -> Unit,
    onDeleteJob: (JobWithApplication) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var chatDraft by remember { mutableStateOf("") }
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = All, 1 = Saved, 2 = Verified

    val expandedLocations = remember(settings.preferredLocations, settings.expandNearbyCities) {
        LocationClusterHelper.expandLocations(settings.preferredLocations, settings.expandNearbyCities)
    }

    val savedCount = remember(jobs) { jobs.count { it.job.isSaved } }
    val verifiedCount = remember(jobs) {
        jobs.count { it.job.validityStatus.equals(JobValidityStatus.VERIFIED.name, ignoreCase = true) }
    }

    var debouncedSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            delay(120L)
            debouncedSearchQuery = searchQuery
        }
    }

    val gateFilteredJobs = remember(
        jobs,
        selectedSegment,
        settings.country,
        settings.preferredLocations,
        settings.expandNearbyCities,
        settings.includeRemote,
        settings.enabledSources,
        filterState
    ) {
        val preferredList = LocationClusterHelper.parseLocationList(settings.preferredLocations)
        val lowerEnabled = settings.enabledSources.map { it.lowercase() }
        val base = jobs.filter { item ->
            val job = item.job
            val text = "${job.title} ${job.description}".lowercase()
            val src = "${job.source} ${job.url}".lowercase()

            val matchesSegment = when (selectedSegment) {
                1 -> job.isSaved
                2 -> job.validityStatus.equals(JobValidityStatus.VERIFIED.name, ignoreCase = true)
                else -> true
            }
            if (!matchesSegment) return@filter false

            val matchesLocation = if (selectedSegment == 1) {
                true
            } else {
                JobValidityChecker.passesDeterministicGate(
                    title = job.title,
                    location = job.location,
                    description = job.description,
                    userCountry = settings.country,
                    preferredLocations = preferredList,
                    includeRemote = settings.includeRemote,
                    selectedSeniorities = filterState.selectedSeniorities,
                    selectedJobTypes = filterState.selectedJobTypes,
                    expandNearby = settings.expandNearbyCities
                ).passed
            }
            if (!matchesLocation) return@filter false

            val matchesDomain = if (filterState.selectedDomains.isEmpty()) {
                true
            } else {
                filterState.selectedDomains.any { dom ->
                    when {
                        dom.contains("AI / ML", true) -> listOf("ai", "ml", "machine learning", "llm", "genai", "nlp", "deep learning").any { text.contains(it) }
                        dom.contains("Automation", true) || dom.contains("Agent", true) -> listOf("agent", "automation", "workflow", "langchain", "n8n").any { text.contains(it) }
                        dom.contains("Android", true) || dom.contains("Mobile", true) -> listOf("android", "kotlin", "compose", "mobile", "flutter").any { text.contains(it) }
                        dom.contains("iOS", true) -> listOf("ios", "swift", "swiftui").any { text.contains(it) }
                        dom.contains("Frontend", true) -> listOf("frontend", "front-end", "react", "vue", "angular", "next.js", "ui").any { text.contains(it) }
                        dom.contains("Backend", true) -> listOf("backend", "back-end", "api", "spring", "node", "golang", "django", "fastapi").any { text.contains(it) }
                        dom.contains("Full Stack", true) -> listOf("full-stack", "fullstack", "full stack", "react", "next.js", "typescript").any { text.contains(it) }
                        dom.contains("Data", true) -> listOf("data scientist", "data science", "data engineer", "analytics", "sql").any { text.contains(it) }
                        dom.contains("DevOps", true) || dom.contains("Cloud", true) -> listOf("devops", "sre", "kubernetes", "docker", "cloud", "terraform").any { text.contains(it) }
                        dom.contains("Security", true) -> listOf("security", "cyber", "infosec", "pentest", "appsec").any { text.contains(it) }
                        dom.contains("QA", true) || dom.contains("Test", true) -> listOf("qa", "testing", "sdet", "automation test", "selenium", "cypress").any { text.contains(it) }
                        dom.contains("Design", true) || dom.contains("UI/UX", true) -> listOf("ui/ux", "ux", "product design", "figma").any { text.contains(it) }
                        dom.contains("Product", true) -> listOf("product manager", "product management", "apm").any { text.contains(it) }
                        else -> text.contains(dom.lowercase())
                    }
                }
            }
            if (!matchesDomain) return@filter false

            val matchesJobType = if (filterState.selectedJobTypes.isEmpty()) {
                true
            } else {
                filterState.selectedJobTypes.any { jt ->
                    when {
                        jt.contains("Intern", true) -> text.contains("intern") || text.contains("trainee")
                        jt.contains("Full-Time", true) -> !job.title.contains("intern", ignoreCase = true)
                        jt.contains("Part-Time", true) -> text.contains("part-time") || text.contains("part time")
                        jt.contains("Contract", true) || jt.contains("Freelance", true) -> text.contains("contract") || text.contains("freelance")
                        else -> true
                    }
                }
            }
            if (!matchesJobType) return@filter false

            val matchesSeniority = if (filterState.selectedSeniorities.isEmpty()) {
                true
            } else {
                val wantsExperienced = filterState.selectedSeniorities.any { it.contains("Mid", true) || it.contains("Senior", true) }
                val isSeniorTitle = Regex("\\b(senior|sr\\.?|lead|staff|principal|architect|manager|director|vp|head)\\b", RegexOption.IGNORE_CASE)
                    .containsMatchIn(job.title)
                if (!wantsExperienced && isSeniorTitle) {
                    false
                } else {
                    filterState.selectedSeniorities.any { sen ->
                        when {
                            sen.contains("Intern", true) -> listOf("intern", "internship", "trainee").any { text.contains(it) }
                            sen.contains("Fresher", true) -> listOf("fresher", "new grad", "graduate", "junior", "entry level", "0-1").any { text.contains(it) }
                            sen.contains("Junior", true) -> listOf("junior", "associate", "sde-1", "sde 1", "1-3").any { text.contains(it) }
                            sen.contains("Mid", true) -> listOf("mid", "sde-2", "sde 2", "software engineer ii", "3-5").any { text.contains(it) }
                            sen.contains("Senior", true) -> isSeniorTitle || text.contains("5+ years")
                            else -> true
                        }
                    }
                }
            }
            if (!matchesSeniority) return@filter false

            if (lowerEnabled.isEmpty()) {
                true
            } else {
                lowerEnabled.any { enabled -> src.contains(enabled) } ||
                    src.contains("manual") || src.contains("paste") || src.contains("web")
            }
        }

        when (filterState.sortBy) {
            "Newest" -> base.sortedByDescending { it.job.createdAt }
            "Verified First" -> base.sortedWith(
                compareByDescending<JobWithApplication> {
                    when (it.job.validityStatus.uppercase()) {
                        "VERIFIED" -> 2
                        "CAUTION" -> 1
                        else -> 0
                    }
                }.thenByDescending { it.job.matchScore }
            )
            else -> base.sortedByDescending { it.job.matchScore }
        }
    }

    val filteredJobs = remember(gateFilteredJobs, debouncedSearchQuery) {
        val query = debouncedSearchQuery.trim()
        if (query.isEmpty()) {
            gateFilteredJobs
        } else {
            gateFilteredJobs.filter { item ->
                val job = item.job
                job.title.contains(query, ignoreCase = true) ||
                    job.company.contains(query, ignoreCase = true) ||
                    job.location.contains(query, ignoreCase = true) ||
                    job.source.contains(query, ignoreCase = true)
            }
        }
    }

    val activeFilterCount = filterState.activeCount()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 178.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column(modifier = Modifier.statusBarsPadding()) {
                    HomeTopBar(
                        isScanning = isScanning,
                        jobCount = filteredJobs.size,
                        activeFilterCount = activeFilterCount,
                        onScan = onScanSources,
                        onOpenFilters = onOpenFilters
                    )
                    Spacer(Modifier.height(10.dp))
                    QuickSearchAndPasteBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onPasteClick = onOpenPastePost
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedPillControl(
                        options = listOf("All", "Saved ($savedCount)", "Verified ($verifiedCount)"),
                        selectedIndex = selectedSegment,
                        onSelect = { selectedSegment = it }
                    )
                    if (portalsNeedingLogin.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        val label = if (portalsNeedingLogin.size == 1) {
                            "${portalsNeedingLogin.first().lowercase().replaceFirstChar { it.uppercase() }} session needed — Sign in"
                        } else {
                            "${portalsNeedingLogin.size} portals need login — Sign in"
                        }
                        ArchitecturalCard(
                            containerColor = colors.amberTint,
                            borderColor = colors.amber.copy(alpha = 0.25f),
                            cornerRadius = 16.dp,
                            contentPadding = 12.dp,
                            onClick = onOpenPortalLogins,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.amber
                            )
                        }
                    }
                    if (jobs.isNotEmpty() || canRestoreDeleted) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = buildString {
                                    if (settings.includeRemote) append("Remote")
                                    if (settings.preferredLocations.isNotBlank()) {
                                        if (isNotEmpty()) append(" + ")
                                        append(settings.preferredLocations)
                                    }
                                    if (isEmpty()) append("All locations")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (canRestoreDeleted) {
                                StatusPill(
                                    text = "Restore Last",
                                    containerColor = colors.emeraldTint,
                                    contentColor = colors.emerald,
                                    modifier = Modifier.clickable(onClick = onRestoreLastDeleted)
                                )
                            }
                            if (jobs.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.tile)
                                        .border(0.75.dp, colors.borderHairline, CircleShape)
                                        .clickable(enabled = !isRescoring, onClick = onScoreAllJobs)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isRescoring) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(11.dp),
                                            strokeWidth = 1.6.dp,
                                            color = colors.textPrimary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isRescoring) "Scoring..." else "Score All",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredJobs.isEmpty()) {
                item(key = "empty_home") {
                    val hasAnyJobs = jobs.isNotEmpty()
                    EmptyStateCard(
                        icon = when {
                            selectedSegment == 1 -> Icons.Outlined.BookmarkBorder
                            hasAnyJobs -> Icons.Outlined.Search
                            else -> Icons.Outlined.Radar
                        },
                        title = when {
                            selectedSegment == 1 -> "No saved roles yet"
                            selectedSegment == 2 && hasAnyJobs -> "No verified roles match"
                            hasAnyJobs -> "No roles match your filters"
                            else -> "No roles discovered yet"
                        },
                        message = when {
                            selectedSegment == 1 -> "Tap Save on any job card to bookmark it here for quick access."
                            hasAnyJobs -> "Adjust your preferred cities, include Remote, or lower the minimum match score to see all ${jobs.size} roles."
                            !keyVaultStatus.hasGeminiKey && !keyVaultStatus.hasSerperKey -> "Add your BYO Gemini & Serper keys, scan free public feeds, or paste a LinkedIn / X hiring post to get started."
                            else -> "Run a source scan or paste a hiring post directly to auto-score fit and verify legitimacy."
                        },
                        actions = if (selectedSegment == 1) {
                            listOf(
                                EmptyStateAction(
                                    label = "Show All Roles",
                                    primary = true,
                                    onClick = { selectedSegment = 0 }
                                )
                            )
                        } else if (hasAnyJobs) {
                            listOf(
                                EmptyStateAction(
                                    label = "Adjust Filters",
                                    icon = Icons.Outlined.Tune,
                                    primary = true,
                                    onClick = onOpenFilters
                                ),
                                EmptyStateAction(
                                    label = "Clear Search",
                                    onClick = {
                                        searchQuery = ""
                                        selectedSegment = 0
                                    }
                                )
                            )
                        } else {
                            listOf(
                                EmptyStateAction(
                                    label = if (isScanning) "Scanning..." else "Scan Sources",
                                    icon = Icons.Rounded.Refresh,
                                    primary = true,
                                    onClick = onScanSources
                                ),
                                EmptyStateAction(
                                    label = "Paste Post",
                                    icon = Icons.Outlined.ContentPaste,
                                    onClick = onOpenPastePost
                                ),
                                EmptyStateAction(
                                    label = "Keys",
                                    icon = Icons.Outlined.Key,
                                    onClick = onOpenSetupKeys
                                )
                            )
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else {
                items(
                    items = filteredJobs,
                    key = { it.job.id }
                ) { item ->
                    SwipeToDeleteContainer(
                        onDelete = { onDeleteJob(item) }
                    ) {
                        JobDiscoveryCard(
                            item = item,
                            isTailoring = tailoringJobId == item.job.id,
                            onSmartApply = { onSmartApplyJob(item) },
                            onFindReferral = { onFindReferral(item) },
                            onOpenLink = { onOpenLink(item) },
                            onToggleSave = { onToggleSaveJob(item) }
                        )
                    }
                }
            }
        }

        // Floating Home Chat Composer pinned cleanly above the FloatingBottomBar
        HomeChatComposer(
            draft = chatDraft,
            chatCount = chatCount,
            isSending = isSendingChat,
            onDraftChange = { chatDraft = it },
            onPlusClick = onOpenPastePost,
            onHistoryClick = onOpenChatHistory,
            onSend = {
                val trimmed = chatDraft.trim()
                if (trimmed.isNotEmpty()) {
                    onSendChat(trimmed)
                    chatDraft = ""
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
        )
    }
}

@Composable
private fun HomeTopBar(
    isScanning: Boolean,
    jobCount: Int,
    activeFilterCount: Int,
    onScan: () -> Unit,
    onOpenFilters: () -> Unit
) {
    val colors = JobPilotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "JobPilot",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.7).sp
                ),
                color = colors.textPrimary
            )
            Text(
                text = if (jobCount == 1) "1 role in radar" else "$jobCount roles in radar",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(colors.glassPill)
                    .border(0.75.dp, colors.borderHairline, CircleShape)
                    .clickable(enabled = !isScanning, onClick = onScan)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 1.8.dp,
                        color = colors.emerald
                    )
                    Text(
                        text = "Scanning",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.emerald)
                    )
                    Text(
                        text = "Scan",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clickable(onClick = onOpenFilters),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (activeFilterCount > 0) colors.cta else colors.glassPill)
                        .border(0.75.dp, colors.borderHairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Filters",
                        tint = if (activeFilterCount > 0) colors.ctaText else colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (activeFilterCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-3).dp)
                            .clip(CircleShape)
                            .background(colors.emerald)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeFilterCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSearchAndPasteBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPasteClick: () -> Unit
) {
    val colors = JobPilotTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(CircleShape)
                .background(colors.card)
                .border(0.75.dp, colors.borderHairline, CircleShape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search roles, companies...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = colors.textMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onQueryChange("") }
                )
            }
        }

        Row(
            modifier = Modifier
                .height(44.dp)
                .clip(CircleShape)
                .background(colors.card)
                .border(0.75.dp, colors.borderHairline, CircleShape)
                .clickable(onClick = onPasteClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentPaste,
                contentDescription = "Paste post",
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Paste",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JobDiscoveryCard(
    item: JobWithApplication,
    isTailoring: Boolean,
    onSmartApply: () -> Unit,
    onFindReferral: () -> Unit,
    onOpenLink: () -> Unit,
    onToggleSave: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val job = item.job
    val redFlagCount = remember(job.redFlagsJson, job.hasRedFlags) {
        if (!job.hasRedFlags) 0 else countJsonArray(job.redFlagsJson).coerceAtLeast(1)
    }

    ArchitecturalCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompanyMonogram(company = job.company)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(job.company.ifBlank { "Company" })
                        if (job.location.isNotBlank()) {
                            append(" · ")
                            append(job.location)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Crisp bookmark save button in top-right header
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (job.isSaved) colors.cta else colors.tile)
                    .border(0.75.dp, colors.borderHairline, CircleShape)
                    .clickable(onClick = onToggleSave),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (job.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (job.isSaved) "Saved" else "Save job",
                    tint = if (job.isSaved) colors.ctaText else colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ValidityPill(validityStatus = job.validityStatus)
            MatchScorePill(score = job.matchScore)
            if (JobValidityChecker.isFreshPosted(job.createdAt)) {
                StatusPill(
                    text = "Fresh <24h",
                    containerColor = colors.emeraldTint,
                    contentColor = colors.emerald
                )
            }
            if (JobValidityChecker.isGhostJob(job.createdAt)) {
                StatusPill(
                    text = "Ghost job (>21d)",
                    containerColor = colors.tile,
                    contentColor = colors.textSecondary
                )
            }
            if (job.source.isNotBlank()) {
                StatusPill(
                    text = job.source,
                    containerColor = colors.tile,
                    contentColor = colors.textSecondary
                )
            }
            if (job.isRemote) {
                StatusPill(
                    text = "Remote",
                    containerColor = colors.tile,
                    contentColor = colors.textSecondary
                )
            }
            if (redFlagCount > 0) {
                RedFlagPill(count = redFlagCount)
            }
        }

        if (job.matchRationale.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = job.matchRationale,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        } else if (job.description.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = job.description.replace(Regex("\\s+"), " ").trim(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionTile(
                icon = Icons.Outlined.OpenInBrowser,
                label = "Smart Apply",
                emphasized = true,
                isLoading = isTailoring,
                onClick = onSmartApply,
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.Outlined.PersonSearch,
                label = "Referral",
                onClick = onFindReferral,
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.Outlined.OpenInNew,
                label = "Open Link",
                enabled = job.url.isNotBlank(),
                onClick = onOpenLink,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HomeChatComposer(
    draft: String,
    chatCount: Int,
    isSending: Boolean,
    onDraftChange: (String) -> Unit,
    onPlusClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    val shape = CircleShape

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 10.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.08f)
            )
            .clip(shape)
            .background(colors.glassPill)
            .border(0.75.dp, colors.borderStrong, shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.tile)
                .clickable(onClick = onPlusClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Paste LinkedIn post or scan",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        ) {
            if (draft.isEmpty()) {
                Text(
                    text = "Ask JobPilot about roles...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.textPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (draft.isBlank()) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.tile)
                    .clickable(onClick = onHistoryClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Chat history",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                if (chatCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.emerald)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.cta)
                    .clickable(enabled = !isSending, onClick = onSend),
                contentAlignment = Alignment.Center
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.ctaText
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Send message",
                        tint = colors.ctaText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun countJsonArray(raw: String): Int {
    if (raw.isBlank()) return 0
    return runCatching {
        Json.parseToJsonElement(raw).jsonArray.count { it.jsonPrimitive.content.isNotBlank() }
    }.getOrDefault(0)
}
