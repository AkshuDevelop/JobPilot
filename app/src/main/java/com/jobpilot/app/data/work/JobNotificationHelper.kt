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
import com.jobpilot.app.data.db.PlatformAlertEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.JobValidityStatus
import com.jobpilot.app.data.model.ReferralStatus

object JobNotificationHelper {
    const val CHANNEL_ID = "jobpilot_new_jobs"
    private const val CHANNEL_NAME = "New Job Matches"
    private const val CHANNEL_DESC = "Alerts when fresh verified tech roles are discovered."
    private const val NOTIFICATION_ID = 4201

    const val CHANNEL_REPLY_ID = "jobpilot_reply_alerts"
    private const val CHANNEL_REPLY_NAME = "Referral Reply Alerts"
    private const val CHANNEL_REPLY_DESC = "High-priority alerts when a referral receives a reply (Inbox or Spam)."
    private const val NOTIFICATION_ID_REPLY = 4202
    private const val NOTIFICATION_ID_PLATFORM = 4203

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
        // Score >= 80 only: only notify about high-match jobs
        val highScoreJobs = newJobs.filter { it.matchScore >= 80 }
        if (highScoreJobs.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val sorted = highScoreJobs.sortedWith(
            compareByDescending<JobEntity> {
                it.validityStatus.equals(JobValidityStatus.VERIFIED.name, ignoreCase = true)
            }.thenByDescending { it.matchScore }
        )
        val top = sorted.take(3)
        val count = highScoreJobs.size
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

    fun ensureReplyChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_REPLY_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_REPLY_ID,
                    CHANNEL_REPLY_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_REPLY_DESC
                    enableLights(true)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Posts a high-priority notification when one or more referrals receive a reply.
     * Flags replies that landed in Spam with an explicit warning.
     */
    fun notifyNewReply(context: Context, referrals: List<ReferralEntity>) {
        if (referrals.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureReplyChannel(context)

        val spamCount = referrals.count { it.replyStatus.equals(ReferralStatus.REPLIED_IN_SPAM.name, ignoreCase = true) }
        val title = when {
            spamCount > 0 && referrals.size == 1 -> "Referral reply (Spam)"
            spamCount > 0 -> "${referrals.size} referral reply(s) - ${spamCount} in Spam"
            referrals.size == 1 -> "New referral reply"
            else -> "${referrals.size} new referral reply(s)"
        }

        val preview = referrals
            .map { ref ->
                val who = ref.sentToEmail.takeIf { it.isNotBlank() } ?: ref.contactEmail
                val subject = ref.draftSubject.ifBlank { "Referral" }
                val tag = if (ref.replyStatus.equals(ReferralStatus.REPLIED_IN_SPAM.name, ignoreCase = true)) " [SPAM]" else ""
                "• ${who ?: ref.company}: $subject$tag"
            }
            .joinToString("\n")

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REPLY_ID)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(title)
            .setContentText(preview.take(200))
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REPLY, notification)
        }
    }

    /**
     * Posts a grouped notification on [CHANNEL_REPLY_ID] for new platform email alerts
     * or unread portal inbox messages. Shows platform name, unread count / subject snippet,
     * and a `[SPAM]` badge when flagged as spam.
     */
    fun notifyPlatformMessages(context: Context, alerts: List<PlatformAlertEntity>) {
        if (alerts.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureReplyChannel(context)

        val spamCount = alerts.count { it.isSpam }
        val totalUnread = alerts.sumOf { if (it.unreadCount > 0) it.unreadCount else 1 }
        val title = when {
            alerts.size == 1 -> {
                val a = alerts.first()
                val spamTag = if (a.isSpam) " [SPAM]" else ""
                val countLabel = if (a.unreadCount > 1) " (${a.unreadCount} unread)" else ""
                "${a.platform}$countLabel$spamTag"
            }
            spamCount > 0 -> "$totalUnread platform alert(s) - $spamCount in Spam"
            else -> "$totalUnread new platform message(s)"
        }

        val preview = alerts.take(6).joinToString("\n") { alert ->
            val spamBadge = if (alert.isSpam) " [SPAM]" else ""
            val countBadge = if (alert.unreadCount > 1) " (${alert.unreadCount})" else ""
            val detail = alert.subject.ifBlank { alert.snippet }.ifBlank { "New message" }.take(120)
            "• ${alert.platform}$countBadge: $detail$spamBadge"
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REPLY_ID)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(title)
            .setContentText(preview.take(200))
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PLATFORM, notification)
        }
    }
}
