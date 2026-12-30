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
import com.jobpilot.app.data.db.PlatformAlertEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.repo.JobPilotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that polls the Gmail API (Inbox + Spam, `includeSpamTrash=true`) for:
 *   (a) replies to sent referrals (updates replyStatus, replySnippet, replyUpdatedAt)
 *   (b) replies matching sent applications (by `emailTo` domain or subject)
 *   (c) platform alert emails from Internshala, LinkedIn, Naukri, Wellfound, Unstop, Instahyre
 *
 * Requires the `gmail.readonly` OAuth scope. If the user has not granted `gmail.readonly`,
 * token acquisition fails gracefully and the worker silently skips — no crash, no data loss.
 */
class GmailReplyTracker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    data class CheckResult(
        val updatedReferrals: List<ReferralEntity> = emptyList(),
        val newPlatformAlerts: List<PlatformAlertEntity> = emptyList()
    )

    override suspend fun doWork(): Result {
        val app = applicationContext as? JobPilotApplication ?: return Result.failure()
        val container = app.container
        val repository: JobPilotRepository = container.repository

        val settings = container.preferences.getSettingsSnapshot()
        if (!settings.autoScanEnabled) {
            return Result.success()
        }

        return runCatching {
            val tokenResult = container.gmailAuthManager.fetchReadonlyAccessToken()
            val gmailToken = tokenResult.getOrNull() ?: return@runCatching Result.success()

            val httpClient = container.httpClient
            val result = checkReplies(httpClient, gmailToken, repository)
            if (result.updatedReferrals.isNotEmpty()) {
                JobNotificationHelper.ensureReplyChannel(applicationContext)
                JobNotificationHelper.notifyNewReply(applicationContext, result.updatedReferrals)
            }
            if (result.newPlatformAlerts.isNotEmpty()) {
                JobNotificationHelper.ensureReplyChannel(applicationContext)
                JobNotificationHelper.notifyPlatformMessages(applicationContext, result.newPlatformAlerts)
            }
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    /**
     * Lists INBOX + SPAM message ids (`includeSpamTrash=true`, `maxResults=40`), fetches each
     * message, and matches against sent referrals, sent applications, and known job platforms.
     */
    private suspend fun checkReplies(
        httpClient: OkHttpClient,
        token: String,
        repository: JobPilotRepository
    ): CheckResult = withContext(Dispatchers.IO) {
        val changedReferrals = mutableListOf<ReferralEntity>()
        val newAlerts = mutableListOf<PlatformAlertEntity>()
        val now = System.currentTimeMillis()

        val sentReferrals = repository.getSentReferralsForTracking()
        val sentApps = repository.getSentApplicationsForTracking()

        val messageIds = (listMessages(httpClient, token, "INBOX") +
            listMessages(httpClient, token, "SPAM")).distinct()

        for (msgId in messageIds) {
            val full = getMessage(httpClient, token, msgId) ?: continue

            val threadId = optString(full, "threadId", "")
            val snippet = optString(full, "snippet", "").trim()
            val payload = full.optJSONObject("payload")
            val headers = payload?.optJSONArray("headers") ?: JSONArray()
            val inReplyTo = headerValue(headers, "In-Reply-To")
            val references = headerValue(headers, "References")
            val from = headerValue(headers, "From")
            val subject = headerValue(headers, "Subject")
            val labelIds = full.optJSONArray("labelIds")
            val isSpam = labelIds != null &&
                (0 until labelIds.length()).any { labelIds.optString(it) == "SPAM" }

            // (a) Match sent referrals
            val matchedReferral = sentReferrals.firstOrNull { ref ->
                replyMatches(
                    msgThreadId = threadId,
                    inReplyTo = inReplyTo,
                    references = references,
                    from = from,
                    refThreadId = ref.threadId,
                    refMessageId = ref.messageId,
                    refCompanyDomain = ref.companyDomain
                )
            }
            if (matchedReferral != null) {
                val newStatus = classifyReply(isSpam)
                if (newStatus.isNotBlank() && newStatus != matchedReferral.replyStatus) {
                    repository.updateReferralReply(
                        referralId = matchedReferral.id,
                        replyStatus = newStatus,
                        replySnippet = snippet,
                        replyUpdatedAt = now
                    )
                    changedReferrals.add(
                        matchedReferral.copy(
                            replyStatus = newStatus,
                            replySnippet = snippet.take(500),
                            replyUpdatedAt = now
                        )
                    )
                }
                continue
            }

            // (b) Match sent applications by emailTo domain or subject
            val fromDomain = extractEmailDomain(from)
            val matchedApp = sentApps.firstOrNull { app ->
                val targetDomain = extractEmailDomain(app.emailTo)
                val domainMatch = targetDomain.isNotBlank() &&
                    targetDomain !in GENERIC_EMAIL_DOMAINS &&
                    fromDomain == targetDomain
                val subjectClean = app.emailSubject.trim()
                val subjectMatch = subjectClean.length >= 6 &&
                    subject.contains(subjectClean, ignoreCase = true)
                domainMatch || subjectMatch
            }
            if (matchedApp != null) {
                val alert = PlatformAlertEntity(
                    externalId = "gmail-app-$msgId",
                    platform = "Application Reply",
                    source = "EMAIL",
                    sender = from.take(180),
                    subject = subject.take(240),
                    snippet = snippet.take(500),
                    unreadCount = 1,
                    isSpam = isSpam,
                    isRead = false,
                    receivedAt = now
                )
                if (repository.insertPlatformAlertIfNew(alert)) {
                    newAlerts.add(alert)
                }
                continue
            }

            // (c) Match job platform alert emails
            val platform = classifyPlatformSender(from)
            if (platform != null) {
                val alert = PlatformAlertEntity(
                    externalId = "gmail-platform-$msgId",
                    platform = platform,
                    source = "EMAIL",
                    sender = from.take(180),
                    subject = subject.take(240),
                    snippet = snippet.take(500),
                    unreadCount = 1,
                    isSpam = isSpam,
                    isRead = false,
                    receivedAt = now
                )
                if (repository.insertPlatformAlertIfNew(alert)) {
                    newAlerts.add(alert)
                }
            }
        }

        CheckResult(
            updatedReferrals = changedReferrals,
            newPlatformAlerts = newAlerts
        )
    }

    /** Classifies an inbound message into a reply status based on spam label. */
    private fun classifyReply(isSpam: Boolean): String {
        if (isSpam) return ReferralStatus.REPLIED_IN_SPAM.name
        return ReferralStatus.REPLIED.name
    }

    /** Lists message ids for a given label (INBOX or SPAM). */
    private suspend fun listMessages(httpClient: OkHttpClient, token: String, label: String): List<String> {
        return withContext(Dispatchers.IO) {
            val url = "https://gmail.googleapis.com/gmail/v1/users/me/messages?" +
                "includeSpamTrash=true&labelIds=$label&maxResults=40"
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            val ids = mutableListOf<String>()
            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return@use
                val body = response.body?.string().orEmpty()
                val root = runCatching { JSONObject(body) }.getOrNull() ?: return@use
                val array = root.optJSONArray("messages") ?: return@use
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.optString("id")?.let { ids.add(it) }
                }
            }
            ids
        }
    }

    /** Fetches a single full Gmail message (with headers). */
    private suspend fun getMessage(httpClient: OkHttpClient, token: String, messageId: String): JSONObject? {
        return withContext(Dispatchers.IO) {
            val url = "https://gmail.googleapis.com/gmail/v1/users/me/messages/$messageId"
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                runCatching { JSONObject(body) }.getOrNull()
            }
        }
    }

    private fun headerValue(headers: JSONArray, name: String): String {
        for (i in 0 until headers.length()) {
            val obj = headers.optJSONObject(i) ?: continue
            if (obj.optString("name", "").equals(name, ignoreCase = true)) {
                return obj.optString("value", "")
            }
        }
        return ""
    }

    private fun extractEmailDomain(raw: String): String {
        val cleaned = raw.substringAfter('<', raw).substringBefore('>').trim().lowercase(Locale.US)
        val at = cleaned.indexOf('@')
        if (at < 0 || at == cleaned.lastIndex) return ""
        return cleaned.substring(at + 1).trim()
    }

    private fun optString(obj: JSONObject, key: String, default: String): String =
        if (obj.isNull(key)) default else obj.optString(key, default)

    companion object {
        private const val UNIQUE_ONE_TIME_NAME = "jobpilot_reply_check"
        private const val UNIQUE_PERIODIC_NAME = "jobpilot_reply_tracker_periodic"
        private const val PERIODIC_INTERVAL_MINUTES = 90L

        private val PLATFORM_SENDER_DOMAINS = listOf(
            "internshala.com" to "Internshala",
            "linkedin.com" to "LinkedIn",
            "naukri.com" to "Naukri",
            "wellfound.com" to "Wellfound",
            "unstop.com" to "Unstop",
            "instahyre.com" to "Instahyre"
        )

        private val GENERIC_EMAIL_DOMAINS = setOf(
            "gmail.com", "googlemail.com", "yahoo.com", "outlook.com",
            "hotmail.com", "icloud.com", "proton.me", "protonmail.com"
        )

        /**
         * Schedules a 90-minute periodic reply and platform-alert check using
         * [ExistingPeriodicWorkPolicy.KEEP] and [NetworkType.CONNECTED].
         */
        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<GmailReplyTracker>(
                PERIODIC_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }

        /**
         * Enqueues a one-time reply-check work request. Called from [JobScanWorker] after each
         * scan so replies are polled immediately in addition to the periodic schedule.
         */
        fun enqueueReplyCheck(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<GmailReplyTracker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    UNIQUE_ONE_TIME_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
        }

        /**
         * Pure, JVM-testable helper classifying a sender header into a known job platform
         * display name (`Internshala`, `LinkedIn`, `Naukri`, `Wellfound`, `Unstop`, `Instahyre`),
         * or `null` when unrelated.
         */
        fun classifyPlatformSender(from: String): String? {
            if (from.isBlank()) return null
            val lower = from.lowercase(Locale.US)
            val candidate = lower.substringAfter('<', lower).substringBefore('>').trim()
            val domain = if ('@' in candidate) candidate.substringAfter('@').trim() else lower
            for ((knownDomain, label) in PLATFORM_SENDER_DOMAINS) {
                if (domain == knownDomain || domain.endsWith(".$knownDomain") ||
                    lower.contains("@$knownDomain") || lower.contains(".$knownDomain>")
                ) {
                    return label
                }
            }
            return null
        }

        /**
         * Pure, JVM-testable reply match: true when an inbound Gmail message belongs to a sent
         * referral (thread id match, message id in In-Reply-To/References, or same domain).
         */
        fun replyMatches(
            msgThreadId: String,
            inReplyTo: String,
            references: String,
            from: String,
            refThreadId: String,
            refMessageId: String,
            refCompanyDomain: String
        ): Boolean {
            if (refThreadId.isNotBlank() && refThreadId == msgThreadId) return true
            if (refMessageId.isNotBlank()) {
                val irt = inReplyTo.lowercase(Locale.US)
                val refs = references.lowercase(Locale.US)
                val mid = refMessageId.lowercase(Locale.US)
                if (irt.contains(mid) || refs.contains(mid)) return true
            }
            if (refCompanyDomain.isNotBlank() && from.contains("@$refCompanyDomain", ignoreCase = true)) return true
            return false
        }
    }
}
