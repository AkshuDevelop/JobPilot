package com.jobpilot.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.jobpilot.JobPilotApplication
import com.jobpilot.repository.JobPilotRepository
import com.jobpilot.ui.applications.ApplicationsViewModel
import com.jobpilot.ui.home.HomeViewModel
import com.jobpilot.ui.profile.ProfileViewModel
import com.jobpilot.ui.referrals.ReferralsViewModel
import com.jobpilot.ui.theme.AppearanceViewModel

// ============================================================================
// SIMPLE DEPENDENCY INJECTION MODULE
// ============================================================================

class AppModule(private val application: JobPilotApplication) {

    private val repository by lazy { JobPilotRepository(application) }

    fun provideRepository(): JobPilotRepository = repository

    fun provideHomeViewModel(): HomeViewModel = HomeViewModel(repository)
    fun provideApplicationsViewModel(): ApplicationsViewModel = ApplicationsViewModel(repository)
    fun provideReferralsViewModel(): ReferralsViewModel = ReferralsViewModel(repository)
    fun provideProfileViewModel(): ProfileViewModel = ProfileViewModel(repository)
    fun provideAppearanceViewModel(): AppearanceViewModel = AppearanceViewModel(application.dataStore)
}

// ============================================================================
// VIEW MODEL FACTORY
// ============================================================================

class ViewModelFactory(private val module: AppModule) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when (modelClass) {
            HomeViewModel::class.java -> module.provideHomeViewModel() as T
            ApplicationsViewModel::class.java -> module.provideApplicationsViewModel() as T
            ReferralsViewModel::class.java -> module.provideReferralsViewModel() as T
            ProfileViewModel::class.java -> module.provideProfileViewModel() as T
            AppearanceViewModel::class.java -> module.provideAppearanceViewModel() as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }
}

// ============================================================================
// UPDATED VIEW MODELS WITH REPOSITORY
// ============================================================================

// These replace the stub ViewModels in the UI files

// HomeViewModel.kt
/*
package com.jobpilot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.repository.JobPilotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: JobPilotRepository) : ViewModel() {

    private val _jobs = MutableStateFlow<List<JobCardData>>(emptyList())
    val jobs = _jobs.asStateFlow()

    private val _isSearchExpanded = MutableStateFlow(false)
    val isSearchExpanded = _isSearchExpanded.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages = _chatMessages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            repository.getJobs().collect { jobs ->
                _jobs.value = jobs
            }
        }
        viewModelScope.launch {
            repository.getChatMessages().collect { messages ->
                _chatMessages.value = messages
            }
        }
    }

    fun toggleSearch() {
        _isSearchExpanded.value = !_isSearchExpanded.value
    }

    fun onSearchQueryChange(query: String) {
        // TODO: Filter via Room query
    }

    fun onFilterClick() {
        // TODO: Show filter bottom sheet
    }

    fun onScanClick() {
        _isLoading.value = true
        // TODO: Trigger background scan via WorkManager/Repository
        // repository.insertJobs(discoveredJobs)
        _isLoading.value = false
    }

    fun onAutoApply(jobId: String) {
        // TODO: Open SmartApplySheet
    }

    fun onOpenLink(jobId: String) {
        // TODO: Open URL
    }

    fun onAskReferral(jobId: String) {
        // TODO: Open ReferralReviewSheet
    }

    fun onChatMessage(text: String) {
        val userMsg = ChatMessage(id = java.util.UUID.randomUUID().toString(), text = text, isUser = true, timestamp = System.currentTimeMillis())
        _chatMessages.value = _chatMessages.value + userMsg
        // Persist
        viewModelScope.launch {
            repository.insertChatMessages(listOf(userMsg))
        }

        // Simulate bot response
        val botMsg = ChatMessage(id = java.util.UUID.randomUUID().toString(), text = "I'll help you with that. Let me check your matches…", isUser = false, timestamp = System.currentTimeMillis() + 1)
        _chatMessages.value = _chatMessages.value + botMsg
        viewModelScope.launch {
            repository.insertChatMessages(listOf(botMsg))
        }
    }
}
*/

// ApplicationsViewModel.kt
/*
package com.jobpilot.ui.applications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.repository.JobPilotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ApplicationsViewModel(private val repository: JobPilotRepository) : ViewModel() {

    private val _selectedSegment = MutableStateFlow(ApplicationsSegment.READY_TO_SEND)
    val selectedSegment = _selectedSegment.asStateFlow()

    val readyApplications = repository.getApplicationsBySegment(ApplicationsSegment.READY_TO_SEND)
        .asStateFlow(initial = emptyList())

    val inProgressApplications = repository.getApplicationsBySegment(ApplicationsSegment.IN_PROGRESS)
        .asStateFlow(initial = emptyList())

    val sentApplications = repository.getApplicationsBySegment(ApplicationsSegment.SENT)
        .asStateFlow(initial = emptyList())

    val heroApplication = repository.getHeroApplication()
        .asStateFlow(initial = null)

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    fun setSelectedSegment(segment: ApplicationsSegment) {
        _selectedSegment.value = segment
    }

    fun onOpenHeroForm(applicationId: String) {
        // TODO: Open SmartApplySheet with formUrl
    }

    fun onSendApplication(applicationId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.updateApplicationStatus(applicationId, ApplicationStatus.IN_PROGRESS)
            // TODO: Trigger Gemini fill via WorkManager
            _isLoading.value = false
        }
    }

    fun onOpenLink(applicationId: String) {
        // TODO: Open URL
    }

    fun updateData(
        hero: ApplicationEntity?,
        ready: List<ApplicationEntity>,
        inProgress: List<ApplicationEntity>,
        sent: List<ApplicationEntity>
    ) {
        // Repository handles this via Flow
    }
}
*/

// ReferralsViewModel.kt
/*
package com.jobpilot.ui.referrals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.repository.JobPilotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReferralsViewModel(private val repository: JobPilotRepository) : ViewModel() {

    private val _selectedSegment = MutableStateFlow(ReferralsSegment.READY_TO_SEND)
    val selectedSegment = _selectedSegment.asStateFlow()

    val readyReferrals = repository.getReferralsBySegment(ReferralsSegment.READY_TO_SEND)
        .asStateFlow(initial = emptyList())

    val inProgressReferrals = repository.getReferralsBySegment(ReferralsSegment.IN_PROGRESS)
        .asStateFlow(initial = emptyList())

    val sentReferrals = repository.getReferralsBySegment(ReferralsSegment.SENT)
        .asStateFlow(initial = emptyList())

    fun setSelectedSegment(segment: ReferralsSegment) {
        _selectedSegment.value = segment
    }

    fun onSendReferral(referralId: String) {
        // TODO: Open ReferralReviewSheet with emailDraft
    }

    fun onEditReferral(referralId: String) {
        // TODO: Open ReferralReviewSheet for editing
    }

    fun onViewThread(referralId: String) {
        // TODO: Open Gmail thread view
    }

    fun updateData(
        ready: List<ReferralData>,
        inProgress: List<ReferralData>,
        sent: List<ReferralData>
    ) {
        // Repository handles this via Flow
    }
}
*/

// ProfileViewModel.kt
/*
package com.jobpilot.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.repository.JobPilotRepository
import com.jobpilot.ui.theme.AppearanceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(private val repository: JobPilotRepository) : ViewModel() {

    val profileStats = repository.getProfileStats()
        .asStateFlow(initial = ProfileStats(0, 0, 0, 0))

    val settings = repository.getUserSettings()
        .asStateFlow(initial = ProfileSettings(
            appearanceMode = AppearanceMode.SYSTEM,
            minStipend = 0,
            remoteOnly = false,
            delhiNcrWfo = false
        ))

    private val _userName = MutableStateFlow("Alex Chen")
    val userName = _userName.asStateFlow()

    private val _userEmail = MutableStateFlow("alex@jobpilot.dev")
    val userEmail = _userEmail.asStateFlow()

    fun onApiKeysClick() {
        // TODO: Open ApiKeySheet
    }

    fun onResumeUploadClick() {
        // TODO: Open file picker + upload
    }

    fun onGmailOAuthClick() {
        // TODO: Open GmailOAuthSheet
    }

    fun onAppearanceModeChange(mode: AppearanceMode) {
        viewModelScope.launch {
            repository.updateUserSettings(settings.value.copy(appearanceMode = mode))
        }
    }

    fun onMinStipendChange(value: Int) {
        viewModelScope.launch {
            repository.updateUserSettings(settings.value.copy(minStipend = value))
        }
    }

    fun onRemoteOnlyChange(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings(settings.value.copy(remoteOnly = enabled))
        }
    }

    fun onDelhiNcrWfoChange(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings(settings.value.copy(delhiNcrWfo = enabled))
        }
    }

    fun updateStats(stats: ProfileStats) {
        viewModelScope.launch {
            repository.updateProfileStats(stats)
        }
    }

    fun updateSettings(settings: ProfileSettings) {
        viewModelScope.launch {
            repository.updateUserSettings(settings)
        }
    }
}
*/