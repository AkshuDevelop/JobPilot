package com.jobpilot.app.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jobpilot.app.automation.SmartApplyController
import com.jobpilot.app.automation.SmartApplyWebView
import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartApplySheet(
    job: JobEntity,
    existingApplication: ApplicationEntity?,
    isSendingEmail: Boolean,
    onDismiss: () -> Unit,
    onEnsureTailored: suspend (JobEntity) -> Result<ApplicationEntity>,
    onBuildAutofill: suspend (List<String>) -> Result<Map<String, String>>,
    onSendViaGmailApi: (ApplicationEntity) -> Unit,
    onOpenInGmailApp: (to: String, subject: String, body: String, pdfFile: File?) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val colors = JobPilotTheme.colors
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val controller = remember { SmartApplyController() }

    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Fill Form, 1 = Send Email
    var progress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(job.url) }
    var detectedFields by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFilling by remember { mutableStateOf(false) }

    var application by remember(job.id, existingApplication?.id) { mutableStateOf(existingApplication) }
    var isAutoTailoring by remember(job.id) { mutableStateOf(false) }
    var tailorError by remember(job.id) { mutableStateOf<String?>(null) }

    var emailTo by remember(job.id) { mutableStateOf(existingApplication?.emailTo?.ifBlank { job.contactEmail } ?: job.contactEmail) }
    var emailSubject by remember(job.id) { mutableStateOf(existingApplication?.emailSubject.orEmpty()) }
    var emailBody by remember(job.id) { mutableStateOf(existingApplication?.emailBody.orEmpty()) }

    LaunchedEffect(job.id) {
        val currentHasPdf = existingApplication?.tailoredPdfPath?.let { it.isNotBlank() && File(it).exists() } == true
        if (!currentHasPdf) {
            isAutoTailoring = true
            tailorError = null
            onEnsureTailored(job)
                .onSuccess { app ->
                    application = app
                    if (emailTo.isBlank()) emailTo = app.emailTo.ifBlank { job.contactEmail }
                    if (emailSubject.isBlank()) emailSubject = app.emailSubject
                    if (emailBody.isBlank()) emailBody = app.emailBody
                }
                .onFailure { err ->
                    tailorError = err.message ?: "Could not auto-tailor resume"
                }
            isAutoTailoring = false
        }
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
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                val pdfName = application?.tailoredPdfFilename.orEmpty()
                if (pdfName.isNotBlank()) {
                    StatusPill(
                        text = pdfName,
                        leadingIcon = Icons.Outlined.Description,
                        containerColor = colors.emeraldTint,
                        contentColor = colors.emerald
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
                            text = "Auto-tailoring your 1-page ATS PDF & human email draft...",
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
                        text = "Auto-tailor skipped: $tailorError",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.amber
                    )
                }
            }

            SegmentedPillControl(
                options = listOf("Fill Form", "Send Email"),
                selectedIndex = selectedMode,
                onSelect = { selectedMode = it }
            )

            if (selectedMode == 0) {
                // Explicit human-in-the-loop safety banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.amberTint)
                        .border(0.75.dp, colors.amber.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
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
                        text = if (detectedFields.isEmpty()) "Scan Fields" else "Scan (${detectedFields.size})",
                        leadingIcon = Icons.Outlined.Search,
                        onClick = {
                            controller.scanFields { fields ->
                                detectedFields = fields
                                onStatusMessage("Detected ${fields.size} form field(s)")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryPillButton(
                        text = "Auto-Fill with AI",
                        leadingIcon = Icons.Outlined.AutoFixHigh,
                        isLoading = isFilling,
                        onClick = {
                            isFilling = true
                            controller.scanFields { fields ->
                                detectedFields = fields
                                scope.launch {
                                    val res = onBuildAutofill(fields)
                                    res.onSuccess { values ->
                                        controller.autofill(values) { count ->
                                            isFilling = false
                                            onStatusMessage("Filled $count field(s). Please review before submitting.")
                                        }
                                    }.onFailure { err ->
                                        isFilling = false
                                        onStatusMessage(err.message ?: "Could not auto-fill form")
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
                                .fillMaxWidth()
                                .height(220.dp)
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
                        SmartApplyWebView(
                            url = currentUrl.ifBlank { job.url },
                            controller = controller,
                            onProgressChange = { progress = it },
                            onUrlChange = { currentUrl = it },
                            showManualSubmitNotice = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                // Human-sounding cold email mode with both Gmail API and Gmail App fallback
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                        label = { Text("Message (written in your voice)") },
                        minLines = 7,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val pdfFile = application?.tailoredPdfPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                    if (pdfFile != null) {
                        StatusPill(
                            text = "Attaching ${application?.tailoredPdfFilename?.ifBlank { pdfFile.name } ?: pdfFile.name}",
                            leadingIcon = Icons.Outlined.Description,
                            containerColor = colors.emeraldTint,
                            contentColor = colors.emerald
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
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
