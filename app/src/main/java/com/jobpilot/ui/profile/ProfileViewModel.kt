package com.jobpilot.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.data.repository.JobRepository
import com.jobpilot.data.repository.ApplicationRepository
import com.jobpilot.data.repository.ReferralRepository
import com.jobpilot.data.repository.ResumeRepository
import com.jobpilot.data.repository.KeywordBenchmarkRepository
import com.jobpilot.data.preferences.UserPreferencesRepository
import com.jobpilot.data.preferences.EncryptedPrefsVault
import com.jobpilot.data.network.GmailOAuthManager
import com.jobpilot.data.db.entities.ResumeProfileEntity
import com.jobpilot.ui.theme.AppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val jobRepository: JobRepository,
    private val applicationRepository: ApplicationRepository,
    private val referralRepository: ReferralRepository,
    private val resumeRepository: ResumeRepository,
    private val keywordBenchmarkRepository: KeywordBenchmarkRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val encryptedPrefsVault: EncryptedPrefsVault,
    private val gmailOAuthManager: GmailOAuthManager
) : ViewModel() {

    // Stats
    private val _stats = MutableStateFlow<ProfileStats>(ProfileStats(0, 0, 0, 0.0))
    val stats: Flow<ProfileStats> = _stats.asStateFlow()

    // Preferences
    val appearanceMode: Flow<AppearanceMode> = userPreferencesRepository.appearanceMode
    val dailyScanEnabled: Flow<Boolean> = userPreferencesRepository.dailyScanEnabled
    val notificationsEnabled: Flow<Boolean> = userPreferencesRepository.notificationsEnabled
    val dailyApplicationCap: Flow<Int> = userPreferencesRepository.dailyApplicationCap

    // Resume
    val latestResume: Flow<ResumeProfileEntity?> = resumeRepository.getLatestResume()

    // API Keys
    private val _geminiApiKey = MutableStateFlow<String>("")
    val geminiApiKey: Flow<String> = _geminiApiKey.asStateFlow()

    private val _serperApiKey = MutableStateFlow<String>("")
    val serperApiKey: Flow<String> = _serperApiKey.asStateFlow()

    // Gmail OAuth
    private val _gmailConnected = MutableStateFlow<Boolean>(false)
    val gmailConnected: Flow<Boolean> = _gmailConnected.asStateFlow()

    private val _gmailAccount = MutableStateFlow<String>("")
    val gmailAccount: Flow<String> = _gmailAccount.asStateFlow()

    init {
        loadStats()
        loadApiKeys()
        loadGmailStatus()
    }

    private fun loadStats() {
        viewModelScope.launch {
            val jobsCount = jobRepository.countByStatuses(
                listOf(
                    com.jobpilot.data.db.entities.JobEntity.STATUS_NEW,
                    com.jobpilot.data.db.entities.JobEntity.STATUS_READY,
                    com.jobpilot.data.db.entities.JobEntity.STATUS_PROGRESS,
                    com.jobpilot.data.db.entities.JobEntity.STATUS_SENT
                )
            ).await()
            
            val appsSent = applicationRepository.countBySegment(
                com.jobpilot.data.db.entities.ApplicationEntity.SEGMENT_SENT
            ).await()
            
            val referralsSent = referralRepository.getReferralsForStatus(
                com.jobpilot.data.db.entities.ReferralEntity.STATUS_SENT
            ).size
            
            // Calculate response rate (simplified)
            val totalSent = appsSent + referralsSent
            val responseRate = if (totalSent > 0) {
                // Would need to track responses - simplified
                0.0
            } else 0.0

            _stats.value = ProfileStats(jobsCount, appsSent, referralsSent, responseRate)
        }
    }

    private fun loadApiKeys() {
        _geminiApiKey.value = encryptedPrefsVault.getGeminiApiKey() ?: ""
        _serperApiKey.value = encryptedPrefsVault.getSerperApiKey() ?: ""
    }

    private fun loadGmailStatus() {
        _gmailConnected.value = gmailOAuthManager.isGmailConnected()
        _gmailAccount.value = gmailOAuthManager.getConnectedAccount() ?: ""
    }

    // Set appearance mode
    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch {
            userPreferencesRepository.setAppearanceMode(mode).await()
        }
    }

    // Set daily scan enabled
    fun setDailyScanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setDailyScanEnabled(enabled).await()
        }
    }

    // Set notifications enabled
    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setNotificationsEnabled(enabled).await()
        }
    }

    // Set daily application cap
    fun setDailyApplicationCap(cap: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setDailyApplicationCap(cap).await()
        }
    }

    // Save API keys
    fun saveApiKeys(geminiKey: String, serperKey: String) {
        viewModelScope.launch {
            encryptedPrefsVault.putGeminiApiKey(geminiKey)
            encryptedPrefsVault.putSerperApiKey(serperKey)
            _geminiApiKey.value = geminiKey
            _serperApiKey.value = serperKey
        }
    }

    // Clear API keys
    fun clearApiKeys() {
        viewModelScope.launch {
            encryptedPrefsVault.putGeminiApiKey("")
            encryptedPrefsVault.putSerperApiKey("")
            _geminiApiKey.value = ""
            _serperApiKey.value = ""
        }
    }

    // Save resume
    fun saveResume(profile: ResumeProfileEntity) {
        viewModelScope.launch {
            resumeRepository.saveResume(profile)
        }
    }

    // Update parsed resume JSON
    fun updateParsedResume(id: Long, parsedJson: String) {
        viewModelScope.launch {
            resumeRepository.updateParsedJson(id, parsedJson)
        }
    }

    // Gmail OAuth - start flow
    fun startGmailOAuth(activity: android.app.Activity) {
        gmailOAuthManager.startOAuthFlow(activity)
    }

    // Gmail OAuth - handle result
    fun handleGmailOAuthResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        val result = gmailOAuthManager.handleOAuthResult(requestCode, resultCode, data)
        result.onSuccess { account ->
            _gmailConnected.value = true
            _gmailAccount.value = account
        }
        result.onFailure { error ->
            // Handle error
        }
    }

    // Disconnect Gmail
    fun disconnectGmail() {
        viewModelScope.launch {
            gmailOAuthManager.disconnect()
            _gmailConnected.value = false
            _gmailAccount.value = ""
        }
    }

    // Get remaining daily sends
    fun getRemainingDailySends(): Int {
        return gmailOAuthManager.getRemainingDailySends()
    }

    // Refresh stats
    fun refreshStats() {
        loadStats()
    }

    data class ProfileStats(
        val jobsDiscovered: Int,
        val applicationsSent: Int,
        val referralsSent: Int,
        val responseRate: Double
    )
}