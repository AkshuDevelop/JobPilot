package com.jobpilot.app.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralReviewSheet(
    referral: ReferralEntity,
    isSending: Boolean,
    onDismissSheet: () -> Unit,
    onApprove: (subject: String, message: String) -> Unit,
    onSendApproved: (ReferralEntity) -> Unit,
    onOpenInGmailApp: (subject: String, message: String) -> Unit,
    onDismissReferral: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subject by remember(referral.id) { mutableStateOf(referral.draftSubject) }
    var message by remember(referral.id) { mutableStateOf(referral.draftMessage) }
    val status = runCatching { ReferralStatus.valueOf(referral.status) }.getOrDefault(ReferralStatus.PENDING)
    val isApproved = status == ReferralStatus.APPROVED
    val isSent = status == ReferralStatus.SENT

    ModalBottomSheet(
        onDismissRequest = onDismissSheet,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = referral.personName.ifBlank { "Referral Review" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = listOf(referral.company, referral.contactEmail)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                StatusPill(
                    text = status.name.lowercase().replaceFirstChar { it.uppercase() },
                    containerColor = when (status) {
                        ReferralStatus.APPROVED -> colors.emeraldTint
                        ReferralStatus.PENDING -> colors.amberTint
                        else -> colors.tile
                    },
                    contentColor = when (status) {
                        ReferralStatus.APPROVED -> colors.emerald
                        ReferralStatus.PENDING -> colors.amber
                        else -> colors.textSecondary
                    }
                )
            }

            // Clear recipient card so user ALWAYS knows exactly who receives this referral
            com.jobpilot.app.ui.components.ArchitecturalCard(
                containerColor = if (referral.contactEmail.isNotBlank()) colors.card else colors.amberTint
            ) {
                Text(
                    text = "RECIPIENT (TO)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (referral.contactEmail.isNotBlank()) colors.textMuted else colors.amber
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${referral.personName.ifBlank { "Unknown Contact" }} · ${referral.company}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = if (referral.contactEmail.isNotBlank()) {
                        referral.contactEmail
                    } else {
                        "No verified email address yet — find a real contact via Referral Finder or message on LinkedIn before sending."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (referral.contactEmail.isNotBlank()) colors.emerald else colors.amber
                )
            }

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject") },
                singleLine = true,
                enabled = !isSent,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Message") },
                minLines = 6,
                enabled = !isSent,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isSent) {
                if (!isApproved) {
                    PrimaryPillButton(
                        text = "Approve Draft",
                        leadingIcon = Icons.Outlined.CheckCircle,
                        onClick = { onApprove(subject.trim(), message.trim()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecondaryPillButton(
                        text = "Dismiss",
                        leadingIcon = Icons.Outlined.Close,
                        onClick = onDismissReferral,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryPillButton(
                        text = "Send via Gmail",
                        leadingIcon = Icons.Outlined.Email,
                        enabled = isApproved && referral.contactEmail.isNotBlank(),
                        isLoading = isSending,
                        onClick = {
                            onSendApproved(
                                referral.copy(
                                    draftSubject = subject.trim(),
                                    draftMessage = message.trim()
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                SecondaryPillButton(
                    text = "Open in Gmail App",
                    leadingIcon = Icons.Outlined.OpenInNew,
                    enabled = subject.isNotBlank() || message.isNotBlank(),
                    onClick = { onOpenInGmailApp(subject.trim(), message.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isApproved) {
                    Text(
                        text = "Explicit approval is required before sending any referral email.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
