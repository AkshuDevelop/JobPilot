package com.jobpilot.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.model.RoleMode

@Entity(
    tableName = "jobs",
    indices = [
        Index(value = ["normalizedUrlHash"], unique = true),
        Index(value = ["matchScore"]),
        Index(value = ["createdAt"]),
        Index(value = ["isSaved"]),
        Index(value = ["validityStatus"]),
        Index(value = ["updatedAt"])
    ]
)
data class JobEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val normalizedUrlHash: String,
    val title: String,
    val company: String,
    val location: String,
    val source: String,
    val url: String,
    val description: String,
    /** -1 indicates the job has not been scored by Gemini yet. */
    val matchScore: Int = -1,
    val matchRationale: String = "",
    val roleMode: String = RoleMode.FULL_TIME.name,
    val isRemote: Boolean = false,
    val isNcr: Boolean = false,
    val isSaved: Boolean = false,
    val hasRedFlags: Boolean = false,
    val redFlagsJson: String = "[]",
    val validityStatus: String = "CAUTION",
    val contactEmail: String = "",
    val contactName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "applications",
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["jobId"], unique = true),
        Index(value = ["stage"])
    ]
)
data class ApplicationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val jobId: Long,
    val stage: String = JobStage.READY.name,
    val tailoredPdfPath: String = "",
    val tailoredPdfFilename: String = "",
    val tailoredJson: String = "",
    val keywordsMatchedJson: String = "[]",
    val keywordsGapsJson: String = "[]",
    val changeLogJson: String = "[]",
    val redFlagsJson: String = "[]",
    val emailSubject: String = "",
    val emailBody: String = "",
    val emailTo: String = "",
    val sentAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "referrals",
    indices = [
        Index(value = ["jobId"]),
        Index(value = ["status"])
    ]
)
data class ReferralEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val jobId: Long? = null,
    val personName: String = "",
    val company: String = "",
    val role: String = "",
    val contactEmail: String = "",
    val linkedInUrl: String = "",
    val draftSubject: String = "",
    val draftMessage: String = "",
    val status: String = ReferralStatus.PENDING.name,
    /** Gmail thread id of the sent outreach (captured at send time). */
    val threadId: String = "",
    /** Gmail message id of the sent outreach (captured at send time). */
    val messageId: String = "",
    /** Normalized recipient email used for reply matching. */
    val sentToEmail: String = "",
    /** Domain of the recipient (used for domain-level reply matching). */
    val companyDomain: String = "",
    /** SENT / REPLIED / REPLIED_IN_SPAM / BOUNCED / AUTO_REPLY / FOLLOW_UP_DUE (empty until sent). */
    val replyStatus: String = "",
    /** Latest inbound reply snippet for UI display. */
    val replySnippet: String = "",
    /** Timestamp when the latest reply status/snippet was updated. */
    val replyUpdatedAt: Long = 0L,
    val sentAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** "USER" or "ASSISTANT" */
    val role: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "resume_profile")
data class ResumeProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val linkedInUrl: String = "",
    val githubUrl: String = "",
    val portfolioUrl: String = "",
    val rawText: String = "",
    val parsedJson: String = "",
    val sourceFileName: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "keyword_benchmark_cache")
data class KeywordBenchmarkCacheEntity(
    @PrimaryKey
    val roleKey: String,
    val roleTitle: String,
    val mustHaveJson: String = "[]",
    val preferredJson: String = "[]",
    val verbPhrasesJson: String = "[]",
    val sourceUrlsJson: String = "[]",
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "platform_alerts",
    indices = [
        Index(value = ["platform"]),
        Index(value = ["receivedAt"]),
        Index(value = ["externalId"])
    ]
)
data class PlatformAlertEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val externalId: String = "",
    val platform: String = "",
    val source: String = "EMAIL",
    val sender: String = "",
    val subject: String = "",
    val snippet: String = "",
    val unreadCount: Int = 0,
    val isSpam: Boolean = false,
    val isRead: Boolean = false,
    val receivedAt: Long = System.currentTimeMillis()
)
