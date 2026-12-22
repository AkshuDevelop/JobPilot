package com.jobpilot.app.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jobpilot.app.data.db.ChatMessageEntity
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeysSheet(
    keyVaultStatus: KeyVaultStatus,
    onDismiss: () -> Unit,
    onSaveKeys: (geminiKey: String, serperKey: String) -> Unit,
    onClearKeys: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var geminiInput by remember { mutableStateOf("") }
    var serperInput by remember { mutableStateOf("") }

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
            Text(
                text = "BYO API Keys",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Text(
                text = "Keys are encrypted locally with Android Keystore (AES-256). Nothing is bundled or sent to any third-party server.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            OutlinedTextField(
                value = geminiInput,
                onValueChange = { geminiInput = it },
                label = {
                    Text(
                        if (keyVaultStatus.hasGeminiKey) "Gemini API Key (Active — leave blank to keep)"
                        else "Gemini API Key (AI Studio)"
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = serperInput,
                onValueChange = { serperInput = it },
                label = {
                    Text(
                        if (keyVaultStatus.hasSerperKey) "Serper API Key (Active — leave blank to keep)"
                        else "Serper API Key (Optional)"
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            PrimaryPillButton(
                text = "Save Keys",
                leadingIcon = Icons.Outlined.Key,
                onClick = {
                    onSaveKeys(geminiInput.trim(), serperInput.trim())
                },
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryPillButton(
                text = "Clear Stored Keys",
                leadingIcon = Icons.Outlined.DeleteOutline,
                onClick = onClearKeys,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastePostSheet(
    isParsing: Boolean,
    onDismiss: () -> Unit,
    onParseAndSave: (rawText: String, tailorNow: Boolean) -> Unit
) {
    val colors = JobPilotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rawText by remember { mutableStateOf("") }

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
            Text(
                text = "Paste LinkedIn / X Post",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Text(
                text = "Drop any hiring post, Google Form link, or job description. JobPilot extracts the role, company, email, and link locally.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = { Text("Paste post or JD text") },
                minLines = 7,
                modifier = Modifier.fillMaxWidth()
            )

            PrimaryPillButton(
                text = "Save & Tailor PDF",
                leadingIcon = Icons.Outlined.AutoAwesome,
                enabled = rawText.isNotBlank(),
                isLoading = isParsing,
                onClick = { onParseAndSave(rawText.trim(), true) },
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryPillButton(
                text = "Save to Radar Only",
                enabled = rawText.isNotBlank() && !isParsing,
                onClick = { onParseAndSave(rawText.trim(), false) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onApply: (remoteOnly: Boolean, ncrOnly: Boolean, minMatchScore: Int) -> Unit
) {
    val colors = JobPilotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var remoteOnly by remember(settings.remoteOnly) { mutableStateOf(settings.remoteOnly) }
    var ncrOnly by remember(settings.ncrOnly) { mutableStateOf(settings.ncrOnly) }
    var minScore by remember(settings.minMatchScore) { mutableFloatStateOf(settings.minMatchScore.toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Filter Radar",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            ArchitecturalCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Remote roles only", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Switch(
                        checked = remoteOnly,
                        onCheckedChange = { remoteOnly = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.ctaText,
                            checkedTrackColor = colors.cta
                        )
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Delhi NCR only", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Switch(
                        checked = ncrOnly,
                        onCheckedChange = { ncrOnly = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.ctaText,
                            checkedTrackColor = colors.cta
                        )
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Minimum match score", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text("${minScore.roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                }
                Slider(
                    value = minScore,
                    onValueChange = { minScore = it },
                    valueRange = 0f..90f,
                    steps = 8
                )
            }

            PrimaryPillButton(
                text = "Apply Filters",
                onClick = { onApply(remoteOnly, ncrOnly, minScore.roundToInt()) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHistorySheet(
    messages: List<ChatMessageEntity>,
    onDismiss: () -> Unit,
    onClearHistory: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Assistant History",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                if (messages.isNotEmpty()) {
                    SecondaryPillButton(
                        text = "Clear",
                        onClick = onClearHistory
                    )
                }
            }

            if (messages.isEmpty()) {
                ArchitecturalCard(contentPadding = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No messages yet. Ask JobPilot a question using the composer bar on Home.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isUser = msg.role.equals("USER", ignoreCase = true)
                        ArchitecturalCard(
                            containerColor = if (isUser) colors.cta else colors.card,
                            borderColor = if (isUser) colors.cta else colors.borderHairline,
                            cornerRadius = 18.dp,
                            contentPadding = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isUser) "You" else "JobPilot",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) colors.ctaText.copy(alpha = 0.65f) else colors.textMuted
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) colors.ctaText else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
