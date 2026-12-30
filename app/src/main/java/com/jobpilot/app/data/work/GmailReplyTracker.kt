package com.jobpilot.app.data.work

import android.content.Context
import androidx.work.BackoffPolicy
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
import com.jobpilot.app.automation.validation.BoundaryResult
import com.jobpilot.app.automation.validation.Clock
import com.jobpilot.app.automation.validation.GmailClient
import com.jobpilot.app.automation.validation.GmailMessageSummary
import com.jobpilot.app.automation.validation.SystemClock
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
            val result = checkReplies(
                httpClient = httpClient,
                token = gmailToken,
                repository = repository,
                userEmail = container.keyVault.gmailAccountEmail,
                clock = SystemClock
            )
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
     * message via [GmailClient] ([OkHttpGmailClient] in production), and matches against sent
     * referrals, sent applications, and known job platforms.
     */
    private suspend fun checkReplies(
        httpClient: OkHttpClient,
        token: String,
        repository: JobPilotRepository,
        userEmail: String,
        gmailClient: GmailClient? = null,
        clock: Clock = SystemClock
    ): CheckResult = withContext(Dispatchers.IO) {
        val changedReferrals = mutableListOf<ReferralEntity>()
        val updatedReferralStatuses = mutableMapOf<Long, String>()
        val newAlerts = mutableListOf<PlatformAlertEntity>()
        val now = clock.nowMs()

        val sentReferrals = repository.getSentReferralsForTracking()
        val sentApps = repository.getSentApplicationsForTracking()

        val fetchedMessages: List<FetchedGmailMessage> = if (gmailClient != null) {
            when (val res = gmailClient.listRecentMessages(query = "", maxResults = 40, includeSpamTrash = true)) {
                is BoundaryResult.Ok -> res.value.map { FetchedGmailMessage(summary = it) }
                is BoundaryResult.Err -> emptyList()
            }
        } else {
            val client = OkHttpGmailClient(httpClient, token)
            client.fetchMessagesWithHeaders(maxResults = 40, includeSpamTrash = true)
        }

        for (fetched in fetchedMessages) {
            val msg = fetched.summary
            val msgId = msg.id
            val threadId = msg.threadId
            val snippet = msg.snippet.trim()
            val inReplyTo = fetched.inReplyTo
            val references = fetched.references
            val from = msg.from
            val subject = msg.subject
            val isSpam = msg.isSpam

            // Ignore own sent emails so they are never treated as inbound replies or alerts.
            val classification = classifyInboundMessage(
                from = from,
                subject = subject,
                snippet = snippet,
                isSpam = isSpam,
                userEmail = userEmail
            ) ?: continue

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
                val priorStatus = updatedReferralStatuses[matchedReferral.id]
                val canUpgradeToHumanReply = priorStatus != null &&
                    !ReferralStatus.isHumanReply(priorStatus) &&
                    ReferralStatus.isHumanReply(classification)
                val shouldUpdate = (priorStatus == null && classification != matchedReferral.replyStatus) ||
                    canUpgradeToHumanReply
                if (shouldUpdate) {
                    repository.updateReferralReply(
                        referralId = matchedReferral.id,
                        replyStatus = classification,
                        replySnippet = snippet,
                        replyUpdatedAt = now
                    )
                    updatedReferralStatuses[matchedReferral.id] = classification
                    if (ReferralStatus.isHumanReply(classification)) {
                        changedReferrals.add(
                            matchedReferral.copy(
                                replyStatus = classification,
                                replySnippet = snippet.take(500),
                                replyUpdatedAt = now
                            )
                        )
                    }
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

        // Follow-up pass: mark overdue SENT referrals as FOLLOW_UP_DUE without overwriting
        // replies, bounces, or auto-replies.
        for (ref in sentReferrals) {
            if (ref.id in updatedReferralStatuses) continue
            val sentAtMs = ref.sentAt ?: 0L
            if (isFollowUpDue(ref.replyStatus, sentAtMs, now)) {
                repository.updateReferralReply(
                    referralId = ref.id,
                    replyStatus = ReferralStatus.FOLLOW_UP_DUE.name,
                    replySnippet = ref.replySnippet,
                    replyUpdatedAt = now
                )
                updatedReferralStatuses[ref.id] = ReferralStatus.FOLLOW_UP_DUE.name
            }
        }

        CheckResult(
            updatedReferrals = changedReferrals,
            newPlatformAlerts = newAlerts
        )
    }

    internal data class FetchedGmailMessage(
        val summary: GmailMessageSummary,
        val inReplyTo: String = "",
        val references: String = ""
    )

    /**
     * Production [GmailClient] adapter backed by OkHttp and the Gmail REST API (`gmail.readonly`).
     */
    internal class OkHttpGmailClient(
        private val httpClient: OkHttpClient,
        private val token: String
    ) : GmailClient {

        override suspend fun listRecentMessages(
            query: String,
            maxResults: Int,
            includeSpamTrash: Boolean
        ): BoundaryResult<List<GmailMessageSummary>> = runCatching {
            fetchMessagesWithHeaders(maxResults = maxResults, includeSpamTrash = includeSpamTrash)
                .map { it.summary }
        }.fold(
            onSuccess = { BoundaryResult.Ok(it) },
            onFailure = { e ->
                BoundaryResult.Err(
                    code = "GMAIL_FETCH_ERROR",
                    message = e.message.orEmpty().ifBlank { "Failed to list Gmail messages" },
                    retryable = true
                )
            }
        )

        override suspend fun sendMessage(
            to: String,
            subject: String,
            body: String
        ): BoundaryResult<String> = BoundaryResult.Err(
            code = "READONLY_SCOPE",
            message = "GmailReplyTracker uses gmail.readonly scope",
            retryable = false
        )

        suspend fun fetchMessagesWithHeaders(
            maxResults: Int = 40,
            includeSpamTrash: Boolean = true
        ): List<FetchedGmailMessage> = withContext(Dispatchers.IO) {
            val messageIds = (
                listMessages("INBOX", maxResults, includeSpamTrash) +
                    listMessages("SPAM", maxResults, includeSpamTrash)
                ).distinct()

            val results = mutableListOf<FetchedGmailMessage>()
            for (msgId in messageIds) {
                val full = getMessage(msgId) ?: continue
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
                val receivedAt = full.optString("internalDate", "").toLongOrNull() ?: 0L

                results.add(
                    FetchedGmailMessage(
                        summary = GmailMessageSummary(
                            id = msgId,
                            threadId = threadId,
                            from = from,
                            subject = subject,
                            snippet = snippet,
                            isSpam = isSpam,
                            receivedAtMs = receivedAt
                        ),
                        inReplyTo = inReplyTo,
                        references = references
                    )
                )
            }
            results
        }

        private suspend fun listMessages(
            label: String,
            maxResults: Int,
            includeSpamTrash: Boolean
        ): List<String> = withContext(Dispatchers.IO) {
            val url = "https://gmail.googleapis.com/gmail/v1/users/me/messages?" +
                "includeSpamTrash=$includeSpamTrash&labelIds=$label&maxResults=$maxResults"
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

        private suspend fun getMessage(messageId: String): JSONObject? = withContext(Dispatchers.IO) {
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

        private fun headerValue(headers: JSONArray, name: String): String {
            for (i in 0 until headers.length()) {
                val obj = headers.optJSONObject(i) ?: continue
                if (obj.optString("name", "").equals(name, ignoreCase = true)) {
                    return obj.optString("value", "")
                }
            }
            return ""
        }

        private fun optString(obj: JSONObject, key: String, default: String): String =
            if (obj.isNull(key)) default else obj.optString(key, default)
    }

    private fun extractEmailDomain(raw: String): String {
        val cleaned = extractEmailAddress(raw)
        val at = cleaned.indexOf('@')
        if (at < 0 || at == cleaned.lastIndex) return ""
        return cleaned.substring(at + 1).trim()
    }

    companion object {
        private const val UNIQUE_ONE_TIME_NAME = "jobpilot_reply_check"
        private const val UNIQUE_PERIODIC_NAME = "jobpilot_reply_tracker_periodic"
        private const val PERIODIC_INTERVAL_MINUTES = 90L
        private const val MS_PER_DAY = 86_400_000L

        private val BOUNCE_MARKERS = listOf(
            "mailer-daemon",
            "postmaster@",
            "delivery status notification",
            "undeliverable",
            "address not found",
            "550 5.1.1",
            "recipient rejected"
        )

        private val AUTO_REPLY_MARKERS = listOf(
            "out of office",
            "automatic reply",
            "auto-reply",
            "on vacation",
            "away from office",
            "will respond when i return"
        )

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
         * [ExistingPeriodicWorkPolicy.KEEP], [NetworkType.CONNECTED], battery-not-low constraint,
         * and exponential retry backoff.
         */
        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            val request = PeriodicWorkRequestBuilder<GmailReplyTracker>(
                PERIODIC_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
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
         * Pure, JVM-testable classifier for inbound Gmail messages:
         *  - `null` when sent by the user's own address (`userEmail` matches `from`)
         *  - `BOUNCED` for bounce / delivery failure notices
         *  - `AUTO_REPLY` for out-of-office / automatic replies
         *  - `REPLIED_IN_SPAM` when labeled `SPAM`
         *  - `REPLIED` otherwise
         */
        fun classifyInboundMessage(
            from: String,
            subject: String,
            snippet: String,
            isSpam: Boolean,
            userEmail: String
        ): String? {
            val normalizedUser = extractEmailAddress(userEmail)
            val normalizedFrom = extractEmailAddress(from)
            if (normalizedUser.isNotBlank() && normalizedFrom == normalizedUser) {
                return null
            }

            val combined = "$from\n$subject\n$snippet".lowercase(Locale.US)
            if (BOUNCE_MARKERS.any { combined.contains(it) }) {
                return ReferralStatus.BOUNCED.name
            }
            if (AUTO_REPLY_MARKERS.any { combined.contains(it) }) {
                return ReferralStatus.AUTO_REPLY.name
            }
            if (isSpam) {
                return ReferralStatus.REPLIED_IN_SPAM.name
            }
            return ReferralStatus.REPLIED.name
        }

        /**
         * Pure, JVM-testable check returning true when a referral is still in `SENT` status
         * and at least [daysThreshold] days have elapsed since [sentAtMs].
         */
        fun isFollowUpDue(
            replyStatus: String,
            sentAtMs: Long,
            nowMs: Long,
            daysThreshold: Long = 5L
        ): Boolean {
            if (!replyStatus.equals(ReferralStatus.SENT.name, ignoreCase = true)) return false
            if (sentAtMs <= 0L) return false
            return nowMs - sentAtMs >= daysThreshold * MS_PER_DAY
        }

        /**
         * Pure, JVM-testable batch evaluation using [GmailClient] and [Clock] boundaries.
         * Classifies inbound replies (ignoring self-sent, detecting bounces/auto-replies/spam,
         * allowing a later human reply to upgrade an auto-reply/bounce) and marks overdue `SENT`
         * referrals as `FOLLOW_UP_DUE` without overwriting replies/bounces/auto-replies.
         */
        internal suspend fun pollWithBoundaries(
            gmailClient: GmailClient,
            sentReferrals: List<ReferralEntity>,
            userEmail: String,
            clock: Clock = SystemClock,
            maxResults: Int = 40
        ): BoundaryResult<List<Pair<ReferralEntity, String>>> {
            val now = clock.nowMs()
            val messages = when (
                val res = gmailClient.listRecentMessages(
                    query = "",
                    maxResults = maxResults,
                    includeSpamTrash = true
                )
            ) {
                is BoundaryResult.Ok -> res.value
                is BoundaryResult.Err -> return res
            }

            val updatesById = mutableMapOf<Long, Pair<ReferralEntity, String>>()
            for (msg in messages) {
                val classification = classifyInboundMessage(
                    from = msg.from,
                    subject = msg.subject,
                    snippet = msg.snippet,
                    isSpam = msg.isSpam,
                    userEmail = userEmail
                ) ?: continue

                val matched = sentReferrals.firstOrNull { ref ->
                    replyMatches(
                        msgThreadId = msg.threadId,
                        inReplyTo = "",
                        references = "",
                        from = msg.from,
                        refThreadId = ref.threadId,
                        refMessageId = ref.messageId,
                        refCompanyDomain = ref.companyDomain
                    )
                } ?: continue

                val prior = updatesById[matched.id]?.second
                val canUpgradeToHumanReply = prior != null &&
                    !ReferralStatus.isHumanReply(prior) &&
                    ReferralStatus.isHumanReply(classification)
                if ((prior == null && classification != matched.replyStatus) || canUpgradeToHumanReply) {
                    updatesById[matched.id] = matched.copy(
                        replyStatus = classification,
                        replySnippet = msg.snippet.take(500),
                        replyUpdatedAt = now
                    ) to classification
                }
            }

            for (ref in sentReferrals) {
                if (ref.id in updatesById) continue
                if (isFollowUpDue(ref.replyStatus, ref.sentAt ?: 0L, now)) {
                    updatesById[ref.id] = ref.copy(
                        replyStatus = ReferralStatus.FOLLOW_UP_DUE.name,
                        replyUpdatedAt = now
                    ) to ReferralStatus.FOLLOW_UP_DUE.name
                }
            }

            return BoundaryResult.Ok(updatesById.values.toList())
        }

        private fun extractEmailAddress(raw: String): String {
            return raw.substringAfter('<', raw)
                .substringBefore('>')
                .trim()
                .trim('"')
                .lowercase(Locale.US)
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
