package com.jobpilot.app.ui.sheets

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jobpilot.app.automation.ReferralSearchResult
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ReferralCandidate
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.CompanyMonogram
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SectionHeaderLabel
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralFinderSheet(
    job: JobEntity,
    onDismiss: () -> Unit,
    onSearch: suspend (company: String, roleHint: String, contactEmail: String, contactName: String) -> ReferralSearchResult,
    onSelectCandidate: (ReferralCandidate) -> Unit,
    onOpenLinkedInAuthenticated: (url: String) -> Unit = {}
) {
    val colors = JobPilotTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLoading by remember { mutableStateOf(true) }
    var searchResult by remember { mutableStateOf<ReferralSearchResult?>(null) }
    var showManualForm by remember { mutableStateOf(false) }

    var manualName by remember { mutableStateOf("") }
    var manualEmail by remember { mutableStateOf("") }
    var manualLinkedIn by remember { mutableStateOf("") }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(job.id, refreshTrigger) {
        isLoading = true
        searchResult = onSearch(job.company, job.title, job.contactEmail, job.contactName)
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Referral Finder",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${job.title} · ${job.company.ifBlank { "Company" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val linkedInUrl = searchResult?.linkedInSearchUrl.orEmpty()
                    if (linkedInUrl.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInBrowser,
                            contentDescription = "LinkedIn people search",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkedInUrl)))
                                    }
                                }
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh search",
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(enabled = !isLoading) { refreshTrigger++ }
                    )
                }
            }

            if (isLoading) {
                ArchitecturalCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.cta
                        )
                        Text(
                            text = "Finding recruiters & hiring engineers at ${job.company.ifBlank { "this company" }}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            } else {
                val result = searchResult
                if (result != null && result.sourcesUsed.isNotEmpty()) {
                    Text(
                        text = "Auto-discovered via ${result.sourcesUsed.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }

                val candidates = result?.candidates.orEmpty()
                if (candidates.isNotEmpty()) {
                    SectionHeaderLabel("Top Matches (${candidates.size})")
                    candidates.forEachIndexed { idx, candidate ->
                        ArchitecturalCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompanyMonogram(company = candidate.name.ifBlank { job.company }, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.name.ifBlank { "Hiring Contact" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOf(candidate.title, candidate.email)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                            .ifBlank { candidate.company },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(
                                    text = if (idx == 0) "Best" else candidate.source.ifBlank { "Web" },
                                    containerColor = if (idx == 0) colors.emeraldTint else colors.tile,
                                    contentColor = if (idx == 0) colors.emerald else colors.textSecondary
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PrimaryPillButton(
                                    text = "Draft Referral",
                                    leadingIcon = Icons.Outlined.AutoAwesome,
                                    onClick = { onSelectCandidate(candidate) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (candidate.linkedInUrl.isNotBlank()) {
                                    SecondaryPillButton(
                                        text = "Profile",
                                        leadingIcon = Icons.Outlined.OpenInBrowser,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(candidate.linkedInUrl))
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    ArchitecturalCard(contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No verified recruiter email found automatically for ${job.company.ifBlank { "this company" }}. Copy the pre-written DM below and open LinkedIn People search.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        val dmUrl = searchResult?.linkedInSearchUrl.orEmpty()
                        val dmText = searchResult?.suggestedDmMessage.orEmpty()
                        if (dmUrl.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            PrimaryPillButton(
                                text = "Find Referrers on LinkedIn",
                                leadingIcon = Icons.Outlined.OpenInBrowser,
                                onClick = {
                                    if (dmText.isNotBlank()) {
                                        clipboard.setText(AnnotatedString(dmText))
                                    }
                                    onOpenLinkedInAuthenticated(dmUrl)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryPillButton(
                            text = "Draft General Referral",
                            leadingIcon = Icons.Outlined.AutoAwesome,
                            onClick = {
                                onSelectCandidate(
                                    ReferralCandidate(
                                        name = "Hiring Team",
                                        title = job.title,
                                        company = job.company,
                                        linkedInUrl = dmUrl,
                                        email = job.contactEmail,
                                        source = "Template",
                                        snippet = ""
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Collapsed secondary option for manual entry
            Text(
                text = if (showManualForm) "Hide manual contact form" else "+ Add someone manually",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
                modifier = Modifier
                    .clickable { showManualForm = !showManualForm }
                    .padding(vertical = 4.dp)
            )

            if (showManualForm) {
                ArchitecturalCard(contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualName,
                            onValueChange = { manualName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = manualEmail,
                            onValueChange = { manualEmail = it },
                            label = { Text("Email (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = manualLinkedIn,
                            onValueChange = { manualLinkedIn = it },
                            label = { Text("LinkedIn URL (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PrimaryPillButton(
                            text = "Create Referral Draft",
                            leadingIcon = Icons.Outlined.PersonAdd,
                            enabled = manualName.isNotBlank() || manualEmail.isNotBlank(),
                            onClick = {
                                onSelectCandidate(
                                    ReferralCandidate(
                                        name = manualName.trim().ifBlank { "Hiring Team" },
                                        title = "",
                                        company = job.company,
                                        linkedInUrl = manualLinkedIn.trim(),
                                        email = manualEmail.trim(),
                                        source = "Manual",
                                        snippet = ""
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
