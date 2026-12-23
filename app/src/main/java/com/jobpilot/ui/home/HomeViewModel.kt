package com.jobpilot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobpilot.data.repository.JobRepository
import com.jobpilot.data.repository.ResumeRepository
import com.jobpilot.data.db.entities.JobEntity
import com.jobpilot.data.db.entities.ResumeProfileEntity
import com.jobpilot.data.network.GeminiClient
import com.jobpilot.util.PdfBuilder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val jobRepository: JobRepository,
    private val resumeRepository: ResumeRepository,
    private val geminiClient: GeminiClient,
    private val pdfBuilder: PdfBuilder
) : ViewModel() {

    private val _jobs = MutableStateFlow<List<JobEntity>>(emptyList())
    val jobs: Flow<List<JobEntity>> = _jobs.asStateFlow()

    private val _filter = MutableStateFlow<String>("")
    val filter: Flow<String> = _filter.asStateFlow()

    private val _isScanning = MutableStateFlow<Boolean>(false)
    val isScanning: Flow<Boolean> = _isScanning.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: Flow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _latestResume = MutableStateFlow<ResumeProfileEntity?>(null)
    val latestResume: Flow<ResumeProfileEntity?> = _latestResume.asStateFlow()

    init {
        loadJobs()
        loadResume()
    }

    private fun loadJobs() {
        viewModelScope.launch {
            jobRepository.getAllJobs()
                .collect { jobs ->
                    _jobs.value = jobs
                }
        }
    }

    private fun loadResume() {
        viewModelScope.launch {
            resumeRepository.getLatestResume()
                .collect { resume ->
                    _latestResume.value = resume
                }
        }
    }

    fun setFilter(filter: String) {
        _filter.value = filter
    }

    fun getFilteredJobs(): Flow<List<JobEntity>> {
        return combine(_jobs, _filter) { jobs, filter ->
            if (filter.isBlank()) {
                jobs
            } else {
                val lowerFilter = filter.lowercase()
                jobs.filter { job ->
                    job.title.lowercase().contains(lowerFilter) ||
                    job.company.lowercase().contains(lowerFilter) ||
                    job.city.lowercase().contains(lowerFilter)
                }
            }
        }
    }

    fun scanForJobs(keywords: List<String>, locations: List<String>) {
        viewModelScope.launch {
            _isScanning.value = true
            val result = jobRepository.scanForJobs(keywords, locations)
            _isScanning.value = false
            
            result.onSuccess { count ->
                addChatMessage(ChatMessage(ChatMessage.SENDER_BOT, "Found $count new job opportunities!"))
            }
            result.onFailure { error ->
                addChatMessage(ChatMessage(ChatMessage.SENDER_BOT, "Scan failed: ${error.message}"))
            }
        }
    }

    fun sendChatMessage(message: String) {
        val userMessage = ChatMessage(ChatMessage.SENDER_USER, message)
        _chatMessages.value = _chatMessages.value + userMessage

        viewModelScope.launch {
            val resume = _latestResume.value
            val jobs = _jobs.value
            val context = buildContext(resume, jobs)
            
            val result = geminiClient.chat(message, context)
            result.onSuccess { response ->
                val botMessage = ChatMessage(ChatMessage.SENDER_BOT, response.reply)
                _chatMessages.value = _chatMessages.value + botMessage
                
                // Handle actions
                when (response.action) {
                    "scan" -> {
                        // Trigger scan
                    }
                    "apply" -> {
                        // Trigger smart apply
                    }
                    "referral" -> {
                        // Trigger referral
                    }
                }
            }
            result.onFailure { error ->
                val errorMessage = ChatMessage(ChatMessage.SENDER_BOT, "Sorry, I encountered an error: ${error.message}")
                _chatMessages.value = _chatMessages.value + errorMessage
            }
        }
    }

    private fun buildContext(resume: ResumeProfileEntity?, jobs: List<JobEntity>): String {
        val resumeSummary = resume?.summary ?: "No resume uploaded"
        val jobSummary = jobs.take(5).joinToString("\n") { "${it.title} at ${it.company} (${it.city})" }
        return "Resume: $resumeSummary\nRecent Jobs:\n$jobSummary"
    }

    fun addChatMessage(message: ChatMessage) {
        _chatMessages.value = _chatMessages.value + message
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
    }

    // Smart Apply - generate tailored resume and PDF
    fun smartApply(job: JobEntity): Result<PdfBuilder.PdfResult> {
        val resume = _latestResume.value ?: return Result.failure(Exception("No resume uploaded"))
        
        val tailorResult = geminiClient.tailorResume(resume, job)
        return tailorResult.flatMap { tailored ->
            pdfBuilder.buildTailoredResumePdf(
                tailored.tailoredResumeJson,
                job.title,
                job.company
            )
        }
    }

    // Generate application content
    fun generateApplicationContent(job: JobEntity): Result<Pair<String, String>> {
        return jobRepository.generateApplicationContent(job.id!!)
    }

    companion object {
        data class ChatMessage(
            val sender: String,
            val text: String,
            val timestamp: Long = System.currentTimeMillis()
        ) {
            companion object {
                const val SENDER_USER = "user"
                const val SENDER_BOT = "bot"
            }
        }
    }
}