package com.jobpilot.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.automation.EmailDraftBuilder
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.DashboardStats
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.CompanyMonogram
import com.jobpilot.app.ui.components.EmptyStateCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.components.SwipeToDeleteContainer
import com.jobpilot.app.ui.theme.JobPilotTheme
import androidx.compose.material.icons.outlined.ContentCopy

@Composable
fun ReferralsScreen(
    referrals: List<ReferralEntity>,
    stats: DashboardStats,
    onOpenReview: (ReferralEntity) -> Unit,
    onDeleteReferral: (ReferralEntity) -> Unit,
    onDeleteSelectedReferrals: (List<ReferralEntity>) -> Unit,
    onRestoreLastDeleted: () -> Unit,
    canRestoreDeleted: Boolean = false,
    onStatusMessage: (String) -> Unit = {},
    context: Context,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    var selectedSegment by remember { mutableIntStateOf(0) }
    val statuses = listOf(ReferralStatus.PENDING, ReferralStatus.APPROVED, ReferralStatus.SENT)
    val labels = listOf("Pending", "Approved", "Sent")
    val activeStatus = statuses[selectedSegment]

    val pendingCount = remember(referrals) {
        referrals.count { it.status == ReferralStatus.PENDING.name }
    }
    val approvedCount = remember(referrals) {
        referrals.count { it.status == ReferralStatus.APPROVED.name }
    }
    val visible = remember(referrals, activeStatus) {
        referrals.filter { it.status == activeStatus.name }
    }
    val quotaRemaining = (stats.dailyEmailCap - stats.emailsSentToday).coerceAtLeast(0)
    var recentlyDeletedReferrals by remember { mutableStateOf<List<ReferralEntity>>(emptyList()) }

    val canRestore = canRestoreDeleted || recentlyDeletedReferrals.isNotEmpty()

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
                Text(
                    text = "Referrals",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                ArchitecturalCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 20.dp
                ) {
                    Text(
                        text = "HUMAN-IN-THE-LOOP",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$pendingCount awaiting explicit approval",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$approvedCount approved · Zero auto-send · $quotaRemaining/${stats.dailyEmailCap} daily emails left",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    if (canRestore) {
                        Spacer(Modifier.height(8.dp))
                        StatusPill(
                            text = "Restore Last",
                            containerColor = colors.emeraldTint,
                            contentColor = colors.emerald,
                            modifier = Modifier.clickable(onClick = onRestoreLastDeleted)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                SegmentedPillControl(
                    options = labels,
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
                            text = if (selectedIds.size == visible.size && visible.isNotEmpty()) "Deselect All" else "Select All",
                            onClick = {
                                if (selectedIds.size == visible.size && visible.isNotEmpty()) {
                                    selectedIds = emptySet()
                                } else {
                                    selectedIds = visible.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryPillButton(
                            text = "Delete ($selectedCount)",
                            onClick = {
                                val toDelete = visible.filter { it.id in selectedIds }
                                onDeleteSelectedReferrals(toDelete)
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

        if (visible.isEmpty()) {
            item(key = "empty_referrals") {
                val (title, body) = when (activeStatus) {
                    ReferralStatus.PENDING -> "No pending drafts" to "When you tailor a job that includes a recruiter or referrer email, a draft lands here for review."
                    ReferralStatus.APPROVED -> "No approved drafts" to "Review and approve a pending referral draft before sending via Gmail."
                    ReferralStatus.SENT -> "No referrals sent yet" to "Sent outreach messages appear here once you approve and send them."
                    ReferralStatus.REPLIED, ReferralStatus.REPLIED_IN_SPAM -> "Replies received" to "Tap a referral to view the reply status and preview."
                    ReferralStatus.BOUNCED, ReferralStatus.AUTO_REPLY, ReferralStatus.FOLLOW_UP_DUE -> "Needs attention" to "Bounced, auto-replied, or follow-up due referrals appear here."
                    ReferralStatus.DISMISSED -> "No dismissed drafts" to ""
                }
                EmptyStateCard(
                    icon = Icons.Outlined.MailOutline,
                    title = title,
                    message = body,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        } else {
            items(
                items = visible,
                key = { it.id }
            ) { referral ->
                val isSelected = referral.id in selectedIds
                SwipeToDeleteContainer(
                    onDelete = { onDeleteReferral(referral) }
                ) {
                    ReferralCard(
                        referral = referral,
                        isSelected = isSelected,
                        context = context,
                        onClick = {
                            if (isMultiSelect) {
                                selectedIds = if (isSelected) selectedIds - referral.id else selectedIds + referral.id
                            } else {
                                onOpenReview(referral)
                            }
                        },
                        onStatusMessage = onStatusMessage
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferralCard(
    referral: ReferralEntity,
    onClick: () -> Unit,
    isSelected: Boolean = false,
    context: Context,
    onStatusMessage: (String) -> Unit = {}
) {
    val colors = JobPilotTheme.colors
    val status = runCatching { ReferralStatus.valueOf(referral.status) }.getOrDefault(ReferralStatus.PENDING)
    ArchitecturalCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompanyMonogram(company = referral.company.ifBlank { referral.personName })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = referral.personName.ifBlank { "Hiring Contact" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (referral.role.isNotBlank()) append(referral.role)
                        if (referral.company.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(referral.company)
                        }
                    }.ifBlank { referral.contactEmail },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val isReply = ReferralStatus.isHumanReply(referral.status)
            val isSpam = referral.status.equals(ReferralStatus.REPLIED_IN_SPAM.name, ignoreCase = true)
            when (status) {
                ReferralStatus.PENDING -> StatusPill(
                    text = "Review",
                    containerColor = colors.amberTint,
                    contentColor = colors.amber
                )
                ReferralStatus.APPROVED -> StatusPill(
                    text = "Approved",
                    containerColor = colors.emeraldTint,
                    contentColor = colors.emerald
                )
                ReferralStatus.SENT -> StatusPill(
                    text = "Sent",
                    containerColor = colors.tile,
                    contentColor = colors.textPrimary
                )
                ReferralStatus.REPLIED -> StatusPill(
                    text = "Replied",
                    containerColor = colors.emeraldTint,
                    contentColor = colors.emerald
                )
                ReferralStatus.REPLIED_IN_SPAM -> StatusPill(
                    text = "Replied (Spam)",
                    containerColor = colors.amberTint,
                    contentColor = colors.amber
                )
                ReferralStatus.BOUNCED -> StatusPill(
                    text = "Bounced",
                    containerColor = colors.tile,
                    contentColor = colors.textMuted
                )
                ReferralStatus.AUTO_REPLY -> StatusPill(
                    text = "Auto Reply",
                    containerColor = colors.tile,
                    contentColor = colors.textMuted
                )
                ReferralStatus.FOLLOW_UP_DUE -> StatusPill(
                    text = "Follow Up",
                    containerColor = colors.amberTint,
                    contentColor = colors.amber
                )
                ReferralStatus.DISMISSED -> StatusPill(
                    text = "Dismissed",
                    containerColor = colors.tile,
                    contentColor = colors.textMuted
                )
            }
            // Reply preview + Spam warning shown below the status pill.
            if (isReply) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSpam) {
                        Icon(
                            imageVector = Icons.Outlined.Report,
                            contentDescription = "Spam",
                            tint = colors.amber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "WARNING: This reply landed in your Spam folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.amber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.MarkEmailRead,
                            contentDescription = "Replied",
                            tint = colors.emerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "A reply has been detected in your inbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.emerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = referral.draftSubject.ifBlank { "Referral draft" },
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = referral.draftMessage,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        // Follow-up due badge: Day 5-7 or Day 14 after sending
        val sentAt = referral.sentAt ?: 0L
        val now = System.currentTimeMillis()
        val daysSinceSent = if (sentAt > 0) (now - sentAt) / (24 * 60 * 60 * 1000) else 0L
        val isFollowUpDue = daysSinceSent >= 5 && daysSinceSent <= 14 && referral.status == ReferralStatus.SENT.name
        if (isFollowUpDue) {
            Spacer(Modifier.height(8.dp))
            StatusPill(
                text = "Follow Up Due (Day $daysSinceSent)",
                containerColor = colors.amberTint,
                contentColor = colors.amber
            )
        }

        // 1-tap Copy LinkedIn DM button
        Spacer(Modifier.height(8.dp))
        SecondaryPillButton(
            text = "Copy LinkedIn DM",
            leadingIcon = Icons.Outlined.ContentCopy,
            onClick = {
                val dmBody = EmailDraftBuilder.buildReferralEmail(
                    company = referral.company,
                    role = referral.role,
                    personName = referral.personName,
                    resume = null,
                    fallbackName = ""
                ).second
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Referral DM", dmBody))
                onStatusMessage("DM copied to clipboard")
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
