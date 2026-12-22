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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartApplySheet(
    job: JobEntity,
    onDismiss: () -> Unit,
    onBuildAutofill: suspend (List<String>) -> Result<Map<String, String>>,
    onStatusMessage: (String) -> Unit
) {
    val colors = JobPilotTheme.colors
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val controller = remember { SmartApplyController() }

    var progress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(job.url) }
    var detectedFields by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFilling by remember { mutableStateOf(false) }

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
            Column {
                Text(
                    text = "Smart Apply",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = currentUrl.ifBlank { "No URL attached to this role" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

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
                            text = "This role does not have an application URL yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                } else {
                    SmartApplyWebView(
                        url = job.url,
                        controller = controller,
                        onProgressChange = { progress = it },
                        onUrlChange = { currentUrl = it },
                        showManualSubmitNotice = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
