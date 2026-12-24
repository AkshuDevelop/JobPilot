package com.jobpilot.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jobpilot.app.data.model.AiProviderType
import com.jobpilot.app.data.model.AppearanceMode
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.FilterCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Context.jobPilotDataStore: DataStore<Preferences> by preferencesDataStore(name = "jobpilot_prefs")

data class UserSettings(
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val country: String = DEFAULT_COUNTRY,
    val preferredLocations: String = DEFAULT_PREFERRED_LOCATIONS,
    val includeRemote: Boolean = true,
    val expandNearbyCities: Boolean = true,
    val primaryAiProvider: AiProviderType = AiProviderType.NVIDIA_NIM,
    val nvidiaModel: String = DEFAULT_NVIDIA_MODEL,
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val aiAutoFallback: Boolean = true,
    val customDomains: Set<String> = emptySet(),
    val enabledSources: Set<String> = FilterCatalog.ALL_SOURCE_IDS,
    val connectedPortals: Set<String> = emptySet(),
    val selectedJobTypes: Set<String> = emptySet(),
    val selectedSeniorities: Set<String> = emptySet(),
    /** When ON (default), unpaid / "performance based only" roles are hidden before AI scoring. */
    val paidOnly: Boolean = true,
    /** Minimum monthly stipend/salary floor in INR (0 = no floor). */
    val minStipendMonthlyInr: Int = 0,
    val dailyEmailCap: Int = DEFAULT_DAILY_EMAIL_CAP,
    val emailsSentToday: Int = 0,
    val lastEmailResetDay: String = currentDayString(),
    val autoScanEnabled: Boolean = true,
    val targetRoles: String = DEFAULT_TARGET_ROLES,
    val minMatchScore: Int = DEFAULT_MIN_MATCH_SCORE,
    val onboardingCompleted: Boolean = false,
    val applicantProfile: ApplicantProfile = ApplicantProfile()
) {
    companion object {
        const val DEFAULT_COUNTRY = "India"
        const val DEFAULT_DAILY_EMAIL_CAP = 25
        const val DEFAULT_PREFERRED_LOCATIONS = "Bangalore, Delhi, Hyderabad, Mumbai, Pune"
        const val DEFAULT_NVIDIA_MODEL = "nvidia/llama-3.3-nemotron-super-49b-v1.5"
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_TARGET_ROLES =
            "AI Engineer, ML Intern, GenAI LLM Intern, Data Science Intern, Android Developer, Kotlin Engineer, Software Engineer Intern, SDE Fresher, Backend Developer, Full-Stack Developer, Python Developer, DevOps Intern, Research Intern"
        const val DEFAULT_MIN_MATCH_SCORE = 0

        fun currentDayString(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}

class AppPreferences(private val context: Context) {
    private val dataStore: DataStore<Preferences> = context.applicationContext.jobPilotDataStore

    val settings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val today = UserSettings.currentDayString()
            val storedDay = prefs[KEY_LAST_EMAIL_RESET_DAY] ?: today
            val sentToday = if (storedDay == today) {
                prefs[KEY_EMAILS_SENT_TODAY] ?: 0
            } else {
                0
            }

            val rawGeminiModel = prefs[KEY_GEMINI_MODEL]?.trim().orEmpty()
            val normalizedGeminiModel = if (rawGeminiModel.isBlank() || rawGeminiModel.equals("gemini-2.5-flash", ignoreCase = true)) {
                UserSettings.DEFAULT_GEMINI_MODEL
            } else {
                rawGeminiModel
            }

            val profileJson = prefs[KEY_APPLICANT_PROFILE_JSON].orEmpty()
            val applicantProfile = if (profileJson.isNotBlank()) {
                runCatching { profileCodec.decodeFromString<ApplicantProfile>(profileJson) }
                    .getOrDefault(ApplicantProfile())
            } else {
                ApplicantProfile()
            }

            UserSettings(
                appearanceMode = AppearanceMode.fromString(prefs[KEY_APPEARANCE_MODE]),
                country = prefs[KEY_COUNTRY]?.takeIf { it.isNotBlank() } ?: UserSettings.DEFAULT_COUNTRY,
                preferredLocations = prefs[KEY_PREFERRED_LOCATIONS]?.takeIf { it.isNotBlank() }
                    ?: UserSettings.DEFAULT_PREFERRED_LOCATIONS,
                includeRemote = prefs[KEY_INCLUDE_REMOTE] ?: true,
                expandNearbyCities = prefs[KEY_EXPAND_NEARBY_CITIES] ?: true,
                primaryAiProvider = AiProviderType.fromString(prefs[KEY_PRIMARY_AI_PROVIDER]),
                nvidiaModel = prefs[KEY_NVIDIA_MODEL]?.takeIf { it.isNotBlank() }
                    ?: UserSettings.DEFAULT_NVIDIA_MODEL,
                geminiModel = normalizedGeminiModel,
                aiAutoFallback = prefs[KEY_AI_AUTO_FALLBACK] ?: true,
                customDomains = prefs[KEY_CUSTOM_DOMAINS] ?: emptySet(),
                enabledSources = prefs[KEY_ENABLED_SOURCES]?.takeIf { it.isNotEmpty() }
                    ?: FilterCatalog.ALL_SOURCE_IDS,
                connectedPortals = prefs[KEY_CONNECTED_PORTALS] ?: emptySet(),
                selectedJobTypes = prefs[KEY_SELECTED_JOB_TYPES] ?: emptySet(),
                selectedSeniorities = prefs[KEY_SELECTED_SENIORITIES] ?: emptySet(),
                paidOnly = prefs[KEY_PAID_ONLY] ?: true,
                minStipendMonthlyInr = (prefs[KEY_MIN_STIPEND] ?: 0).coerceAtLeast(0),
                dailyEmailCap = (prefs[KEY_DAILY_EMAIL_CAP] ?: UserSettings.DEFAULT_DAILY_EMAIL_CAP).coerceIn(1, 200),
                emailsSentToday = sentToday.coerceAtLeast(0),
                lastEmailResetDay = today,
                autoScanEnabled = prefs[KEY_AUTO_SCAN_ENABLED] ?: true,
                targetRoles = prefs[KEY_TARGET_ROLES]?.takeIf { it.isNotBlank() }
                    ?: UserSettings.DEFAULT_TARGET_ROLES,
                minMatchScore = (prefs[KEY_MIN_MATCH_SCORE] ?: UserSettings.DEFAULT_MIN_MATCH_SCORE).coerceIn(0, 100),
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                applicantProfile = applicantProfile
            )
        }

    suspend fun getSettingsSnapshot(): UserSettings = settings.first()

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        dataStore.edit { it[KEY_APPEARANCE_MODE] = mode.name }
    }

    suspend fun setCountry(country: String) {
        dataStore.edit { it[KEY_COUNTRY] = country.trim().ifBlank { UserSettings.DEFAULT_COUNTRY } }
    }

    suspend fun setPreferredLocations(locations: String) {
        dataStore.edit { it[KEY_PREFERRED_LOCATIONS] = locations.trim() }
    }

    suspend fun setIncludeRemote(enabled: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_REMOTE] = enabled }
    }

    suspend fun setExpandNearbyCities(enabled: Boolean) {
        dataStore.edit { it[KEY_EXPAND_NEARBY_CITIES] = enabled }
    }

    suspend fun setPrimaryAiProvider(provider: AiProviderType) {
        dataStore.edit { it[KEY_PRIMARY_AI_PROVIDER] = provider.name }
    }

    suspend fun setNvidiaModel(model: String) {
        dataStore.edit {
            it[KEY_NVIDIA_MODEL] = model.trim().ifBlank { UserSettings.DEFAULT_NVIDIA_MODEL }
        }
    }

    suspend fun setGeminiModel(model: String) {
        val cleaned = model.trim()
        dataStore.edit {
            it[KEY_GEMINI_MODEL] = if (cleaned.isBlank() || cleaned.equals("gemini-2.5-flash", ignoreCase = true)) {
                UserSettings.DEFAULT_GEMINI_MODEL
            } else {
                cleaned
            }
        }
    }

    suspend fun setAiAutoFallback(enabled: Boolean) {
        dataStore.edit { it[KEY_AI_AUTO_FALLBACK] = enabled }
    }

    suspend fun setCustomDomains(domains: Set<String>) {
        dataStore.edit { it[KEY_CUSTOM_DOMAINS] = domains.map { d -> d.trim() }.filter { d -> d.isNotBlank() }.toSet() }
    }

    suspend fun setEnabledSources(sources: Set<String>) {
        dataStore.edit { it[KEY_ENABLED_SOURCES] = sources }
    }

    suspend fun setPortalConnected(portalName: String, connected: Boolean) {
        dataStore.edit { prefs ->
            val current = (prefs[KEY_CONNECTED_PORTALS] ?: emptySet()).toMutableSet()
            if (connected) current.add(portalName) else current.remove(portalName)
            prefs[KEY_CONNECTED_PORTALS] = current
        }
    }

    suspend fun setSelectedJobTypes(jobTypes: Set<String>) {
        dataStore.edit { it[KEY_SELECTED_JOB_TYPES] = jobTypes }
    }

    suspend fun setSelectedSeniorities(seniorities: Set<String>) {
        dataStore.edit { it[KEY_SELECTED_SENIORITIES] = seniorities }
    }

    suspend fun setPaidOnly(enabled: Boolean) {
        dataStore.edit { it[KEY_PAID_ONLY] = enabled }
    }

    suspend fun setMinStipendMonthlyInr(inr: Int) {
        dataStore.edit { it[KEY_MIN_STIPEND] = inr.coerceAtLeast(0) }
    }

    suspend fun setDailyEmailCap(cap: Int) {
        dataStore.edit { it[KEY_DAILY_EMAIL_CAP] = cap.coerceIn(1, 200) }
    }

    suspend fun setAutoScanEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_SCAN_ENABLED] = enabled }
    }

    suspend fun setTargetRoles(roles: String) {
        dataStore.edit { it[KEY_TARGET_ROLES] = roles.trim() }
    }

    suspend fun setMinMatchScore(score: Int) {
        dataStore.edit { it[KEY_MIN_MATCH_SCORE] = score.coerceIn(0, 100) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setApplicantProfile(profile: ApplicantProfile) {
        val encoded = profileCodec.encodeToString(profile)
        dataStore.edit { it[KEY_APPLICANT_PROFILE_JSON] = encoded }
    }

    suspend fun incrementEmailsSentToday(): Int {
        var newCount = 0
        val today = UserSettings.currentDayString()
        dataStore.edit { prefs ->
            val storedDay = prefs[KEY_LAST_EMAIL_RESET_DAY]
            val current = if (storedDay == today) prefs[KEY_EMAILS_SENT_TODAY] ?: 0 else 0
            newCount = current + 1
            prefs[KEY_LAST_EMAIL_RESET_DAY] = today
            prefs[KEY_EMAILS_SENT_TODAY] = newCount
        }
        return newCount
    }

    suspend fun resetEmailCounterIfNewDay() {
        val today = UserSettings.currentDayString()
        dataStore.edit { prefs ->
            if (prefs[KEY_LAST_EMAIL_RESET_DAY] != today) {
                prefs[KEY_LAST_EMAIL_RESET_DAY] = today
                prefs[KEY_EMAILS_SENT_TODAY] = 0
            }
        }
    }

    companion object {
        private val KEY_APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        private val KEY_COUNTRY = stringPreferencesKey("country")
        private val KEY_PREFERRED_LOCATIONS = stringPreferencesKey("preferred_locations")
        private val KEY_INCLUDE_REMOTE = booleanPreferencesKey("include_remote")
        private val KEY_EXPAND_NEARBY_CITIES = booleanPreferencesKey("expand_nearby_cities")
        private val KEY_PRIMARY_AI_PROVIDER = stringPreferencesKey("primary_ai_provider")
        private val KEY_NVIDIA_MODEL = stringPreferencesKey("nvidia_model")
        private val KEY_GEMINI_MODEL = stringPreferencesKey("gemini_model")
        private val KEY_AI_AUTO_FALLBACK = booleanPreferencesKey("ai_auto_fallback")
        private val KEY_CUSTOM_DOMAINS = stringSetPreferencesKey("custom_domains")
        private val KEY_ENABLED_SOURCES = stringSetPreferencesKey("enabled_sources")
        private val KEY_CONNECTED_PORTALS = stringSetPreferencesKey("connected_portals")
        private val KEY_SELECTED_JOB_TYPES = stringSetPreferencesKey("selected_job_types")
        private val KEY_SELECTED_SENIORITIES = stringSetPreferencesKey("selected_seniorities")
        private val KEY_PAID_ONLY = booleanPreferencesKey("paid_only")
        private val KEY_MIN_STIPEND = intPreferencesKey("min_stipend_monthly_inr")
        private val KEY_DAILY_EMAIL_CAP = intPreferencesKey("daily_email_cap")
        private val KEY_EMAILS_SENT_TODAY = intPreferencesKey("emails_sent_today")
        private val KEY_LAST_EMAIL_RESET_DAY = stringPreferencesKey("last_email_reset_day")
        private val KEY_AUTO_SCAN_ENABLED = booleanPreferencesKey("auto_scan_enabled")
        private val KEY_TARGET_ROLES = stringPreferencesKey("target_roles")
        private val KEY_MIN_MATCH_SCORE = intPreferencesKey("min_match_score")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_APPLICANT_PROFILE_JSON = stringPreferencesKey("applicant_profile_json")

        private val profileCodec = Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
        }
    }
}
