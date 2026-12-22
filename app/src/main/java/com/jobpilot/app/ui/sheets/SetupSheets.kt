package com.jobpilot.app.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jobpilot.app.automation.GeminiClient
import com.jobpilot.app.automation.GeminiModelInfo
import com.jobpilot.app.data.db.ChatMessageEntity
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SectionHeaderLabel
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApiKeysSheet(
    keyVaultStatus: KeyVaultStatus,
    currentGeminiModel: String,
    onDismiss: () -> Unit,
    onSaveKeys: (geminiKey: String, serperKey: String, apolloKey: String, geminiModel: String) -> Unit,
    onTestGeminiKey: suspend (geminiKeyOverride: String, model: String) -> Result<String>,
    onFetchLiveModels: suspend (geminiKeyOverride: String) -> Result<List<GeminiModelInfo>>,
    onClearKeys: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var geminiInput by remember { mutableStateOf("") }
    var serperInput by remember { mutableStateOf("") }
    var apolloInput by remember { mutableStateOf("") }
    var selectedModel by remember(currentGeminiModel) {
        mutableStateOf(currentGeminiModel.ifBlank { GeminiClient.DEFAULT_MODEL })
    }
    var isTesting by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf<String?>(null) }
    var testSuccess by remember { mutableStateOf<Boolean?>(null) }
    var isFetchingModels by remember { mutableStateOf(false) }
    var liveModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var fetchModelsError by remember { mutableStateOf<String?>(null) }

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
                text = "BYO API Keys & Model",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeaderLabel("Gemini Model")
                Text(
                    text = if (isFetchingModels) "Fetching..." else "Fetch Live Models",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.clickable(
                        enabled = !isFetchingModels && (geminiInput.isNotBlank() || keyVaultStatus.hasGeminiKey)
                    ) {
                        isFetchingModels = true
                        fetchModelsError = null
                        scope.launch {
                            onFetchLiveModels(geminiInput.trim())
                                .onSuccess { models ->
                                    liveModels = models.map { it.id }
                                    if (liveModels.isNotEmpty() && selectedModel !in liveModels) {
                                        selectedModel = liveModels.first()
                                    }
                                }
                                .onFailure { err ->
                                    fetchModelsError = err.message ?: "Could not fetch live models"
                                }
                            isFetchingModels = false
                        }
                    }
                )
            }
            if (!fetchModelsError.isNullOrBlank()) {
                Text(
                    text = fetchModelsError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.amber
                )
            }
            val displayedModels = if (liveModels.isNotEmpty()) liveModels else GeminiClient.SUPPORTED_MODELS
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                displayedModels.forEach { model ->
                    val active = selectedModel == model
                    StatusPill(
                        text = model,
                        containerColor = if (active) colors.cta else colors.tile,
                        contentColor = if (active) colors.ctaText else colors.textPrimary,
                        modifier = Modifier.clickable { selectedModel = model }
                    )
                }
            }
            OutlinedTextField(
                value = selectedModel,
                onValueChange = { selectedModel = it.trim() },
                label = { Text("Custom model ID (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SecondaryPillButton(
                text = if (isTesting) "Testing Gemini..." else "Test Gemini Key",
                leadingIcon = Icons.Outlined.CheckCircle,
                enabled = !isTesting && (geminiInput.isNotBlank() || keyVaultStatus.hasGeminiKey),
                onClick = {
                    isTesting = true
                    testMessage = null
                    testSuccess = null
                    scope.launch {
                        onTestGeminiKey(geminiInput.trim(), selectedModel.trim().ifBlank { GeminiClient.DEFAULT_MODEL })
                            .onSuccess { msg ->
                                testSuccess = true
                                testMessage = msg
                            }
                            .onFailure { err ->
                                testSuccess = false
                                testMessage = err.message ?: "Connection failed"
                            }
                        isTesting = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (!testMessage.isNullOrBlank()) {
                ArchitecturalCard(
                    containerColor = if (testSuccess == true) colors.emeraldTint else colors.dangerTint,
                    borderColor = if (testSuccess == true) colors.emerald.copy(alpha = 0.25f) else colors.danger.copy(alpha = 0.25f),
                    contentPadding = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = testMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (testSuccess == true) colors.emerald else colors.danger
                    )
                }
            }

            OutlinedTextField(
                value = serperInput,
                onValueChange = { serperInput = it },
                label = {
                    Text(
                        if (keyVaultStatus.hasSerperKey) "Serper API Key (Active — leave blank to keep)"
                        else "Serper API Key (Optional — dorks & LinkedIn finder)"
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = apolloInput,
                onValueChange = { apolloInput = it },
                label = {
                    Text(
                        if (keyVaultStatus.hasApolloKey) "Apollo.io API Key (Active — leave blank to keep)"
                        else "Apollo.io API Key (Optional — referral contacts)"
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            PrimaryPillButton(
                text = "Save Keys & Model",
                leadingIcon = Icons.Outlined.Key,
                onClick = {
                    onSaveKeys(
                        geminiInput.trim(),
                        serperInput.trim(),
                        apolloInput.trim(),
                        selectedModel.trim().ifBlank { GeminiClient.DEFAULT_MODEL }
                    )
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

data class JobFilterState(
    val selectedDomains: Set<String> = emptySet(),      // empty = All
    val selectedSeniorities: Set<String> = emptySet(),  // empty = All (multi-select: Internship, Fresher, Full-Time)
    val source: String = "All",
    val sortBy: String = "Best Match"
) {
    fun activeCount(): Int =
        selectedDomains.size +
            selectedSeniorities.size +
            (if (source != "All") 1 else 0) +
            (if (sortBy != "Best Match") 1 else 0)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    settings: UserSettings,
    filterState: JobFilterState,
    onDismiss: () -> Unit,
    onApply: (
        preferredLocations: String,
        includeRemote: Boolean,
        expandNearby: Boolean,
        minMatchScore: Int,
        newFilterState: JobFilterState
    ) -> Unit
) {
    val colors = JobPilotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var locationsInput by remember(settings.preferredLocations) { mutableStateOf(settings.preferredLocations) }
    var includeRemote by remember(settings.includeRemote) { mutableStateOf(settings.includeRemote) }
    var expandNearby by remember(settings.expandNearbyCities) { mutableStateOf(settings.expandNearbyCities) }
    var minScore by remember(settings.minMatchScore) { mutableFloatStateOf(settings.minMatchScore.toFloat()) }

    var selectedDomains by remember(filterState.selectedDomains) { mutableStateOf(filterState.selectedDomains) }
    var selectedSeniorities by remember(filterState.selectedSeniorities) { mutableStateOf(filterState.selectedSeniorities) }
    var source by remember(filterState.source) { mutableStateOf(filterState.source) }
    var sortBy by remember(filterState.sortBy) { mutableStateOf(filterState.sortBy) }

    val quickCities = listOf("Bangalore", "Delhi", "Hyderabad", "Mumbai", "Pune", "Chennai", "Kolkata", "Chandigarh")
    val domains = listOf("AI / ML", "Android", "Backend", "Full-Stack", "Data", "DevOps")
    val seniorities = listOf("Internship", "Fresher", "Full-Time")
    val sources = listOf("All", "LinkedIn", "Internshala", "Instahyre", "Wellfound", "YC", "Naukri", "Unstop", "ATS", "Remote")
    val sorts = listOf("Best Match", "Newest", "Verified First")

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
                Text(
                    text = "Filter & Sort Radar",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "Reset All",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.clickable {
                        selectedDomains = emptySet()
                        selectedSeniorities = emptySet()
                        source = "All"
                        sortBy = "Best Match"
                        minScore = 0f
                        includeRemote = true
                        expandNearby = true
                    }
                )
            }

            ArchitecturalCard(contentPadding = 16.dp) {
                SectionHeaderLabel("Sort By")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sorts.forEach { option ->
                        val active = sortBy == option
                        StatusPill(
                            text = option,
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable { sortBy = option }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                SectionHeaderLabel("Domain (multi-select)")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val allDomainsActive = selectedDomains.isEmpty()
                    StatusPill(
                        text = "All",
                        containerColor = if (allDomainsActive) colors.cta else colors.tile,
                        contentColor = if (allDomainsActive) colors.ctaText else colors.textPrimary,
                        modifier = Modifier.clickable { selectedDomains = emptySet() }
                    )
                    domains.forEach { option ->
                        val active = option in selectedDomains
                        StatusPill(
                            text = option,
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable {
                                selectedDomains = if (active) selectedDomains - option else selectedDomains + option
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                SectionHeaderLabel("Type / Seniority (multi-select)")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val allSenActive = selectedSeniorities.isEmpty()
                    StatusPill(
                        text = "All",
                        containerColor = if (allSenActive) colors.cta else colors.tile,
                        contentColor = if (allSenActive) colors.ctaText else colors.textPrimary,
                        modifier = Modifier.clickable { selectedSeniorities = emptySet() }
                    )
                    seniorities.forEach { option ->
                        val active = option in selectedSeniorities
                        StatusPill(
                            text = option,
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable {
                                selectedSeniorities = if (active) selectedSeniorities - option else selectedSeniorities + option
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                SectionHeaderLabel("Source")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sources.forEach { option ->
                        val active = source == option
                        StatusPill(
                            text = option,
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable { source = option }
                        )
                    }
                }
            }

            ArchitecturalCard(contentPadding = 16.dp) {
                OutlinedTextField(
                    value = locationsInput,
                    onValueChange = { locationsInput = it },
                    label = { Text("Preferred cities (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickCities.forEach { city ->
                        val active = locationsInput.contains(city, ignoreCase = true)
                        StatusPill(
                            text = if (active) city else "+ $city",
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable {
                                val current = LocationClusterHelper.parseLocationList(locationsInput).toMutableList()
                                val matchIdx = current.indexOfFirst { it.equals(city, ignoreCase = true) }
                                if (matchIdx >= 0) current.removeAt(matchIdx) else current.add(city)
                                locationsInput = current.joinToString(", ")
                            }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Include Remote roles", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Switch(
                        checked = includeRemote,
                        onCheckedChange = { includeRemote = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.ctaText,
                            checkedTrackColor = colors.cta
                        )
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Expand nearby cities", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        val hint = remember(locationsInput) { LocationClusterHelper.formatExpandedHint(locationsInput) }
                        if (hint.isNotBlank()) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    Switch(
                        checked = expandNearby,
                        onCheckedChange = { expandNearby = it },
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
                onClick = {
                    onApply(
                        locationsInput.trim(),
                        includeRemote,
                        expandNearby,
                        minScore.roundToInt(),
                        JobFilterState(
                            selectedDomains = selectedDomains,
                            selectedSeniorities = selectedSeniorities,
                            source = source,
                            sortBy = sortBy
                        )
                    )
                },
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
