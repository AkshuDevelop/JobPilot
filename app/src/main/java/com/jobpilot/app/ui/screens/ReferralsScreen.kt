package com.jobpilot.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.DashboardStats
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.CompanyMonogram
import com.jobpilot.app.ui.components.EmptyStateCard
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.components.SwipeToDeleteContainer
import com.jobpilot.app.ui.theme.JobPilotTheme

@Composable
fun ReferralsScreen(
    referrals: List<ReferralEntity>,
    stats: DashboardStats,
    onOpenReview: (ReferralEntity) -> Unit,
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
                }
                Spacer(Modifier.height(14.dp))
                SegmentedPillControl(
                    options = labels,
                    selectedIndex = selectedSegment,
                    onSelect = { selectedSegment = it }
                )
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
                ReferralCard(
                    referral = referral,
                    onClick = { onOpenReview(referral) }
                )
            }
        }
    }
}

@Composable
private fun ReferralCard(
    referral: ReferralEntity,
    onClick: () -> Unit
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
    }
}
