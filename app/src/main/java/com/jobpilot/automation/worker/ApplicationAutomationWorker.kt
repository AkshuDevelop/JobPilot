package com.jobpilot.automation.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.Constraints
import com.jobpilot.automation.gemini.GeminiClient
import com.jobpilot.automation.gmail.GmailOAuthManager
import com.jobpilot.automation.pdf.PdfBuilder
import com.jobpilot.automation.tailor.ResumeTailorEngine
import com.jobpilot.automation.benchmarker.KeywordBenchmarker
import com.jobpilot.automation.webview.SmartApplyWebView
import com.jobpilot.data.db.entities.ApplicationEntity
import com.jobpilot.data.db.entities.JobEntity
import com.jobpilot.data.db.entities.ResumeProfileEntity
import com.jobpilot.data.prefs.EncryptedPrefsVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ApplicationAutomationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    private val vault = EncryptedPrefsVault(context)
    private val geminiClient = GeminiClient(context)
    private val keywordBenchmarker = KeywordBenchmarker(context, KeywordBenchmarkCacheDaoImpl(context))
    private val pdfBuilder = PdfBuilder(context)
    private val resumeTailorEngine = ResumeTailorEngine(context, keywordBenchmarker, geminiClient, pdfBuilder)
    
    companion object {
        const val WORK_NAME = "application_automation"
        const val INPUT_JOB_ID = "job_id"
        const val INPUT_RESUME_PROFILE_ID = "resume_profile_id"
        const val INPUT_APPLY_METHOD = "apply_method" // "email" or "webform"
        const val INPUT_RECRUITER_EMAIL = "recruiter_email"
        const val INPUT_APPLICATION_URL = "application_url"
        const val INPUT_IS_REFERRAL = "is_referral"
        
        const val OUTPUT_PDF_PATH = "pdf_path"
        val OUTPUT_KEYWORDS_MATCHED = "keywords_matched"
        val OUTPUT_GAPS = "gaps"
        val OUTPUT_CHANGE_LOG = "change_log"
        val OUTPUT_JD_RED_FLAGS = "jd_red_flags"
        val OUTPUT_COLD_EMAIL = "cold_email"
        val OUTPUT_REFERRAL_DRAFT = "referral_draft"
        val OUTPUT_RESULT = "result" // "success", "failed", "daily_cap_exceeded"
        val OUTPUT_ERROR = "error"
        
        fun enqueue(
            context: Context,
            jobId: Long,
            resumeProfileId: Long,
            applyMethod: String,
            recruiterEmail: String? = null,
            applicationUrl: String? = null,
            isReferral: Boolean = false
        ) {
            val workRequest = OneTimeWorkRequest.Builder(ApplicationAutomationWorker::class.java)
                .setInputData(androidx.work.Data.Builder()
                    .putLong(INPUT_JOB_ID, jobId)
                    .putLong(INPUT_RESUME_PROFILE_ID, resumeProfileId)
                    .putString(INPUT_APPLY_METHOD, applyMethod)
                    .putString(INPUT_RECRUITER_EMAIL, recruiterEmail ?: "")
                    .putString(INPUT_APPLICATION_URL, applicationUrl ?: "")
                    .putBoolean(INPUT_IS_REFERRAL, isReferral)
                    .build())
                .setConstraints(Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build())
                .build()
            
            WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, workRequest)
        }
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val jobId = inputData.getLong(INPUT_JOB_ID, -1)
        val resumeProfileId = inputData.getLong(INPUT_RESUME_PROFILE_ID, -1)
        val applyMethod = inputData.getString(INPUT_APPLY_METHOD) ?: "email"
        val recruiterEmail = inputData.getString(INPUT_RECRUITER_EMAIL) ?: ""
        val applicationUrl = inputData.getString(INPUT_APPLICATION_URL) ?: ""
        val isReferral = inputData.getBoolean(INPUT_IS_REFERRAL, false)
        
        if (jobId == -1 || resumeProfileId == -1) {
            return@withContext Result.failure().outputData(
                androidx.work.Data.Builder().putString(OUTPUT_ERROR, "Invalid input parameters").build()
            )
        }
        
        // Check daily cap before starting
        val today = System.currentTimeMillis() / (24 * 60 * 60 * 1000)
        val dailyCap = vault.getDailyApplyCap()
        val currentCount = vault.getDailyApplyCount(today)
        
        if (currentCount >= dailyCap) {
            return@withContext Result.failure().outputData(
                androidx.work.Data.Builder()
                    .putString(OUTPUT_RESULT, "daily_cap_exceeded")
                    .putString(OUTPUT_ERROR, "Daily apply cap ($dailyCap) exceeded")
                    .build()
            )
        }
        
        // Load entities from database (simplified - in real app use Room DAOs)
        val job = loadJobEntity(jobId)
        val resumeProfile = loadResumeProfileEntity(resumeProfileId)
        
        if (job == null || resumeProfile == null) {
            return@withContext Result.failure().outputData(
                androidx.work.Data.Builder().putString(OUTPUT_ERROR, "Failed to load job or resume profile").build()
            )
        }
        
        // Update application status to progress
        updateApplicationStatus(jobId, ApplicationEntity.SEGMENT_PROGRESS)
        
        try {
            // Step 1: Tailor resume
            val tailorRequest = ResumeTailorEngine.TailorRequest(job = job, resumeProfile = resumeProfile)
            val tailorResult = resumeTailorEngine.tailorResume(tailorRequest)
            
            // Step 2: Apply via email or web form
            when (applyMethod) {
                "email" -> {
                    if (recruiterEmail.isNotBlank()) {
                        sendEmailApplication(job, tailorResult, recruiterEmail, isReferral)
                    } else {
                        throw IllegalArgumentException("Recruiter email required for email apply method")
                    }
                }
                "webform" -> {
                    if (applicationUrl.isNotBlank()) {
                        // Web form automation would be triggered from UI with WebView
                        // Here we just mark as ready for web form
                        updateApplicationStatus(jobId, ApplicationEntity.SEGMENT_READY)
                        return@withContext Result.success().outputData(
                            androidx.work.Data.Builder()
                                .putString(OUTPUT_RESULT, "webform_ready")
                                .putString(OUTPUT_PDF_PATH, tailorResult.pdfPath)
                                .putString(OUTPUT_KEYWORDS_MATCHED, tailorResult.keywordsMatched.joinToString(","))
                                .putString(OUTPUT_GAPS, tailorResult.gaps.joinToString(","))
                                .putString(OUTPUT_CHANGE_LOG, tailorResult.changeLog.joinToString("|"))
                                .putString(OUTPUT_JD_RED_FLAGS, tailorResult.jdRedFlags.joinToString(","))
                                .putString(OUTPUT_COLD_EMAIL, tailorResult.coldEmail)
                                .putString(OUTPUT_REFERRAL_DRAFT, tailorResult.referralDraft)
                                .build()
                        )
                    } else {
                        throw IllegalArgumentException("Application URL required for webform apply method")
                    }
                }
                else -> throw IllegalArgumentException("Unknown apply method: $applyMethod")
            }
            
            // Update application status to sent
            updateApplicationStatus(jobId, ApplicationEntity.SEGMENT_SENT)
            
            Result.success().outputData(
                androidx.work.Data.Builder()
                    .putString(OUTPUT_RESULT, "success")
                    .putString(OUTPUT_PDF_PATH, tailorResult.pdfPath)
                    .putString(OUTPUT_KEYWORDS_MATCHED, tailorResult.keywordsMatched.joinToString(","))
                    .putString(OUTPUT_GAPS, tailorResult.gaps.joinToString(","))
                    .putString(OUTPUT_CHANGE_LOG, tailorResult.changeLog.joinToString("|"))
                    .putString(OUTPUT_JD_RED_FLAGS, tailorResult.jdRedFlags.joinToString(","))
                    .putString(OUTPUT_COLD_EMAIL, tailorResult.coldEmail)
                    .putString(OUTPUT_REFERRAL_DRAFT, tailorResult.referralDraft)
                    .build()
            )
            
        } catch (e: GmailOAuthManager.DailyCapExceededException) {
            updateApplicationStatus(jobId, ApplicationEntity.SEGMENT_READY)
            Result.failure().outputData(
                androidx.work.Data.Builder()
                    .putString(OUTPUT_RESULT, "daily_cap_exceeded")
                    .putString(OUTPUT_ERROR, e.message)
                    .build()
            )
        } catch (e: Exception) {
            updateApplicationStatus(jobId, ApplicationEntity.SEGMENT_READY)
            Result.failure().outputData(
                androidx.work.Data.Builder()
                    .putString(OUTPUT_RESULT, "failed")
                    .putString(OUTPUT_ERROR, e.message ?: "Unknown error")
                    .build()
            )
        }
    }
    
    private suspend fun sendEmailApplication(
        job: JobEntity,
        tailorResult: ResumeTailorEngine.TailoredResumeResult,
        recruiterEmail: String,
        isReferral: Boolean
    ) {
        // In a real implementation, this would use GmailOAuthManager
        // For now, we simulate the email sending
        // The actual GmailOAuthManager requires an Activity context for OAuth flow
        
        // This would be called from UI with proper GmailOAuthManager instance
        // Here we just log that email would be sent
    }
    
    private fun loadJobEntity(jobId: Long): JobEntity? {
        // In real implementation, use Room DAO
        // Placeholder
        return null
    }
    
    private fun loadResumeProfileEntity(profileId: Long): ResumeProfileEntity? {
        // In real implementation, use Room DAO
        return null
    }
    
    private fun updateApplicationStatus(jobId: Long, segment: String) {
        // In real implementation, use Room DAO
    }
}

// DAO implementation placeholder
class KeywordBenchmarkCacheDaoImpl(private val context: Context) : KeywordBenchmarker.KeywordBenchmarkCacheDao {
    override fun getByKey(key: String): com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity? {
        // Use Room DAO in real implementation
        return null
    }
    
    override fun insert(entity: com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity) {
        // Use Room DAO in real implementation
    }
}