package com.jobpilot.automation

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jobpilot.JobPilotApplication
import com.jobpilot.data.network.GmailOAuthManager
import com.jobpilot.data.repository.ApplicationRepository
import kotlinx.coroutines.Dispatchers

class ApplicationAutomationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as JobPilotApplication
            val container = app.getContainer()
            
            val applicationRepository = container.applicationRepository
            val gmailOAuthManager = container.gmailOAuthManager
            val encryptedPrefsVault = container.encryptedPrefsVault

            // Check daily cap
            val today = java.time.LocalDate.now().toString()
            val sentToday = encryptedPrefsVault.getDailyApplicationCount(today)
            val dailyCap = container.userPreferencesRepository.getDailyApplicationCap().await()
            
            if (sentToday >= dailyCap) {
                return Result.success()
            }

            // Get segment to process from input data
            val segment = inputData.getString("segment") ?: "ready"
            
            // Send applications in segment
            val result = applicationRepository.sendAllInSegment(segment, gmailOAuthManager)
            
            result.onSuccess { sentCount ->
                // Success
            }
            
            result.onFailure { error ->
                // Log error but don't retry automatically
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "application_automation"
        const val INPUT_SEGMENT = "segment"
    }
}