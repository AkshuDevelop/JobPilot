package com.jobpilot.app.data.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.jobpilot.app.JobPilotApplication
import com.jobpilot.app.data.repo.JobPilotRepository
import com.jobpilot.app.data.model.ReferralStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that polls the Gmail API (Inbox + Spam, `includeSpamTrash=true`) for replies
 * to sent referrals and updates each referral's [replyStatus].
 *
 * Matching strategy (in priority order):
 *   1. Gmail threadId == referral.threadId
 *   2. Referral messageId appears in the inbound message's In-Reply-To / References headers
 *   3. Inbound From domain == referral.companyDomain
 *
 * Replies already recorded (same replyStatus) are skipped. Newly detected replies trigger a
 * high-priority notification via [JobNotificationHelper.notifyNewReply].
 *
 * Requires the `gmail.readonly` OAuth scope. If the user has only granted `gmail.send` (the
 * default), token acquisition fails gracefully and the worker silently skips — no crash, no data
 * loss. Re-auth in Profile -> Gmail OAuth to enable reply tracking.
 */
class GmailReplyTracker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? JobPilotApplication ?: return Result.failure()
        val container = app.container
        val repository: JobPilotRepository = container.repository

        val settings = container.preferences.getSettingsSnapshot()
        if (!settings.autoScanEnabled) {
            return Result.success()
        }

        return runCatching {
            // Gmail readonly token — if the scope was never granted, skip gracefully.
            val gmailToken = try {
                fetchReadonlyToken(applicationContext)
            } catch (e: Exception) {
                return@runCatching Result.success()
            }

            val httpClient = OkHttpClient()
            val updated = checkReplies(httpClient, gmailToken, repository)
            if (updated.isNotEmpty()) {
                JobNotificationHelper.ensureReplyChannel(applicationContext)
                JobNotificationHelper.notifyNewReply(applicationContext, updated)
            }
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    /**
     * Acquires an OAuth token with the `gmail.readonly` scope so the worker can list/read
     * inbox and spam messages. Throws if the scope was never granted by the user.
     */
    @Throws(Exception::class)
    private suspend fun fetchReadonlyToken(context: Context): String = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)?.account
            ?: throw IllegalStateException("Gmail is not connected.")
        val scope = "oauth2:${READONLY_SCOPE}"
        GoogleAuthUtil.getToken(context, account, scope).takeIf { it.isNotBlank() }
            ?: throw IOException("Empty readonly token")
    }

    /**
     * Lists INBOX + SPAM message ids, fetches each full message, and matches them against
     * sent referrals. Returns the list of referrals whose replyStatus changed.
     */
    private suspend fun checkReplies(
        httpClient: OkHttpClient,
        token: String,
        repository: JobPilotRepository
    ): List<com.jobpilot.app.data.db.ReferralEntity> = withContext(Dispatchers.IO) {
        val changed = mutableListOf<com.jobpilot.app.data.db.ReferralEntity>()

        // All referrals that have been sent and carry a thread/message id for matching.
        val sentReferrals = repository.getSentReferralsForTracking()

        val messageIds = listMessages(httpClient, token, "INBOX") + listMessages(httpClient, token, "SPAM")
        for (msgId in messageIds.distinct()) {
            val full = getMessage(httpClient, token, msgId) ?: continue

            val threadId = optString(full, "threadId", "")
            val payload = full.optJSONObject("payload")
            val headers = payload?.optJSONArray("headers") ?: JSONArray()
            val inReplyTo = headerValue(headers, "In-Reply-To")
            val references = headerValue(headers, "References")
            val from = headerValue(headers, "From")
            val labelIds = full.optJSONArray("labelIds")
            val isSpam = labelIds != null && (0 until labelIds.length()).any { labelIds.optString(it) == "SPAM" }

            val matched = sentReferrals.firstOrNull { ref ->
                ref.threadId.isNotBlank() && ref.threadId == threadId ||
                    ref.messageId.isNotBlank() && (inReplyTo.contains(ref.messageId, ignoreCase = true) ||
                        references.contains(ref.messageId, ignoreCase = true)) ||
                    ref.companyDomain.isNotBlank() && from.contains("@${ref.companyDomain}", ignoreCase = true)
            } ?: continue

            val newStatus = classifyReply(isSpam)
            if (newStatus.isNotBlank() && newStatus != matched.replyStatus) {
                repository.updateReferralReplyStatus(matched.id, newStatus)
                changed.add(matched.copy(replyStatus = newStatus))
            }
        }
        changed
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
                "includeSpamTrash=true&labelIds=$label&maxResults=20"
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

    private fun optString(obj: JSONObject, key: String, default: String): String =
        if (obj.isNull(key)) default else obj.optString(key, default)

    companion object {
        private const val READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly"

        /**
         * Enqueues a one-time reply-check work request. Called from [JobScanWorker] after each
         * scan so replies are polled regularly without a separate periodic schedule.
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
                    "jobpilot_reply_check",
                    androidx.work.ExistingWorkPolicy.REPLACE,
                    request
                )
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
