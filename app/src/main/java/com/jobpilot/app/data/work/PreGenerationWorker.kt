package com.jobpilot.app.data.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf

/**
 * Background worker that pre-generates tailored PDFs, email drafts, and autofill
 * answers for newly discovered qualifying jobs so Smart Apply opens instantaneously.
 */
class PreGenerationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val jobId = inputData.getLong(KEY_JOB_ID, -1L)
        if (jobId <= 0L) return Result.failure()

        val handler = preGenRunner ?: return Result.success()
        return runCatching {
            handler.invoke(applicationContext, jobId)
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 1) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_JOB_ID = "job_id"

        @Volatile
        var preGenRunner: (suspend (Context, Long) -> Unit)? = null

        fun enqueue(context: Context, jobIds: List<Long>) {
            val workManager = WorkManager.getInstance(context.applicationContext)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            jobIds.distinct().take(5).forEach { jobId ->
                val request = OneTimeWorkRequestBuilder<PreGenerationWorker>()
                    .setInputData(workDataOf(KEY_JOB_ID to jobId))
                    .setConstraints(constraints)
                    .build()
                workManager.enqueueUniqueWork(
                    "jobpilot_pregen_$jobId",
                    ExistingWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
