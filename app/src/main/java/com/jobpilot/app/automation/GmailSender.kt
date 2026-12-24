package com.jobpilot.app.automation

import android.util.Base64
import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.repo.JobPilotRepository
import com.jobpilot.app.automation.EmailRecipientValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * Sends application emails (with MIME multipart/mixed PDF attachment) and approved referral
 * emails via Gmail REST API using strictly `gmail.send` OAuth scope.
 * Enforces configurable daily email cap and explicit referral approval before sending.
 */
class GmailSender(
    private val httpClient: OkHttpClient,
    private val repository: JobPilotRepository,
    private val gmailAuthManager: GmailAuthManager,
    private val json: Json
) {
    /**
     * Sends a tailored application email with its 1-page PDF attachment.
     */
    suspend fun sendApplicationEmail(application: ApplicationEntity): Result<Unit> = withContext(Dispatchers.IO) {
        if (!repository.canSendEmail()) {
            return@withContext Result.failure(
                IllegalStateException("Daily email cap reached. Increase the cap in Profile -> Job Preferences or wait until tomorrow.")
            )
        }

        val to = application.emailTo.trim()
        if (to.isBlank() || !to.contains("@")) {
            return@withContext Result.failure(IllegalArgumentException("Recipient email address is missing or invalid."))
        }
        if (EmailRecipientValidator.isBlocked(to)) {
            return@withContext Result.failure(
                IllegalArgumentException("Blocked recipient: '$to' is a job-board or generic role mailbox and cannot receive outreach.")
            )
        }

        val token = gmailAuthManager.fetchAccessToken().getOrElse { return@withContext Result.failure(it) }
        val pdfFile = application.tailoredPdfPath.takeIf { it.isNotBlank() }?.let { File(it) }
            ?.takeIf { it.exists() && it.isFile }

        val rawMime = buildMimeMessage(
            to = to,
            subject = application.emailSubject.ifBlank { "Application for role" },
            bodyText = application.emailBody,
            attachmentFile = pdfFile,
            attachmentFilename = application.tailoredPdfFilename.ifBlank { pdfFile?.name ?: "Resume.pdf" }
        )

        postRawGmailMessage(token, rawMime).getOrElse { return@withContext Result.failure(it) }

        repository.updateApplicationStage(application.jobId, JobStage.SENT)
        repository.recordEmailSent()
        Result.success(Unit)
    }

    /**
     * Sends a referral email ONLY if the user has explicitly approved it (`status == APPROVED`).
     */
    suspend fun sendApprovedReferral(referral: ReferralEntity): Result<Unit> = withContext(Dispatchers.IO) {
        if (referral.status != ReferralStatus.APPROVED.name) {
            return@withContext Result.failure(
                IllegalStateException("Referral must be explicitly approved by you before sending.")
            )
        }
        if (!repository.canSendEmail()) {
            return@withContext Result.failure(
                IllegalStateException("Daily email cap reached. Increase the cap in Profile -> Job Preferences or wait until tomorrow.")
            )
        }

        val to = referral.contactEmail.trim()
        if (to.isBlank() || !to.contains("@")) {
            return@withContext Result.failure(IllegalArgumentException("Referral contact email is missing or invalid."))
        }
        if (EmailRecipientValidator.isBlocked(to)) {
            return@withContext Result.failure(
                IllegalArgumentException("Blocked recipient: '$to' is a job-board or generic role mailbox and cannot receive outreach.")
            )
        }

        val token = gmailAuthManager.fetchAccessToken().getOrElse { return@withContext Result.failure(it) }
        val rawMime = buildMimeMessage(
            to = to,
            subject = referral.draftSubject.ifBlank { "Referral inquiry: ${referral.role}" },
            bodyText = referral.draftMessage,
            attachmentFile = null,
            attachmentFilename = ""
        )

        val sendResult = postRawGmailMessage(token, rawMime)
            .getOrElse { return@withContext Result.failure(it) }
        val (messageId, threadId) = sendResult

        repository.markReferralSentWithIds(
            id = referral.id,
            threadId = threadId,
            messageId = messageId,
            sentToEmail = to,
            companyDomain = to.substringAfter('@', "").trim(),
            sentAt = System.currentTimeMillis()
        )
        repository.recordEmailSent()
        Result.success(Unit)
    }

    /**
     * Sends the raw MIME message and returns the Gmail-assigned [messageId] and [threadId]
     * so the sent outreach can be matched against inbound replies.
     */
    private fun postRawGmailMessage(accessToken: String, rawMime: String): Result<Pair<String, String>> {
        val rawEncoded = Base64.encodeToString(
            rawMime.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        val payload = buildJsonObject {
            put("raw", rawEncoded)
        }.toString()

        val request = Request.Builder()
            .url(GMAIL_SEND_ENDPOINT)
            .addHeader("Authorization", "Bearer $accessToken")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching {
                        json.parseToJsonElement(body).jsonObject["error"]?.jsonObject?.get("message")
                            ?.jsonPrimitive?.contentOrNull
                    }.getOrNull() ?: body.take(200)
                    return Result.failure(IOException("Gmail send failed (${response.code}): $detail"))
                }
                val sentId = runCatching {
                    json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                }.getOrDefault("")
                val threadId = runCatching {
                    json.parseToJsonElement(body).jsonObject["threadId"]?.jsonPrimitive?.contentOrNull.orEmpty()
                }.getOrDefault("")
                Result.success(sentId to threadId)
            }
        } catch (e: IOException) {
            Result.failure(IOException("Network error sending email via Gmail: ${e.message}", e))
        }
    }

    private fun buildMimeMessage(
        to: String,
        subject: String,
        bodyText: String,
        attachmentFile: File?,
        attachmentFilename: String
    ): String {
        val safeSubject = subject.replace("\r", "").replace("\n", " ").trim()
        val encodedSubject = "=?UTF-8?B?${Base64.encodeToString(safeSubject.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)}?="

        if (attachmentFile == null) {
            return buildString {
                append("To: ").append(to).append("\r\n")
                append("Subject: ").append(encodedSubject).append("\r\n")
                append("MIME-Version: 1.0\r\n")
                append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
                append("Content-Transfer-Encoding: 8bit\r\n\r\n")
                append(bodyText.replace("\r\n", "\n").replace("\n", "\r\n"))
            }
        }

        val boundary = "jobpilot_${UUID.randomUUID().toString().replace("-", "")}"
        val attachmentBase64 = Base64.encodeToString(attachmentFile.readBytes(), Base64.DEFAULT)
            .replace("\n", "\r\n")

        return buildString {
            append("To: ").append(to).append("\r\n")
            append("Subject: ").append(encodedSubject).append("\r\n")
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: multipart/mixed; boundary=\"").append(boundary).append("\"\r\n\r\n")

            append("--").append(boundary).append("\r\n")
            append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
            append("Content-Transfer-Encoding: 8bit\r\n\r\n")
            append(bodyText.replace("\r\n", "\n").replace("\n", "\r\n"))
            append("\r\n\r\n")

            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/pdf; name=\"").append(attachmentFilename).append("\"\r\n")
            append("Content-Disposition: attachment; filename=\"").append(attachmentFilename).append("\"\r\n")
            append("Content-Transfer-Encoding: base64\r\n\r\n")
            append(attachmentBase64)
            if (!attachmentBase64.endsWith("\r\n")) append("\r\n")
            append("--").append(boundary).append("--\r\n")
        }
    }

    companion object {
        private const val GMAIL_SEND_ENDPOINT = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
