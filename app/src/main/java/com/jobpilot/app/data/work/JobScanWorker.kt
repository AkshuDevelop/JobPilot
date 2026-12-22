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
            container.repository.scanAllSources()
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "jobpilot_periodic_scan"
        private const val ONE_TIME_WORK_NAME = "jobpilot_onetime_scan"

        private fun networkConstraints(): Constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun ensurePeriodicScan(context: Context, preferences: AppPreferences) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                val enabled = runCatching {
                    preferences.getSettingsSnapshot().autoScanEnabled
                }.getOrDefault(true)

                val workManager = WorkManager.getInstance(appContext)
                if (enabled) {
                    val request = PeriodicWorkRequestBuilder<JobScanWorker>(12, TimeUnit.HOURS)
                        .setConstraints(networkConstraints())
                        .build()
                    workManager.enqueueUniquePeriodicWork(
                        PERIODIC_WORK_NAME,
                        ExistingPeriodicWorkPolicy.KEEP,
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
