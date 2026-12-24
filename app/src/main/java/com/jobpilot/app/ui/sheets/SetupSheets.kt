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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jobpilot.app.automation.AiModelInfo
import com.jobpilot.app.automation.GeminiClient
import com.jobpilot.app.data.db.ChatMessageEntity
import com.jobpilot.app.data.model.AiProviderType
import com.jobpilot.app.data.model.FilterCatalog
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.ui.components.ArchitecturalCard
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.SectionHeaderLabel
import com.jobpilot.app.ui.components.SegmentedPillControl
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApiKeysSheet(
    keyVaultStatus: KeyVaultStatus,
    currentPrimaryProvider: AiProviderType,
    currentNvidiaModel: String,
    currentGeminiModel: String,
    currentAutoFallback: Boolean,
    onDismiss: () -> Unit,
    onSaveKeys: (
        primaryProvider: AiProviderType,
        nvidiaKey: String,
        nvidiaModel: String,
        geminiKey: String,
        geminiModel: String,
        autoFallback: Boolean,
        serperKey: String,
        apolloKey: String,
        hunterKey: String
    ) -> Unit,
    onTestProviderKey: suspend (
        provider: AiProviderType,
        keyOverride: String,
        model: String
    ) -> Result<String>,
    onFetchLiveModels: suspend (
        provider: AiProviderType,
        keyOverride: String
    ) -> Result<List<AiModelInfo>>,
    onClearKeys: () -> Unit
) {
    val colors = JobPilotTheme.colors
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val providers = listOf(AiProviderType.NVIDIA_NIM, AiProviderType.GEMINI)
    var selectedProvider by remember(currentPrimaryProvider) { mutableStateOf(currentPrimaryProvider) }
    var autoFallback by remember(currentAutoFallback) { mutableStateOf(currentAutoFallback) }

    var nvidiaInput by remember { mutableStateOf("") }
    var geminiInput by remember { mutableStateOf("") }
    var serperInput by remember { mutableStateOf("") }
    var apolloInput by remember { mutableStateOf("") }
    var hunterInput by remember { mutableStateOf("") }

    var nvidiaModel by remember(currentNvidiaModel) {
        mutableStateOf(currentNvidiaModel.ifBlank { "nvidia/llama-3.3-nemotron-super-49b-v1.5" })
    }
    var geminiModel by remember(currentGeminiModel) {
        mutableStateOf(currentGeminiModel.ifBlank { GeminiClient.DEFAULT_MODEL })
    }

    var modelSearch by remember { mutableStateOf("") }
    var isFetchingModels by remember { mutableStateOf(false) }
    var fetchedModels by remember { mutableStateOf<Map<AiProviderType, List<AiModelInfo>>>(emptyMap()) }
    var fetchError by remember { mutableStateOf<String?>(null) }

    var isTesting by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf<String?>(null) }
    var testSuccess by remember { mutableStateOf<Boolean?>(null) }

    val activeModel = if (selectedProvider == AiProviderType.NVIDIA_NIM) nvidiaModel else geminiModel
    val activeKeyOverride = if (selectedProvider == AiProviderType.NVIDIA_NIM) nvidiaInput.trim() else geminiInput.trim()
    val hasActiveKey = when (selectedProvider) {
        AiProviderType.NVIDIA_NIM -> nvidiaInput.isNotBlank() || keyVaultStatus.hasNvidiaKey
        AiProviderType.GEMINI -> geminiInput.isNotBlank() || keyVaultStatus.hasGeminiKey
    }

    val rawModelsList = fetchedModels[selectedProvider] ?: if (selectedProvider == AiProviderType.NVIDIA_NIM) {
        listOf(
            AiModelInfo("nvidia/llama-3.3-nemotron-super-49b-v1.5", "Nemotron Super 49B v1.5", isRecommended = true),
            AiModelInfo("nvidia/llama-3.1-nemotron-ultra-253b-v1", "Nemotron Ultra 253B", isRecommended = true),
            AiModelInfo("meta/llama-3.3-70b-instruct", "Llama 3.3 70B Instruct")
        )
    } else {
        GeminiClient.SUPPORTED_MODELS.map { AiModelInfo(it, it, isRecommended = it == GeminiClient.DEFAULT_MODEL) }
    }

    val displayedModels = remember(rawModelsList, modelSearch) {
        if (modelSearch.isBlank()) rawModelsList
        else rawModelsList.filter {
            it.id.contains(modelSearch, ignoreCase = true) ||
                it.displayName.contains(modelSearch, ignoreCase = true)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "AI Providers & BYO Keys",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Text(
                text = "Keys are encrypted locally with Android Keystore (AES-256). Nothing is hardcoded or sent to any third-party server.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            SectionHeaderLabel("Primary AI Provider")
            SegmentedPillControl(
                options = listOf("NVIDIA NIM", "Google Gemini"),
                selectedIndex = providers.indexOf(selectedProvider).coerceAtLeast(0),
                onSelect = {
                    selectedProvider = providers[it]
                    modelSearch = ""
                    fetchError = null
                    testMessage = null
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Auto-Fallback", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text(
                        text = "Fall back to the other configured provider on error or rate limit",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                Switch(
                    checked = autoFallback,
                    onCheckedChange = { autoFallback = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.ctaText,
                        checkedTrackColor = colors.cta
                    )
                )
            }

            if (selectedProvider == AiProviderType.NVIDIA_NIM) {
                OutlinedTextField(
                    value = nvidiaInput,
                    onValueChange = { nvidiaInput = it },
                    label = {
                        Text(
                            if (keyVaultStatus.hasNvidiaKey) "NVIDIA API Key (Active — leave blank to keep)"
                            else "NVIDIA API Key (integrate.api.nvidia.com)"
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeaderLabel("${selectedProvider.label} Models")
                Text(
                    text = if (isFetchingModels) "Fetching..." else "Fetch Live Models",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasActiveKey) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.clickable(enabled = !isFetchingModels && hasActiveKey) {
                        isFetchingModels = true
                        fetchError = null
                        scope.launch {
                            onFetchLiveModels(selectedProvider, activeKeyOverride)
                                .onSuccess { list ->
                                    fetchedModels = fetchedModels + (selectedProvider to list)
                                    if (list.isNotEmpty() && list.none { it.id == activeModel }) {
                                        val firstId = list.first().id
                                        if (selectedProvider == AiProviderType.NVIDIA_NIM) nvidiaModel = firstId
                                        else geminiModel = firstId
                                    }
                                }
                                .onFailure { err ->
                                    fetchError = err.message ?: "Could not fetch live models"
                                }
                            isFetchingModels = false
                        }
                    }
                )
            }

            OutlinedTextField(
                value = modelSearch,
                onValueChange = { modelSearch = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                label = { Text("Search models...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!fetchError.isNullOrBlank()) {
                Text(text = fetchError!!, style = MaterialTheme.typography.bodySmall, color = colors.amber)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayedModels.take(18).forEach { model ->
                    val active = activeModel == model.id
                    val label = if (model.isRecommended) "★ ${model.displayName}" else model.displayName
                    StatusPill(
                        text = label,
                        containerColor = if (active) colors.cta else colors.tile,
                        contentColor = if (active) colors.ctaText else colors.textPrimary,
                        modifier = Modifier.clickable {
                            if (selectedProvider == AiProviderType.NVIDIA_NIM) nvidiaModel = model.id
                            else geminiModel = model.id
                        }
                    )
                }
            }

            OutlinedTextField(
                value = activeModel,
                onValueChange = { raw ->
                    val trimmed = raw.trim()
                    if (selectedProvider == AiProviderType.NVIDIA_NIM) nvidiaModel = trimmed
                    else geminiModel = trimmed
                },
                label = { Text("Selected / custom model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SecondaryPillButton(
                text = if (isTesting) "Testing ${selectedProvider.label}..." else "Test Active Key",
                leadingIcon = Icons.Outlined.CheckCircle,
                enabled = !isTesting && hasActiveKey,
                onClick = {
                    isTesting = true
                    testMessage = null
                    testSuccess = null
                    scope.launch {
                        onTestProviderKey(selectedProvider, activeKeyOverride, activeModel)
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

            SectionHeaderLabel("Optional Search & Referral Keys")
            OutlinedTextField(
                value = serperInput,
                onValueChange = { serperInput = it },
                label = {
                    Text(
                        if (keyVaultStatus.hasSerperKey) "Serper API Key (Active — leave blank to keep)"
                        else "Serper API Key (dorks & LinkedIn finder)"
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
                        else "Apollo.io API Key (referral contacts)"
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = hunterInput,
                onValueChange = { hunterInput = it },
                label = {
                    Text(
                        if (keyVaultStatus.hasHunterKey) "Hunter.io API Key (Active — leave blank to keep)"
                        else "Hunter.io API Key (verified referral emails)"
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            PrimaryPillButton(
                text = "Save Keys & Provider",
                leadingIcon = Icons.Outlined.Key,
                onClick = {
                    onSaveKeys(
                        selectedProvider,
                        nvidiaInput.trim(),
                        nvidiaModel.trim(),
                        geminiInput.trim(),
                        geminiModel.trim().ifBlank { GeminiClient.DEFAULT_MODEL },
                        autoFallback,
                        serperInput.trim(),
                        apolloInput.trim(),
                        hunterInput.trim()
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryPillButton(
                text = "Clear All Stored Keys",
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
                .padding(horizontal = 16.dp)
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
    val selectedDomains: Set<String> = emptySet(),
    val selectedJobTypes: Set<String> = emptySet(),
    val selectedSeniorities: Set<String> = emptySet(),
    val source: String = "All",
    val sortBy: String = "Best Match"
) {
    fun activeCount(): Int =
        selectedDomains.size +
            selectedJobTypes.size +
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
        country: String,
        preferredLocations: String,
        includeRemote: Boolean,
        expandNearby: Boolean,
        paidOnly: Boolean,
        minStipendMonthlyInr: Int,
        customDomains: Set<String>,
        enabledSources: Set<String>,
        newFilterState: JobFilterState
    ) -> Unit
) {
    val colors = JobPilotTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var country by remember(settings.country) { mutableStateOf(settings.country.ifBlank { "India" }) }
    var locationsInput by remember(settings.preferredLocations) { mutableStateOf(settings.preferredLocations) }
    var includeRemote by remember(settings.includeRemote) { mutableStateOf(settings.includeRemote) }
    var expandNearby by remember(settings.expandNearbyCities) { mutableStateOf(settings.expandNearbyCities) }

    var selectedDomains by remember(filterState.selectedDomains) { mutableStateOf(filterState.selectedDomains) }
    var customDomains by remember(settings.customDomains) { mutableStateOf(settings.customDomains) }
    var customDomainInput by remember { mutableStateOf("") }
    var domainSearch by remember { mutableStateOf("") }

    var selectedJobTypes by remember(filterState.selectedJobTypes) { mutableStateOf(filterState.selectedJobTypes) }
    var selectedSeniorities by remember(filterState.selectedSeniorities) { mutableStateOf(filterState.selectedSeniorities) }
    var paidOnly by remember(settings.paidOnly) { mutableStateOf(settings.paidOnly) }
    var minStipendInput by remember(settings.minStipendMonthlyInr) { mutableStateOf(settings.minStipendMonthlyInr) }
    var enabledSources by remember(settings.enabledSources) { mutableStateOf(settings.enabledSources) }
    var sortBy by remember(filterState.sortBy) { mutableStateOf(filterState.sortBy) }

    val quickCountries = listOf("India", "Global", "US", "UK", "Remote")
    val quickCities = listOf("Bangalore", "Delhi", "Gurgaon", "Noida", "Hyderabad", "Mumbai", "Pune", "Chennai")
    val sorts = listOf("Best Match", "Newest", "Verified First")

    val filteredTechDomains = remember(domainSearch) {
        if (domainSearch.isBlank()) FilterCatalog.TECH_DOMAINS
        else FilterCatalog.TECH_DOMAINS.filter { it.contains(domainSearch, ignoreCase = true) }
    }
    val filteredBusinessDomains = remember(domainSearch) {
        if (domainSearch.isBlank()) FilterCatalog.BUSINESS_DOMAINS
        else FilterCatalog.BUSINESS_DOMAINS.filter { it.contains(domainSearch, ignoreCase = true) }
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Filters & Sources",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "Reset All",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.clickable {
                        country = "India"
                        includeRemote = true
                        expandNearby = true
                        selectedDomains = emptySet()
                        selectedJobTypes = emptySet()
                        selectedSeniorities = emptySet()
                        enabledSources = FilterCatalog.ALL_SOURCE_IDS
                        sortBy = "Best Match"
                    }
                )
            }

            // Sort
            ArchitecturalCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionHeaderLabel("Sort By")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
            }

            // Location
            ArchitecturalCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionHeaderLabel("Location")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickCountries.forEach { option ->
                        val active = country.equals(option, ignoreCase = true)
                        StatusPill(
                            text = option,
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable { country = option }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = locationsInput,
                    onValueChange = { locationsInput = it },
                    label = { Text("Preferred cities (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Text(
                        text = "Include Remote (eligible in $country)",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = includeRemote,
                        onCheckedChange = { includeRemote = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.ctaText,
                            checkedTrackColor = colors.cta
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Expand nearby cities", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        val hint = remember(locationsInput) { LocationClusterHelper.formatExpandedHint(locationsInput) }
                        if (hint.isNotBlank()) {
                            Text(text = hint, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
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
            }

            // Job Type & Seniority (separate multi-select!)
            ArchitecturalCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionHeaderLabel("Job Type (multi-select)")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterCatalog.JOB_TYPES.forEach { option ->
                        val active = option in selectedJobTypes
                        StatusPill(
                            text = option,
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable {
                                selectedJobTypes = if (active) selectedJobTypes - option else selectedJobTypes + option
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                SectionHeaderLabel("Seniority (multi-select)")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterCatalog.SENIORITY_LEVELS.forEach { option ->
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
            }

            // Compensation (Paid / Unpaid + Stipend floor)
            ArchitecturalCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionHeaderLabel("Compensation")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Paid Only (hide unpaid / performance-only roles)",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Switch(
                        checked = paidOnly,
                        onCheckedChange = { paidOnly = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.ctaText,
                            checkedTrackColor = colors.cta
                        )
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = minStipendInput.toString(),
                        onValueChange = {
                            minStipendInput = it.toIntOrNull() ?: 0
                        },
                        label = { Text("Minimum Monthly Stipend (₹)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "0 = no floor",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                val hint = when {
                    !paidOnly -> "All roles including unpaid will be shown."
                    minStipendInput > 0 -> "Only paid roles with stipend >= ₹$minStipendInput/month will be shown."
                    else -> "Only paid roles will be shown; unpaid / performance-only roles are hidden."
                }
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }

            // Domains (searchable + custom)
            ArchitecturalCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionHeaderLabel("Domains")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = domainSearch,
                    onValueChange = { domainSearch = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    label = { Text("Search domains...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (filteredTechDomains.isNotEmpty()) {
                    Text("Tech & Design", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredTechDomains.forEach { option ->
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
                }
                if (filteredBusinessDomains.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Business & Creative", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredBusinessDomains.forEach { option ->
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
                }
                if (customDomains.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Custom", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        customDomains.forEach { option ->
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
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDomainInput,
                        onValueChange = { customDomainInput = it },
                        label = { Text("+ Add custom domain") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryPillButton(
                        text = "Add",
                        enabled = customDomainInput.isNotBlank(),
                        onClick = {
                            val clean = customDomainInput.trim()
                            customDomains = customDomains + clean
                            selectedDomains = selectedDomains + clean
                            customDomainInput = ""
                        }
                    )
                }
            }

            // Honest Sources
            ArchitecturalCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                SectionHeaderLabel("Sources")
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterCatalog.ALL_SOURCES.forEach { src ->
                        val active = src.id in enabledSources
                        val portal = src.portalType
                        val statusTag = when {
                            portal != null && portal.name in settings.connectedPortals -> " · Connected"
                            portal != null -> " · Sign in"
                            else -> " · Active"
                        }
                        StatusPill(
                            text = "${src.label}$statusTag",
                            containerColor = if (active) colors.cta else colors.tile,
                            contentColor = if (active) colors.ctaText else colors.textPrimary,
                            modifier = Modifier.clickable {
                                enabledSources = if (active) enabledSources - src.id else enabledSources + src.id
                            }
                        )
                    }
                }
            }

            PrimaryPillButton(
                text = "Apply Filters",
                onClick = {
                    onApply(
                        country.trim().ifBlank { "India" },
                        locationsInput.trim(),
                        includeRemote,
                        expandNearby,
                        paidOnly,
                        minStipendInput,
                        customDomains,
                        enabledSources,
                        JobFilterState(
                            selectedDomains = selectedDomains,
                            selectedJobTypes = selectedJobTypes,
                            selectedSeniorities = selectedSeniorities,
                            source = "All",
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
                    SecondaryPillButton(text = "Clear", onClick = onClearHistory)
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
