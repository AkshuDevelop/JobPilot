package com.jobpilot.app.ui.sheets

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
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
import com.jobpilot.app.automation.ReferralFinder
import com.jobpilot.app.automation.ReferralSearchResult
import com.jobpilot.app.automation.ResumeEntityLock
import com.jobpilot.app.automation.SmartApplyAutofillHelper
import com.jobpilot.app.automation.AiRouter
import com.jobpilot.app.automation.SmartApplyAgent
import com.jobpilot.app.automation.SmartApplyController
import com.jobpilot.app.automation.SmartApplyModalHelper
import com.jobpilot.app.automation.SmartApplyPlaybook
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
import androidx.compose.material3.Button
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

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
    onStatusMessage: (String) -> Unit,
    aiRouter: AiRouter,
    json: Json
) {
    val colors = JobPilotTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember { SmartApplyController() }

    val titleCasedName = userDisplayName.toTitleCase()

    val entityLock = remember(resumeProfileData) {
        resumeProfileData?.let { resume ->
            ResumeEntityLock.buildLock(resume = resume)
        }
    }

    val fallbackDraft = remember(job.id, applicantProfile, resumeProfileData, userDisplayName, userEmail) {
        val (subject, body) = EmailDraftBuilder.buildColdApplicationEmail(
            job = job,
            resume = resumeProfileData,
            fallbackName = userDisplayName,
            fallbackEmail = userEmail,
            applicantProfile = applicantProfile
        )
        // Issue 3: Enforce ResumeEntityLock on email drafts — fix misspelled project names,
        // lock exact project titles from the Master Resume.
        val lockedSubject = entityLock?.let { lock ->
            ResumeEntityLock.autocorrectProperNouns(subject, lock.properNouns).first
        } ?: subject
        val lockedBody = entityLock?.let { lock ->
            ResumeEntityLock.autocorrectProperNouns(body, lock.properNouns).first
        } ?: body
        lockedSubject to lockedBody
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
    var suggestedEmail by remember(job.id) { mutableStateOf<String?>(null) }
    var isFindingSuggestedEmail by remember(job.id) { mutableStateOf(false) }

    // Agentic Smart Apply step tracking (live 1-line compact step pill)
    var agentStep by remember { mutableIntStateOf(0) }
    var agentMaxSteps by remember { mutableIntStateOf(10) }
    var agentStatus by remember { mutableStateOf<String?>(null) } // "running" | "paused" | "done" | "error" | null
    var agentStepLog by remember { mutableStateOf("") }
    var isAgentRunning by remember { mutableStateOf(false) }
    val stopAgentRequested = remember { AtomicBoolean(false) }
    var isWebViewExpanded by remember { mutableStateOf(false) }
    var filledFieldCount by remember { mutableIntStateOf(0) }
    var hasVisibleSubmit by remember { mutableStateOf(false) }
    var customPdfFile by remember(job.id) { mutableStateOf<File?>(null) }
    val portalPlatform = remember(job.url) {
        SmartApplyPlaybook.detect(job.url)
    }
    val displayTitle = remember(job.title) {
        SmartApplyModalHelper.dedupeJobTitle(job.title)
    }
    val customPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val dest = File(context.cacheDir, "attached_${System.currentTimeMillis()}.pdf")
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                }
                if (dest.exists() && dest.length() > 0L) {
                    customPdfFile = dest
                    onStatusMessage("Attached custom PDF")
                }
            }.onFailure {
                onStatusMessage("Could not attach selected PDF")
            }
        }
    }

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
                val foundEmail = result?.candidates?.firstOrNull { cand ->
                    cand.email.contains("@") &&
                        isRealNamedHuman(cand) &&
                        cand.source != "MX Suggested" &&
                        cand.source != "Pattern Guess" &&
                        !com.jobpilot.app.automation.EmailRecipientValidator.isBlockedForReferral(cand.email)
                }?.email.orEmpty()
                if (foundEmail.isNotBlank()) {
                    emailTo = foundEmail
                }
            }
            isFindingContact = false
        }
    }

    // Issue 2: When no real contact email found, suggest company-domain emails
    // (careers@, hr@, jobs@, talent@) verified via domain resolution.
    LaunchedEffect(selectedMode, job.id, bestContact, emailTo) {
        val isReal = bestContact?.let { isRealNamedHuman(it) } ?: false
        if (selectedMode == 1 && !isReal && emailTo.isBlank() && suggestedEmail == null &&
            !isFindingSuggestedEmail
        ) {
            isFindingSuggestedEmail = true
            val suggestions = withContext(Dispatchers.IO) {
                ReferralFinder.suggestCompanyEmails(company = job.company, jobUrl = job.url)
            }
            if (suggestions.isNotEmpty()) {
                suggestedEmail = suggestions.first()
            }
            isFindingSuggestedEmail = false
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
                        text = displayTitle.ifBlank { "Smart Apply" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = job.company.ifBlank { "Company" },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selectedMode == 0 && job.url.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.tile)
                            .border(0.75.dp, colors.borderHairline, CircleShape)
                            .clickable {
                                isWebViewExpanded = !isWebViewExpanded
                                controller.ensureModalVisibleAndScrollSubmit()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isWebViewExpanded) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                            contentDescription = if (isWebViewExpanded) "Collapse view" else "Expand WebView",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                val pdfPath = customPdfFile?.absolutePath ?: application?.tailoredPdfPath.orEmpty()
                val pdfName = customPdfFile?.name ?: application?.tailoredPdfFilename.orEmpty()
                if (pdfName.isNotBlank() && pdfPath.isNotBlank()) {
                    StatusPill(
                        text = "PDF",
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

            if (!isWebViewExpanded && isAutoTailoring) {
                ArchitecturalCard(contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = colors.cta
                        )
                        Text(
                            text = "Tailoring 1-page ATS PDF & draft...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            } else if (!isWebViewExpanded && !tailorError.isNullOrBlank()) {
                ArchitecturalCard(
                    containerColor = colors.amberTint,
                    borderColor = colors.amber.copy(alpha = 0.25f),
                    contentPadding = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Using pre-filled draft ($tailorError)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.amber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isWebViewExpanded) {
                SegmentedPillControl(
                    options = listOf("Fill Form", "Send Email"),
                    selectedIndex = selectedMode,
                    onSelect = { selectedMode = it }
                )
            }

            if (selectedMode == 0) {
                if (!isWebViewExpanded && (filledFieldCount > 0 || hasVisibleSubmit)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.amberTint)
                            .border(0.75.dp, colors.amber.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = colors.amber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Review filled fields and tap Submit yourself.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.amber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Single compact action bar (reclaims ~80-85% viewport height for WebView)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryPillButton(
                        text = when {
                            isAgentRunning -> "Pause ($agentStep/$agentMaxSteps)"
                            isFilling -> "Filling..."
                            else -> "Auto-Fill / Agent"
                        },
                        leadingIcon = if (isAgentRunning) Icons.Outlined.Pause else Icons.Outlined.AutoFixHigh,
                        isLoading = isFilling,
                        onClick = {
                            if (isAgentRunning) {
                                stopAgentRequested.set(true)
                                isAgentRunning = false
                                return@PrimaryPillButton
                            }
                            if (job.url.isNotBlank()) {
                                stopAgentRequested.set(false)
                                isAgentRunning = true
                                agentStatus = "running"
                                agentStep = 0
                                agentStepLog = "Scanning full page HTML..."
                                scope.launch {
                                    val agent = SmartApplyAgent(aiRouter, json)
                                    val result = agent.run(
                                        controller = controller,
                                        job = job,
                                        profile = applicantProfile,
                                        resume = resumeProfileData,
                                        maxSteps = 25,
                                        onStep = { event ->
                                            agentStep = event.step
                                            agentMaxSteps = event.maxSteps
                                            agentStepLog = event.detail
                                            agentStatus = when {
                                                event.finished -> "done"
                                                event.error -> "error"
                                                else -> "running"
                                            }
                                            if (event.actionType == "fill" || event.actionType == "select_option") {
                                                filledFieldCount++
                                            }
                                            controller.ensureModalVisibleAndScrollSubmit()
                                        },
                                        shouldStop = { stopAgentRequested.get() },
                                        platform = portalPlatform
                                    )
                                    isAgentRunning = false
                                    agentStepLog = result.summary
                                    controller.ensureModalVisibleAndScrollSubmit()
                                    controller.hasVisibleSubmitButton { visible ->
                                        hasVisibleSubmit = visible
                                    }
                                    if (result.completed) {
                                        agentStatus = "done"
                                        isWebViewExpanded = true
                                    }
                                    onStatusMessage(result.summary)
                                }
                            } else {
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
                                                filledFieldCount = baseCount
                                                controller.ensureModalVisibleAndScrollSubmit()
                                                controller.hasVisibleSubmitButton { hasVisibleSubmit = it }
                                                onStatusMessage(
                                                    if (baseCount > 0) "Filled $baseCount field(s)."
                                                    else "No editable fields found — scroll to the form first."
                                                )
                                                return@launch
                                            }
                                            onBuildAutofill(listOf(structuredJson)).onSuccess { aiMap ->
                                                controller.autofill(aiMap) { aiCount ->
                                                    isFilling = false
                                                    val total = (baseCount + aiCount).coerceAtLeast(baseCount)
                                                    filledFieldCount = total
                                                    controller.ensureModalVisibleAndScrollSubmit()
                                                    controller.hasVisibleSubmitButton { hasVisibleSubmit = it }
                                                    if (total > 0) isWebViewExpanded = true
                                                    onStatusMessage(
                                                        if (total > 0) "Filled $total field(s)."
                                                        else "No matching fields found."
                                                    )
                                                }
                                            }.onFailure {
                                                isFilling = false
                                                filledFieldCount = baseCount
                                                controller.ensureModalVisibleAndScrollSubmit()
                                                controller.hasVisibleSubmitButton { hasVisibleSubmit = it }
                                                onStatusMessage(
                                                    if (baseCount > 0) "Filled $baseCount field(s) from profile."
                                                    else "No editable fields found."
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1.4f)
                    )
                    SecondaryPillButton(
                        text = "Next",
                        onClick = {
                            controller.clickNextStep { clicked ->
                                controller.ensureModalVisibleAndScrollSubmit()
                                onStatusMessage(
                                    if (clicked) "Moved to next step" else "No Next button found"
                                )
                            }
                        },
                        modifier = Modifier.weight(0.7f)
                    )
                    SecondaryPillButton(
                        text = "PDF",
                        leadingIcon = Icons.Outlined.Description,
                        onClick = {
                            customPdfLauncher.launch(arrayOf("application/pdf"))
                        },
                        modifier = Modifier.weight(0.7f)
                    )
                }

                if (!isWebViewExpanded && agentStepLog.isNotBlank() && agentStatus != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.tile)
                            .border(0.75.dp, colors.borderStrong, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAgentRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = colors.cta
                            )
                        }
                        Text(
                            text = agentStepLog,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (agentStatus == "error") colors.amber else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.cta,
                        trackColor = colors.tile
                    )
                }

                // Unclipped container prevents ColorOS/Chromium transparent modal compositor blanking
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(0.75.dp, colors.borderStrong)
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
                        val activePdfFile = customPdfFile ?: application?.tailoredPdfPath
                            ?.takeIf { it.isNotBlank() }
                            ?.let { File(it) }
                            ?.takeIf { it.exists() }
                        SmartApplyWebView(
                            url = currentUrl.ifBlank { job.url },
                            controller = controller,
                            tailoredPdfFile = activePdfFile,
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
                    val fromLabel = listOf(titleCasedName, userEmail)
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
                    } else if (bestContact != null && isRealNamedHuman(bestContact!!)) {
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
                                SecondaryPillButton(
                                    text = "Copy DM",
                                    leadingIcon = Icons.Outlined.Description,
                                    onClick = {
                                        val dmBody = EmailDraftBuilder.buildReferralEmail(
                                            company = contact.company.ifBlank { job.company },
                                            role = job.title,
                                            personName = contact.name,
                                            resume = resumeProfileData,
                                            fallbackName = titleCasedName
                                        ).second
                                        // Copy to clipboard is handled by host via onStatusMessage;
                                        // here we prefill the message field for easy copying.
                                        emailBody = dmBody
                                        selectedMode = 1
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        // Issue 1: No real named human contact — label honestly, offer actions.
                        val isReal = bestContact?.let { isRealNamedHuman(it) } ?: false
                        if (bestContact != null && !isReal && emailTo.isBlank()) {
                            // Don't show "No direct contact" if we already have a placeholder email set.
                        }
                        ArchitecturalCard(
                            containerColor = colors.amberTint,
                            borderColor = colors.amber.copy(alpha = 0.25f),
                            contentPadding = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No direct contact found yet",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.amber
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "No verified HR/recruiter contact for ${job.company.ifBlank { "this company" }}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2
                            )
                            // Issue 2: Company-domain suggestion labeled as unverified.
                            if (suggestedEmail != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Suggested (unverified): ${suggestedEmail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                SecondaryPillButton(
                                    text = "Use Suggested Email",
                                    onClick = { emailTo = suggestedEmail!! },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (isFindingSuggestedEmail) {
                                Spacer(Modifier.height(8.dp))
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 1.8.dp,
                                    color = colors.cta
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryPillButton(
                                    text = "Find HR Email",
                                    onClick = {
                                        scope.launch {
                                            searchedContactsOnce = false
                                            isFindingContact = true
                                            val result = runCatching { onFindContacts(job) }.getOrNull()
                                            bestContact = result?.candidates?.firstOrNull()
                                            if (emailTo.isBlank()) {
                                                val foundEmail = result?.candidates?.firstOrNull { it.email.contains("@") }?.email.orEmpty()
                                                if (foundEmail.isNotBlank()) {
                                                    emailTo = foundEmail
                                                }
                                            }
                                            isFindingContact = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SecondaryPillButton(
                                        text = "LinkedIn HR",
                                        leadingIcon = Icons.Outlined.OpenInNew,
                                        onClick = {
                                            val query = URLEncoder.encode(
                                                "${job.company.ifBlank { "" }} HR recruiter \"talent acquisition\"",
                                                java.nio.charset.StandardCharsets.UTF_8.name()
                                            )
                                            runCatching {
                                                context.startActivity(
                                                    Intent(
                                                        Intent.ACTION_VIEW,
                                                        Uri.parse("https://www.linkedin.com/search/results/people/?keywords=$query")
                                                    )
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryPillButton(
                                        text = "Copy DM",
                                        leadingIcon = Icons.Outlined.Description,
                                        onClick = {
                                            val dmBody = EmailDraftBuilder.buildReferralEmail(
                                                company = job.company,
                                                role = job.title,
                                                personName = "",
                                                resume = resumeProfileData,
                                                fallbackName = titleCasedName
                                            ).second
                                            emailBody = dmBody
                                            selectedMode = 1
                                        },
                                        modifier = Modifier.weight(1f)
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
                        label = { Text("Message (written as ${titleCasedName.ifBlank { "you" }})") },
                        minLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val pdfFile = customPdfFile ?: application?.tailoredPdfPath
                        ?.takeIf { it.isNotBlank() }
                        ?.let { File(it) }
                        ?.takeIf { it.exists() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pdfFile != null) {
                            StatusPill(
                                text = "Open ${application?.tailoredPdfFilename?.ifBlank { pdfFile.name } ?: pdfFile.name}",
                                leadingIcon = Icons.Outlined.Description,
                                containerColor = colors.emeraldTint,
                                contentColor = colors.emerald,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        PdfViewerHelper.openPdfInViewer(context, pdfFile)
                                            .onFailure { err -> onStatusMessage(err.message ?: "No PDF viewer found") }
                                    }
                            )
                        }
                        SecondaryPillButton(
                            text = if (pdfFile != null) "Change PDF" else "Attach PDF",
                            leadingIcon = Icons.Outlined.Description,
                            onClick = { customPdfLauncher.launch(arrayOf("application/pdf")) }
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

/**
 * Normalizes a display name to Title Case (e.g. "AKSHAT KUMAR" -> "Akshat Kumar").
 */
private fun String.toTitleCase(): String {
    if (isBlank()) return this
    return split(' ').joinToString(" ") { word ->
        if (word.isBlank()) word
        else word.substring(0, 1).uppercase(Locale.US) + word.substring(1).lowercase(Locale.US)
    }
}

/**
 * Returns true when [candidate] is a real named human worth labeling "BEST REFERRAL CONTACT":
 * HR / People Ops / Recruiter / Talent Acquisition / Hiring Manager / peer SWE.
 * Excludes generic placeholders like "Job Posting Contact", "Company Contact", "Team Member".
 */
private fun isRealNamedHuman(candidate: ReferralCandidate): Boolean {
    val name = candidate.name.trim()
    if (name.isBlank()) return false
    val lowerName = name.lowercase(Locale.US)
    if (lowerName in setOf("hiring contact", "unknown contact", "team member", "company contact")) {
        return false
    }
    val title = "${candidate.title} ${candidate.snippet}".lowercase(Locale.US)
    return title.contains("hr") ||
        title.contains("recruiter") ||
        title.contains("talent acquisition") ||
        title.contains("people ops") ||
        title.contains("people operations") ||
        title.contains("hiring manager") ||
        title.contains("engineer") ||
        title.contains("developer") ||
        title.contains("swe") ||
        title.contains("android")
}

/**
 * Bottom step / pause status pill for the autonomous Smart Apply agent.
 * Shows the current step of maxSteps plus a status chip (running / paused / done / error).
 */
@Composable
fun SmartApplyStepPill(
    step: Int,
    maxSteps: Int,
    status: String?,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = JobPilotTheme.colors
    val (chipText, chipColor, chipTextColor) = when (status) {
        "running" -> Triple("Running", colors.cta, colors.ctaText)
        "paused" -> Triple("Paused", colors.amberTint, colors.amber)
        "done" -> Triple("Done", colors.emeraldTint, colors.emerald)
        "error" -> Triple("Error", colors.tile, colors.textPrimary)
        else -> Triple("Idle", colors.tile, colors.textSecondary)
    }
    ArchitecturalCard(
        modifier = modifier,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = null,
                tint = colors.ctaText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Smart Apply agent: $step / $maxSteps",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary
            )
            Spacer(Modifier.weight(1f))
            StatusPill(
                text = chipText,
                containerColor = chipColor,
                contentColor = chipTextColor
            )
        }
    }
}
