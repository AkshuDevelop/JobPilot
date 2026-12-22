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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.ui.components.ActionTile
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.CompanyMonogram
import com.jobpilot.app.ui.components.EmptyStateAction
import com.jobpilot.app.ui.components.EmptyStateCard
import com.jobpilot.app.ui.components.MatchScorePill
import com.jobpilot.app.ui.components.RedFlagPill
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun HomeScreen(
    jobs: List<JobWithApplication>,
    settings: UserSettings,
    keyVaultStatus: KeyVaultStatus,
    chatCount: Int,
    isScanning: Boolean,
    isSendingChat: Boolean,
    tailoringJobId: Long?,
    onScanSources: () -> Unit,
    onOpenPastePost: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenSetupKeys: () -> Unit,
    onOpenChatHistory: () -> Unit,
    onSendChat: (String) -> Unit,
    onTailorJob: (JobWithApplication) -> Unit,
    onSmartApplyJob: (JobWithApplication) -> Unit,
    onToggleSaveJob: (JobWithApplication) -> Unit,
    onPreviewTailored: (JobWithApplication) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var chatDraft by remember { mutableStateOf("") }

    val filteredJobs = remember(jobs, searchQuery, settings.remoteOnly, settings.ncrOnly, settings.minMatchScore) {
        jobs.filter { item ->
            val job = item.job
            val matchesQuery = searchQuery.isBlank() ||
                job.title.contains(searchQuery, ignoreCase = true) ||
                job.company.contains(searchQuery, ignoreCase = true) ||
                job.location.contains(searchQuery, ignoreCase = true) ||
                job.source.contains(searchQuery, ignoreCase = true)
            val matchesRemote = !settings.remoteOnly || job.isRemote
            val matchesNcr = !settings.ncrOnly || job.isNcr
            val matchesScore = job.matchScore < 0 || job.matchScore >= settings.minMatchScore
            matchesQuery && matchesRemote && matchesNcr && matchesScore
        }
    }

    val activeFilterCount = listOf(
        settings.remoteOnly,
        settings.ncrOnly,
        settings.minMatchScore > 0
    ).count { it }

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
                    Spacer(Modifier.height(12.dp))
                    QuickSearchAndPasteBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onPasteClick = onOpenPastePost
                    )
                }
            }

            if (settings.remoteOnly || settings.ncrOnly) {
                item(key = "active_filters") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        if (settings.remoteOnly) {
                            StatusPill(
                                text = "Remote only",
                                containerColor = colors.emeraldTint,
                                contentColor = colors.emerald,
                                dotColor = colors.emerald
                            )
                        }
                        if (settings.ncrOnly) {
                            StatusPill(
                                text = "NCR only",
                                containerColor = colors.tile,
                                contentColor = colors.textPrimary
                            )
                        }
                        if (settings.minMatchScore > 0) {
                            StatusPill(
                                text = "Min ${settings.minMatchScore}%",
                                containerColor = colors.tile,
                                contentColor = colors.textSecondary
                            )
                        }
                    }
                }
            }

            if (filteredJobs.isEmpty()) {
                item(key = "empty_home") {
                    val hasAnyJobs = jobs.isNotEmpty()
                    EmptyStateCard(
                        icon = if (hasAnyJobs) Icons.Outlined.Search else Icons.Outlined.Radar,
                        title = if (hasAnyJobs) "No roles match your filters" else "No roles discovered yet",
                        message = if (hasAnyJobs) {
                            "Loosen your search or filter settings to see all ${jobs.size} discovered roles."
                        } else if (!keyVaultStatus.hasGeminiKey && !keyVaultStatus.hasSerperKey) {
                            "Add your BYO Gemini & Serper keys, scan free public feeds, or paste a LinkedIn / X hiring post to get started."
                        } else {
                            "Run a source scan or paste a hiring post directly to score fit and generate a 1-page ATS resume."
                        },
                        actions = if (hasAnyJobs) {
                            listOf(
                                EmptyStateAction(
                                    label = "Adjust Filters",
                                    icon = Icons.Outlined.Tune,
                                    primary = true,
                                    onClick = onOpenFilters
                                ),
                                EmptyStateAction(
                                    label = "Clear Search",
                                    onClick = { searchQuery = "" }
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
                    JobDiscoveryCard(
                        item = item,
                        isTailoring = tailoringJobId == item.job.id,
                        onTailor = {
                            if (item.application?.tailoredPdfPath?.isNotBlank() == true) {
                                onPreviewTailored(item)
                            } else {
                                onTailorJob(item)
                            }
                        },
                        onSmartApply = { onSmartApplyJob(item) },
                        onToggleSave = { onToggleSaveJob(item) }
                    )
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
                    .clip(CircleShape)
                    .background(if (activeFilterCount > 0) colors.cta else colors.glassPill)
                    .border(0.75.dp, colors.borderHairline, CircleShape)
                    .clickable(onClick = onOpenFilters),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Filters",
                    tint = if (activeFilterCount > 0) colors.ctaText else colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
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
    onTailor: () -> Unit,
    onSmartApply: () -> Unit,
    onToggleSave: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val job = item.job
    val hasPdf = !item.application?.tailoredPdfPath.isNullOrBlank()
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
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MatchScorePill(score = job.matchScore)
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
            if (job.isNcr) {
                StatusPill(
                    text = "NCR",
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
                icon = if (hasPdf) Icons.Rounded.Description else Icons.Outlined.Description,
                label = if (hasPdf) "View PDF" else "Tailor PDF",
                emphasized = !hasPdf,
                isLoading = isTailoring,
                onClick = onTailor,
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.Outlined.OpenInBrowser,
                label = "Smart Apply",
                onClick = onSmartApply,
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = if (job.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                label = if (job.isSaved) "Saved" else "Save",
                onClick = onToggleSave,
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
