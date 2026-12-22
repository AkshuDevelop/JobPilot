package com.jobpilot.app.ui.sheets

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jobpilot.app.automation.EmailDraftBuilder
import com.jobpilot.app.automation.PdfViewerHelper
import com.jobpilot.app.automation.ReferralSearchResult
import com.jobpilot.app.automation.SmartApplyAutofillHelper
import com.jobpilot.app.automation.SmartApplyController
import com.jobpilot.app.automation.SmartApplyWebView
import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ReferralCandidate
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.coroutines.launch
import java.io.File

/**
 * Full-screen Dialog (NOT ModalBottomSheet) so vertical WebView scrolling is never stolen
 * by bottom-sheet drag gestures.
 */
@Composable
fun SmartApplySheet(
    job: JobEntity,
    existingApplication: ApplicationEntity?,
    applicantProfile: ApplicantProfile,
    resumeProfileData: ResumeProfileData?,
    userDisplayName: String,
    userEmail: String,
    isSendingEmail: Boolean,
    onDismiss: () -> Unit,
    onEnsureTailored: suspend (JobEntity) -> Result<ApplicationEntity>,
    onBuildAutofill: suspend (List<String>) -> Result<Map<String, String>>,
    onFindContacts: suspend (JobEntity) -> ReferralSearchResult,
    onSendViaGmailApi: (ApplicationEntity) -> Unit,
    onOpenInGmailApp: (to: String, subject: String, body: String, pdfFile: File?) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val colors = JobPilotTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember { SmartApplyController() }

    val fallbackDraft = remember(job.id, applicantProfile, resumeProfileData, userDisplayName, userEmail) {
        EmailDraftBuilder.buildColdApplicationEmail(
            job = job,
            resume = resumeProfileData,
            fallbackName = userDisplayName,
            fallbackEmail = userEmail,
            applicantProfile = applicantProfile
        )
    }

    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Fill Form, 1 = Send Email
    var progress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(job.url) }
    var detectedFields by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFilling by remember { mutableStateOf(false) }

    var application by remember(job.id, existingApplication?.id) { mutableStateOf(existingApplication) }
    var isAutoTailoring by remember(job.id) { mutableStateOf(false) }
    var tailorError by remember(job.id) { mutableStateOf<String?>(null) }

    var bestContact by remember(job.id) { mutableStateOf<ReferralCandidate?>(null) }
    var isFindingContact by remember(job.id) { mutableStateOf(false) }
    var searchedContactsOnce by remember(job.id) { mutableStateOf(false) }

    var emailTo by remember(job.id) {
        mutableStateOf(existingApplication?.emailTo?.ifBlank { job.contactEmail } ?: job.contactEmail)
    }
    var emailSubject by remember(job.id) {
        mutableStateOf(existingApplication?.emailSubject?.ifBlank { fallbackDraft.first } ?: fallbackDraft.first)
    }
    var emailBody by remember(job.id) {
        mutableStateOf(existingApplication?.emailBody?.ifBlank { fallbackDraft.second } ?: fallbackDraft.second)
    }

    LaunchedEffect(selectedMode, job.id) {
        if (selectedMode == 1 && emailTo.isBlank() && !searchedContactsOnce) {
            searchedContactsOnce = true
            isFindingContact = true
            val result = runCatching { onFindContacts(job) }.getOrNull()
            val top = result?.candidates?.firstOrNull()
            bestContact = top
            if (emailTo.isBlank()) {
                val foundEmail = result?.candidates?.firstOrNull { it.email.contains("@") }?.email.orEmpty()
                if (foundEmail.isNotBlank()) {
                    emailTo = foundEmail
                }
            }
            isFindingContact = false
        }
    }

    LaunchedEffect(job.id) {
        val currentHasPdf = existingApplication?.tailoredPdfPath?.let { it.isNotBlank() && File(it).exists() } == true
        if (!currentHasPdf) {
            isAutoTailoring = true
            tailorError = null
            onEnsureTailored(job)
                .onSuccess { app ->
                    application = app
                    if (emailTo.isBlank()) emailTo = app.emailTo.ifBlank { job.contactEmail }
                    if (app.emailSubject.isNotBlank()) emailSubject = app.emailSubject
                    if (app.emailBody.isNotBlank()) emailBody = app.emailBody
                }
                .onFailure { err ->
                    tailorError = err.message ?: "Could not auto-tailor resume"
                }
            isAutoTailoring = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.tile)
                        .border(0.75.dp, colors.borderHairline, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Apply",
                        style = MaterialTheme.typography.titleLarge,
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
                val pdfPath = application?.tailoredPdfPath.orEmpty()
                val pdfName = application?.tailoredPdfFilename.orEmpty()
                if (pdfName.isNotBlank() && pdfPath.isNotBlank()) {
                    StatusPill(
                        text = "Open PDF",
                        leadingIcon = Icons.Outlined.Description,
                        containerColor = colors.emeraldTint,
                        contentColor = colors.emerald,
                        modifier = Modifier.clickable {
                            PdfViewerHelper.openPdfInViewer(context, File(pdfPath))
                                .onFailure { err -> onStatusMessage(err.message ?: "No PDF viewer found") }
                        }
                    )
                }
            }

            if (isAutoTailoring) {
                ArchitecturalCard(contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.cta
                        )
                        Text(
                            text = "Auto-tailoring your 1-page ATS PDF & email draft...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            } else if (!tailorError.isNullOrBlank()) {
                ArchitecturalCard(
                    containerColor = colors.amberTint,
                    borderColor = colors.amber.copy(alpha = 0.25f),
                    contentPadding = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Using pre-filled draft ($tailorError)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.amber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SegmentedPillControl(
                options = listOf("Fill Form", "Send Email"),
                selectedIndex = selectedMode,
                onSelect = { selectedMode = it }
            )

            if (selectedMode == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.amberTint)
                        .border(0.75.dp, colors.amber.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Review filled fields and tap Submit yourself.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.amber
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecondaryPillButton(
                        text = "Next Step",
                        onClick = {
                            controller.clickNextStep { clicked ->
                                onStatusMessage(
                                    if (clicked) "Moved to next form step" else "No Next / Continue button found"
                                )
                            }
                        }
                    )
                    PrimaryPillButton(
                        text = "Auto-Fill with AI",
                        leadingIcon = Icons.Outlined.AutoFixHigh,
                        isLoading = isFilling,
                        onClick = {
                            isFilling = true
                            val baseMap = SmartApplyAutofillHelper.buildRichFieldMap(
                                profile = applicantProfile,
                                resume = resumeProfileData,
                                job = job
                            )
                            controller.autofill(baseMap) { baseCount ->
                                controller.scanStructuredFields { structuredJson ->
                                    scope.launch {
                                        if (structuredJson.isBlank() || structuredJson == "[]") {
                                            isFilling = false
                                            if (baseCount > 0) {
                                                onStatusMessage("Filled $baseCount form field(s). Review before submitting.")
                                            } else {
                                                onStatusMessage("No editable fields found — try scrolling to the form first.")
                                            }
                                            return@launch
                                        }
                                        val aiResult = onBuildAutofill(listOf(structuredJson))
                                        aiResult.onSuccess { aiMap ->
                                            controller.autofill(aiMap) { aiCount ->
                                                isFilling = false
                                                val total = (baseCount + aiCount).coerceAtLeast(baseCount)
                                                if (total > 0) {
                                                    onStatusMessage("Filled $total form field(s). Review before submitting.")
                                                } else {
                                                    onStatusMessage("No matching fields found — try scrolling to the form first.")
                                                }
                                            }
                                        }.onFailure {
                                            isFilling = false
                                            if (baseCount > 0) {
                                                onStatusMessage("Filled $baseCount form field(s) from your profile.")
                                            } else {
                                                onStatusMessage("No editable fields found — try scrolling to the form first.")
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.cta,
                        trackColor = colors.tile
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(0.75.dp, colors.borderStrong, RoundedCornerShape(18.dp))
                ) {
                    if (job.url.isBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "This role does not have an application URL. Switch to Send Email to apply directly.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    } else {
                        val tailoredPdfFile = application?.tailoredPdfPath
                            ?.takeIf { it.isNotBlank() }
                            ?.let { File(it) }
                            ?.takeIf { it.exists() }
                        SmartApplyWebView(
                            url = currentUrl.ifBlank { job.url },
                            controller = controller,
                            tailoredPdfFile = tailoredPdfFile,
                            onProgressChange = { progress = it },
                            onUrlChange = { currentUrl = it },
                            onPdfAttached = { filename ->
                                onStatusMessage("Attached $filename")
                            },
                            showManualSubmitNotice = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val fromLabel = listOf(userDisplayName, userEmail)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                        .ifBlank { "Upload Master Resume or connect Gmail in Profile" }
                    StatusPill(
                        text = "From: $fromLabel",
                        containerColor = colors.tile,
                        contentColor = colors.textPrimary
                    )

                    if (isFindingContact) {
                        ArchitecturalCard(contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 1.8.dp,
                                    color = colors.cta
                                )
                                Text(
                                    text = "Looking up best hiring contact at ${job.company.ifBlank { "company" }}...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else if (bestContact != null) {
                        val contact = bestContact!!
                        ArchitecturalCard(
                            containerColor = colors.emeraldTint,
                            borderColor = colors.emerald.copy(alpha = 0.25f),
                            contentPadding = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "BEST REFERRAL CONTACT",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.emerald
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(contact.name.ifBlank { "Hiring Contact" })
                                    if (contact.title.isNotBlank()) {
                                        append(" · ")
                                        append(contact.title)
                                    }
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (contact.email.isNotBlank()) {
                                    "Found via ${contact.source} · ${contact.email}"
                                } else {
                                    "Message directly on LinkedIn or paste their email below"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (contact.email.isNotBlank()) {
                                    SecondaryPillButton(
                                        text = "Use Email",
                                        onClick = { emailTo = contact.email }
                                    )
                                }
                                if (contact.linkedInUrl.isNotBlank()) {
                                    SecondaryPillButton(
                                        text = "LinkedIn",
                                        leadingIcon = Icons.Outlined.OpenInNew,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(contact.linkedInUrl))
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = emailTo,
                        onValueChange = { emailTo = it },
                        label = { Text("Recipient email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailSubject,
                        onValueChange = { emailSubject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailBody,
                        onValueChange = { emailBody = it },
                        label = { Text("Message (written as ${userDisplayName.ifBlank { "you" }})") },
                        minLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val pdfFile = application?.tailoredPdfPath
                        ?.takeIf { it.isNotBlank() }
                        ?.let { File(it) }
                        ?.takeIf { it.exists() }
                    if (pdfFile != null) {
                        StatusPill(
                            text = "Tap to open ${application?.tailoredPdfFilename?.ifBlank { pdfFile.name } ?: pdfFile.name}",
                            leadingIcon = Icons.Outlined.Description,
                            containerColor = colors.emeraldTint,
                            contentColor = colors.emerald,
                            modifier = Modifier.clickable {
                                PdfViewerHelper.openPdfInViewer(context, pdfFile)
                                    .onFailure { err -> onStatusMessage(err.message ?: "No PDF viewer found") }
                            }
                        )
                    }

                    PrimaryPillButton(
                        text = "Send via Gmail API",
                        leadingIcon = Icons.Outlined.Email,
                        isLoading = isSendingEmail,
                        enabled = emailTo.isNotBlank() && application != null,
                        onClick = {
                            val app = application ?: return@PrimaryPillButton
                            onSendViaGmailApi(
                                app.copy(
                                    emailTo = emailTo.trim(),
                                    emailSubject = emailSubject.trim(),
                                    emailBody = emailBody.trim()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    SecondaryPillButton(
                        text = "Open in Gmail App (No OAuth Needed)",
                        leadingIcon = Icons.Outlined.OpenInNew,
                        enabled = emailSubject.isNotBlank() || emailBody.isNotBlank(),
                        onClick = {
                            onOpenInGmailApp(emailTo.trim(), emailSubject.trim(), emailBody.trim(), pdfFile)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
