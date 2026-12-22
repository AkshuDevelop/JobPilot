package com.jobpilot.app.data.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jobpilot.app.MainActivity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.JobValidityStatus

object JobNotificationHelper {
    const val CHANNEL_ID = "jobpilot_new_jobs"
    private const val CHANNEL_NAME = "New Job Matches"
    private const val CHANNEL_DESC = "Alerts when fresh verified tech roles are discovered."
    private const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun notifyNewJobs(context: Context, newJobs: List<JobEntity>) {
        if (newJobs.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val sorted = newJobs.sortedWith(
            compareByDescending<JobEntity> {
                it.validityStatus.equals(JobValidityStatus.VERIFIED.name, ignoreCase = true)
            }.thenByDescending { it.matchScore }
        )
        val top = sorted.take(3)
        val count = newJobs.size
        val topJob = top.first()

        val title = if (count == 1) {
            "Fresh match: ${topJob.title}"
        } else {
            "$count fresh roles landed on JobPilot"
        }

        val summaryLine = buildString {
            if (topJob.company.isNotBlank()) append(topJob.company) else append(topJob.source)
            if (topJob.location.isNotBlank()) append(" · ").append(topJob.location)
            if (topJob.matchScore >= 0) append(" · ").append(topJob.matchScore).append("% match")
        }

        val bigText = buildString {
            top.forEachIndexed { idx, job ->
                if (idx > 0) append('\n')
                append("• ").append(job.title)
                if (job.company.isNotBlank()) append(" — ").append(job.company)
                val extras = buildList {
                    if (job.location.isNotBlank()) add(job.location)
                    if (job.matchScore >= 0) add("${job.matchScore}%")
                    if (job.validityStatus.equals(JobValidityStatus.VERIFIED.name, ignoreCase = true)) {
                        add("Verified")
                    }
                }
                if (extras.isNotEmpty()) {
                    append(" (").append(extras.joinToString(" · ")).append(")")
                }
            }
            if (count > 3) {
                append("\n+${count - 3} more waiting in your feed")
            }
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(title)
            .setContentText(summaryLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
