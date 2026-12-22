package com.jobpilot.app.ui.sheets

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    onSearch: suspend (company: String, roleHint: String) -> ReferralSearchResult,
    onSelectCandidate: (ReferralCandidate) -> Unit
) {
    val colors = JobPilotTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var companyInput by remember(job.id) { mutableStateOf(job.company) }
    var isLoading by remember { mutableStateOf(true) }
    var searchResult by remember { mutableStateOf<ReferralSearchResult?>(null) }

    var manualName by remember { mutableStateOf("") }
    var manualEmail by remember { mutableStateOf("") }
    var manualLinkedIn by remember { mutableStateOf("") }
    var refreshTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(job.id, refreshTrigger) {
        isLoading = true
        searchResult = onSearch(companyInput.trim().ifBlank { job.company }, job.title)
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
            Column {
                Text(
                    text = "Find Referrals",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = companyInput,
                    onValueChange = { companyInput = it },
                    label = { Text("Company name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                SecondaryPillButton(
                    text = "Search",
                    leadingIcon = Icons.Outlined.Search,
                    enabled = !isLoading,
                    onClick = { refreshTrigger++ }
                )
            }

            val linkedInUrl = searchResult?.linkedInSearchUrl.orEmpty()
            if (linkedInUrl.isNotBlank()) {
                PrimaryPillButton(
                    text = "Open LinkedIn People Search",
                    leadingIcon = Icons.Outlined.OpenInBrowser,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkedInUrl)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = colors.cta
                    )
                }
            } else {
                val result = searchResult
                if (result != null && result.sourcesUsed.isNotEmpty()) {
                    Text(
                        text = "Sources: ${result.sourcesUsed.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                if (result != null && result.errors.isNotEmpty()) {
                    Text(
                        text = result.errors.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.amber
                    )
                }

                val candidates = result?.candidates.orEmpty()
                if (candidates.isNotEmpty()) {
                    SectionHeaderLabel("Discovered Contacts (${candidates.size})")
                    candidates.forEach { candidate ->
                        ArchitecturalCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = 14.dp,
                            onClick = { onSelectCandidate(candidate) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompanyMonogram(company = candidate.name.ifBlank { job.company }, size = 38.dp)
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
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(
                                    text = candidate.source.ifBlank { "Draft" },
                                    containerColor = colors.tile,
                                    contentColor = colors.textPrimary
                                )
                            }
                            if (candidate.linkedInUrl.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                SecondaryPillButton(
                                    text = "View LinkedIn",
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
                } else {
                    ArchitecturalCard(contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No contacts returned from API search. Add a Serper or Apollo.io key in Profile, open LinkedIn People Search above, or enter a contact manually below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            SectionHeaderLabel("Add Contact Manually")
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
                                    company = companyInput.trim().ifBlank { job.company },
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
