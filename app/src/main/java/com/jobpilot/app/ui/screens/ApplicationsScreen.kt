package com.jobpilot.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.automation.PdfViewerHelper
import com.jobpilot.app.data.model.DashboardStats
import java.io.File
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.ui.components.ActionTile
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.CompanyMonogram
import com.jobpilot.app.ui.components.EmptyStateAction
import com.jobpilot.app.ui.components.EmptyStateCard
import com.jobpilot.app.ui.components.MatchScorePill
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.components.SwipeToDeleteContainer
import com.jobpilot.app.ui.theme.JobPilotTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ApplicationsScreen(
    allItems: List<JobWithApplication>,
    stats: DashboardStats,
    canRestoreDeleted: Boolean,
    sendingApplicationId: Long?,
    onPreviewPdf: (JobWithApplication) -> Unit,
    onSendEmail: (JobWithApplication) -> Unit,
    onOpenSmartApply: (JobWithApplication) -> Unit,
    onMoveStage: (JobWithApplication, JobStage) -> Unit,
    onDeleteApplication: (JobWithApplication) -> Unit,
    onDeleteSelectedApplications: (List<JobWithApplication>) -> Unit,
    onRestoreLastDeleted: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    var selectedSegment by remember { mutableIntStateOf(0) }
    val stages = listOf(JobStage.READY, JobStage.PROGRESS, JobStage.SENT)
    val labels = listOf("Ready", "In Progress", "Sent")
    val activeStage = stages[selectedSegment]

    val withApplications = remember(allItems) {
        allItems.filter { it.application != null }
    }
    val readyCount = remember(withApplications) {
        withApplications.count { it.application?.stage == JobStage.READY.name }
    }
    val progressCount = remember(withApplications) {
        withApplications.count { it.application?.stage == JobStage.PROGRESS.name }
    }
    val sentCount = remember(withApplications) {
        withApplications.count { it.application?.stage == JobStage.SENT.name }
    }
    val visibleItems = remember(withApplications, activeStage) {
        withApplications.filter { it.application?.stage == activeStage.name }
    }
    val quotaRemaining = (stats.dailyEmailCap - stats.emailsSentToday).coerceAtLeast(0)

    var isMultiSelect by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    val selectedCount = selectedIds.size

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Applications",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.7).sp
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    if (canRestoreDeleted) {
                        StatusPill(
                            text = "Restore Last",
                            containerColor = colors.emeraldTint,
                            contentColor = colors.emerald,
                            modifier = Modifier.clickable(onClick = onRestoreLastDeleted)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                ArchitecturalCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.cta,
                    borderColor = colors.cta,
                    contentPadding = 20.dp
                ) {
                    Text(
                        text = "NEEDS YOU",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.ctaText.copy(alpha = 0.65f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${readyCount + progressCount} active applications",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ctaText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$readyCount ready to send · $sentCount sent · $quotaRemaining/${stats.dailyEmailCap} emails left today",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ctaText.copy(alpha = 0.78f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                SegmentedPillControl(
                    options = labels,
                    badges = listOf(readyCount, progressCount, sentCount),
                    selectedIndex = selectedSegment,
                    onSelect = { selectedSegment = it }
                )
                if (isMultiSelect) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$selectedCount selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        SecondaryPillButton(
                            text = if (selectedIds.size == visibleItems.size && visibleItems.isNotEmpty()) "Deselect All" else "Select All",
                            onClick = {
                                if (selectedIds.size == visibleItems.size && visibleItems.isNotEmpty()) {
                                    selectedIds = emptySet()
                                } else {
                                    selectedIds = visibleItems.map { it.application?.id }.filterNotNull().toSet()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryPillButton(
                            text = "Delete ($selectedCount)",
                            onClick = {
                                val toDelete = visibleItems.filter { it.application?.id in selectedIds }
                                onDeleteSelectedApplications(toDelete)
                                selectedIds = emptySet()
                                isMultiSelect = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryPillButton(
                            text = "Done",
                            onClick = {
                                selectedIds = emptySet()
                                isMultiSelect = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                    SecondaryPillButton(
                        text = "Select",
                        onClick = { isMultiSelect = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item(key = "empty_stage") {
                val (title, body) = when (activeStage) {
                    JobStage.READY -> "Nothing ready to send" to "Tailor a resume from Home to generate your ATS PDF and cold email draft."
                    JobStage.PROGRESS -> "No applications in progress" to "Roles you open in Smart Apply or move to In Progress appear here."
                    JobStage.SENT -> "No sent applications yet" to "Applications sent via Gmail or marked Sent are tracked here."
                }
                EmptyStateCard(
                    icon = Icons.Outlined.WorkOutline,
                    title = title,
                    message = body,
                    actions = if (activeStage == JobStage.READY) {
                        listOf(
                            EmptyStateAction(
                                label = "Browse Roles",
                                primary = true,
                                onClick = onGoHome
                            )
                        )
                    } else {
                        emptyList()
                    },
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        } else {
            items(
                items = visibleItems,
                key = { it.application?.id ?: it.job.id }
            ) { item ->
                val isSelected = item.application?.id in selectedIds
                SwipeToDeleteContainer(
                    onDelete = { onDeleteApplication(item) }
                ) {
                    ApplicationCard(
                        item = item,
                        isSending = sendingApplicationId == item.application?.id,
                        onPreviewPdf = { onPreviewPdf(item) },
                        onSendEmail = { onSendEmail(item) },
                        onOpenSmartApply = { onOpenSmartApply(item) },
                        onMoveStage = { stage -> onMoveStage(item, stage) },
                        isSelected = isSelected,
                        onClick = {
                            if (isMultiSelect) {
                                selectedIds = if (isSelected) selectedIds - (item.application?.id ?: -1L) else selectedIds + (item.application?.id ?: -1L)
                            } else {
                                // handled by ApplicationCard internal open review
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplicationCard(
    item: JobWithApplication,
    isSending: Boolean,
    onPreviewPdf: () -> Unit,
    onSendEmail: () -> Unit,
    onOpenSmartApply: () -> Unit,
    onMoveStage: (JobStage) -> Unit,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val colors = JobPilotTheme.colors
    val context = LocalContext.current
    val job = item.job
    val app = item.application ?: return
    val currentStage = runCatching { JobStage.valueOf(app.stage) }.getOrDefault(JobStage.READY)
    var stageMenuOpen by remember { mutableStateOf(false) }

    ArchitecturalCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isSelected) Modifier.border(2.dp, colors.cta, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(onClick = onClick),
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
                    text = job.company.ifBlank { "Company" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MatchScorePill(score = job.matchScore)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (app.tailoredPdfFilename.isNotBlank()) {
                StatusPill(
                    text = app.tailoredPdfFilename,
                    containerColor = colors.tile,
                    contentColor = colors.textPrimary,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (app.sentAt != null) {
                StatusPill(
                    text = "Sent ${formatShortDate(app.sentAt!!)}",
                    containerColor = colors.emeraldTint,
                    contentColor = colors.emerald
                )
            }
        }

        if (app.emailTo.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "To: ${app.emailTo}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionTile(
                icon = Icons.Outlined.Description,
                label = "Open PDF",
                onClick = {
                    val file = File(app.tailoredPdfPath)
                    if (file.exists()) {
                        PdfViewerHelper.openPdfInViewer(context, file)
                            .onFailure { onPreviewPdf() }
                    } else {
                        onPreviewPdf()
                    }
                },
                enabled = app.tailoredPdfPath.isNotBlank(),
                modifier = Modifier.weight(1f)
            )
            if (currentStage != JobStage.SENT) {
                ActionTile(
                    icon = Icons.Outlined.Email,
                    label = "Send",
                    emphasized = currentStage == JobStage.READY && app.emailTo.isNotBlank(),
                    isLoading = isSending,
                    enabled = app.emailTo.isNotBlank() && app.tailoredPdfPath.isNotBlank(),
                    onClick = onSendEmail,
                    modifier = Modifier.weight(1f)
                )
            } else {
                ActionTile(
                    icon = Icons.Outlined.OpenInBrowser,
                    label = "Open",
                    onClick = onOpenSmartApply,
                    modifier = Modifier.weight(1f)
                )
            }
            ActionTile(
                icon = Icons.Outlined.SwapHoriz,
                label = "Stage",
                onClick = { stageMenuOpen = true },
                modifier = Modifier.weight(1f)
            )
        }

        DropdownMenu(
            expanded = stageMenuOpen,
            onDismissRequest = { stageMenuOpen = false }
        ) {
            JobStage.entries.forEach { stage ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = when (stage) {
                                JobStage.READY -> "Move to Ready"
                                JobStage.PROGRESS -> "Move to In Progress"
                                JobStage.SENT -> "Mark as Sent"
                            },
                            fontWeight = if (stage == currentStage) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        stageMenuOpen = false
                        onMoveStage(stage)
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Open Smart Apply") },
                onClick = {
                    stageMenuOpen = false
                    onOpenSmartApply()
                }
            )
        }
    }
}

private fun formatShortDate(millis: Long): String {
    return SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
}
