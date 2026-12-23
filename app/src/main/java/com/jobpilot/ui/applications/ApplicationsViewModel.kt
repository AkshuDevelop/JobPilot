package com.jobpilot.ui.applications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.data.repository.ApplicationRepository
import com.jobpilot.data.repository.JobRepository
import com.jobpilot.data.db.entities.ApplicationEntity
import com.jobpilot.data.network.GmailOAuthManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ApplicationsViewModel(
    private val applicationRepository: ApplicationRepository,
    private val jobRepository: JobRepository,
    private val gmailOAuthManager: GmailOAuthManager
) : ViewModel() {

    private val _selectedSegment = MutableStateFlow<String>(ApplicationEntity.SEGMENT_READY)
    val selectedSegment: Flow<String> = _selectedSegment.asStateFlow()

    private val _readyApplications = MutableStateFlow<List<ApplicationWithJob>>(emptyList())
    private val _progressApplications = MutableStateFlow<List<ApplicationWithJob>>(emptyList())
    private val _sentApplications = MutableStateFlow<List<ApplicationWithJob>>(emptyList())

    val readyApplications: Flow<List<ApplicationWithJob>> = _readyApplications.asStateFlow()
    val progressApplications: Flow<List<ApplicationWithJob>> = _progressApplications.asStateFlow()
    val sentApplications: Flow<List<ApplicationWithJob>> = _sentApplications.asStateFlow()

    val allSegments = listOf(
        ApplicationEntity.SEGMENT_READY,
        ApplicationEntity.SEGMENT_PROGRESS,
        ApplicationEntity.SEGMENT_SENT
    )

    init {
        loadApplications()
    }

    private fun loadApplications() {
        viewModelScope.launch {
            // Load ready applications
            applicationRepository.getApplicationsBySegmentWithJobs(ApplicationEntity.SEGMENT_READY)
                .collect { apps ->
                    _readyApplications.value = apps
                }
            
            // Load progress applications
            applicationRepository.getApplicationsBySegmentWithJobs(ApplicationEntity.SEGMENT_PROGRESS)
                .collect { apps ->
                    _progressApplications.value = apps
                }
            
            // Load sent applications
            applicationRepository.getApplicationsBySegmentWithJobs(ApplicationEntity.SEGMENT_SENT)
                .collect { apps ->
                    _sentApplications.value = apps
                }
        }
    }

    fun setSelectedSegment(segment: String) {
        _selectedSegment.value = segment
    }

    fun getApplicationsForSegment(segment: String): Flow<List<ApplicationWithJob>> {
        return when (segment) {
            ApplicationEntity.SEGMENT_READY -> readyApplications
            ApplicationEntity.SEGMENT_PROGRESS -> progressApplications
            ApplicationEntity.SEGMENT_SENT -> sentApplications
            else -> readyApplications
        }
    }

    fun getApplicationCount(segment: String): Int {
        return when (segment) {
            ApplicationEntity.SEGMENT_READY -> _readyApplications.value.size
            ApplicationEntity.SEGMENT_PROGRESS -> _progressApplications.value.size
            ApplicationEntity.SEGMENT_SENT -> _sentApplications.value.size
            else -> 0
        }
    }

    // Send all applications in selected segment
    fun sendAllInSelectedSegment() {
        viewModelScope.launch {
            val result = applicationRepository.sendAllInSegment(_selectedSegment.value, gmailOAuthManager)
            result.onSuccess { sentCount ->
                // Refresh will happen automatically via Flow
            }
            result.onFailure { error ->
                // Handle error
            }
        }
    }

    // Move application to different segment
    fun moveApplication(applicationId: Long, newSegment: String) {
        viewModelScope.launch {
            applicationRepository.updateApplicationSegment(applicationId, newSegment)
        }
    }

    // Update application content
    fun updateApplication(applicationId: Long, subject: String, body: String) {
        viewModelScope.launch {
            val application = applicationRepository.getApplicationById(applicationId).await()
            application?.let { app ->
                val updated = app.copy(subject = subject, body = body)
                applicationRepository.upsertApplication(updated)
            }
        }
    }

    // Delete application
    fun deleteApplication(applicationId: Long) {
        viewModelScope.launch {
            applicationRepository.deleteApplication(applicationId)
        }
    }

    // Create application from job
    fun createApplicationFromJob(job: com.jobpilot.data.db.entities.JobEntity) {
        viewModelScope.launch {
            applicationRepository.createApplicationFromJob(job)
        }
    }

    // Get remaining daily sends
    fun getRemainingDailySends(): Int {
        return gmailOAuthManager.getRemainingDailySends()
    }
}

data class ApplicationWithJob(
    val application: ApplicationEntity,
    val job: com.jobpilot.data.db.entities.JobEntity?
)