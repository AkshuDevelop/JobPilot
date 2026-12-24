package com.jobpilot.app.data.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jobpilot.app.JobPilotApplication
import com.jobpilot.app.data.prefs.AppPreferences
import com.jobpilot.app.data.work.GmailReplyTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class JobScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? JobPilotApplication ?: return Result.failure()
        val container = app.container

        val settings = container.preferences.getSettingsSnapshot()
        if (!settings.autoScanEnabled) {
            return Result.success()
        }

        return runCatching {
            val summary = container.repository.scanAllSources()
            val newJobs = container.repository.lastScanInsertedJobs
            if (newJobs.isNotEmpty()) {
                JobNotificationHelper.notifyNewJobs(applicationContext, newJobs)
            } else if (summary.insertedCount > 0) {
                val recent = summary.insertedJobIds.mapNotNull { container.repository.getJobById(it) }
                JobNotificationHelper.notifyNewJobs(applicationContext, recent)
            }
            // Poll Gmail (Inbox + Spam) for replies to sent referrals after every scan.
            GmailReplyTracker.enqueueReplyCheck(applicationContext)
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "jobpilot_periodic_scan"
        private const val ONE_TIME_WORK_NAME = "jobpilot_onetime_scan"
        private const val SCAN_INTERVAL_HOURS = 5L

        private fun networkConstraints(): Constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun ensurePeriodicScan(context: Context, preferences: AppPreferences) {
            val appContext = context.applicationContext
            JobNotificationHelper.ensureChannel(appContext)
            CoroutineScope(Dispatchers.IO).launch {
                val enabled = runCatching {
                    preferences.getSettingsSnapshot().autoScanEnabled
                }.getOrDefault(true)

                val workManager = WorkManager.getInstance(appContext)
                if (enabled) {
                    val request = PeriodicWorkRequestBuilder<JobScanWorker>(
                        SCAN_INTERVAL_HOURS,
                        TimeUnit.HOURS
                    )
                        .setConstraints(networkConstraints())
                        .build()
                    workManager.enqueueUniquePeriodicWork(
                        PERIODIC_WORK_NAME,
                        ExistingPeriodicWorkPolicy.UPDATE,
                        request
                    )
                } else {
                    workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
                }
            }
        }

        fun triggerOneTimeScan(context: Context) {
            val request = OneTimeWorkRequestBuilder<JobScanWorker>()
                .setConstraints(networkConstraints())
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    ONE_TIME_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
        }
    }
}
