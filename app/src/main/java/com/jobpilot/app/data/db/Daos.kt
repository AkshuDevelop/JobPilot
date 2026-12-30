package com.jobpilot.app.data.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class JobWithApplicationRelation(
    @Embedded val job: JobEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "jobId"
    )
    val application: ApplicationEntity?
)

@Dao
interface JobDao {
    @Transaction
    @Query("SELECT * FROM jobs ORDER BY createdAt DESC")
    fun observeJobsWithApplications(): Flow<List<JobWithApplicationRelation>>

    @Transaction
    @Query("SELECT * FROM jobs WHERE isSaved = 1 ORDER BY updatedAt DESC")
    fun observeSavedJobsWithApplications(): Flow<List<JobWithApplicationRelation>>

    @Transaction
    @Query("SELECT * FROM jobs WHERE id = :jobId LIMIT 1")
    fun observeJobWithApplication(jobId: Long): Flow<JobWithApplicationRelation?>

    @Transaction
    @Query("SELECT * FROM jobs WHERE id = :jobId LIMIT 1")
    suspend fun getJobWithApplication(jobId: Long): JobWithApplicationRelation?

    @Query("SELECT * FROM jobs ORDER BY createdAt DESC")
    fun observeAllJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs ORDER BY createdAt DESC")
    suspend fun getAllJobs(): List<JobEntity>

    @Query("SELECT * FROM jobs WHERE id = :jobId LIMIT 1")
    suspend fun getJobById(jobId: Long): JobEntity?

    @Query("SELECT * FROM jobs WHERE normalizedUrlHash = :hash LIMIT 1")
    suspend fun getByHash(hash: String): JobEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM jobs WHERE normalizedUrlHash = :hash)")
    suspend fun existsByHash(hash: String): Boolean

    @Query("SELECT * FROM jobs WHERE matchScore = -1 ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getUnscoredJobs(limit: Int = 20): List<JobEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(job: JobEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: JobEntity): Long

    @Update
    suspend fun update(job: JobEntity)

    @Query("UPDATE jobs SET isSaved = :isSaved, updatedAt = :updatedAt WHERE id = :jobId")
    suspend fun updateSaved(jobId: Long, isSaved: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM jobs WHERE id = :jobId")
    suspend fun deleteById(jobId: Long)

    @Query("SELECT COUNT(*) FROM jobs")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM jobs")
    suspend fun getTotalCount(): Int
}

@Dao
interface ApplicationDao {
    @Query("SELECT * FROM applications ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ApplicationEntity>>

    @Query("SELECT * FROM applications WHERE stage = :stage ORDER BY updatedAt DESC")
    fun observeByStage(stage: String): Flow<List<ApplicationEntity>>

    @Query("SELECT * FROM applications WHERE stage = 'SENT' ORDER BY updatedAt DESC")
    suspend fun getSentApplicationsForTracking(): List<ApplicationEntity>

    @Query("SELECT * FROM applications WHERE jobId = :jobId LIMIT 1")
    fun observeByJobId(jobId: Long): Flow<ApplicationEntity?>

    @Query("SELECT * FROM applications WHERE jobId = :jobId LIMIT 1")
    suspend fun getByJobId(jobId: Long): ApplicationEntity?

    @Query("SELECT * FROM applications WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ApplicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(application: ApplicationEntity): Long

    @Update
    suspend fun update(application: ApplicationEntity)

    @Query("UPDATE applications SET stage = :stage, updatedAt = :updatedAt WHERE jobId = :jobId")
    suspend fun updateStageByJobId(jobId: Long, stage: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE applications SET stage = 'SENT', sentAt = :sentAt, updatedAt = :sentAt WHERE jobId = :jobId")
    suspend fun markSentByJobId(jobId: Long, sentAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM applications WHERE jobId = :jobId")
    suspend fun deleteByJobId(jobId: Long)

    @Query("DELETE FROM applications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM applications WHERE stage = :stage")
    fun observeCountByStage(stage: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM applications WHERE stage = :stage")
    suspend fun getCountByStage(stage: String): Int
}

@Dao
interface ReferralDao {
    @Query("SELECT * FROM referrals ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReferralEntity>>

    @Query("SELECT * FROM referrals WHERE status = :status ORDER BY createdAt DESC")
    fun observeByStatus(status: String): Flow<List<ReferralEntity>>

    @Query("SELECT * FROM referrals WHERE jobId = :jobId ORDER BY createdAt DESC")
    fun observeByJobId(jobId: Long): Flow<List<ReferralEntity>>

    @Query("SELECT * FROM referrals WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ReferralEntity?

    @Query("SELECT * FROM referrals ORDER BY createdAt DESC")
    suspend fun getAllReferrals(): List<ReferralEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(referral: ReferralEntity): Long

    @Update
    suspend fun update(referral: ReferralEntity)

    @Query("UPDATE referrals SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE referrals SET status = 'SENT', threadId = :threadId, messageId = :messageId, sentToEmail = :sentToEmail, companyDomain = :companyDomain, replyStatus = 'SENT', sentAt = :sentAt WHERE id = :id")
    suspend fun markSentWithIds(
        id: Long,
        threadId: String,
        messageId: String,
        sentToEmail: String,
        companyDomain: String,
        sentAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE referrals SET status = 'SENT', sentAt = :sentAt WHERE id = :id")
    suspend fun markSent(id: Long, sentAt: Long = System.currentTimeMillis())

    @Query("UPDATE referrals SET replyStatus = :replyStatus WHERE id = :id")
    suspend fun updateReplyStatus(id: Long, replyStatus: String)

    @Query("UPDATE referrals SET replyStatus = :replyStatus, replySnippet = :replySnippet, replyUpdatedAt = :replyUpdatedAt WHERE id = :id")
    suspend fun updateReplyStatusAndSnippet(
        id: Long,
        replyStatus: String,
        replySnippet: String,
        replyUpdatedAt: Long = System.currentTimeMillis()
    )

    @Query("SELECT * FROM referrals WHERE replyStatus IN ('REPLIED', 'REPLIED_IN_SPAM') ORDER BY createdAt DESC")
    suspend fun getRepliedReferrals(): List<ReferralEntity>

    @Query(
        "SELECT * FROM referrals WHERE replyStatus = 'SENT' AND threadId IS NOT NULL AND threadId != '' ORDER BY createdAt DESC"
    )
    suspend fun getSentReferralsForTracking(): List<ReferralEntity>

    @Query("DELETE FROM referrals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM referrals WHERE status = :status")
    fun observeCountByStatus(status: String): Flow<Int>
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY createdAt DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 20): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface ResumeProfileDao {
    @Query("SELECT * FROM resume_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<ResumeProfileEntity?>

    @Query("SELECT * FROM resume_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): ResumeProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ResumeProfileEntity)

    @Query("DELETE FROM resume_profile")
    suspend fun clear()
}

@Dao
interface KeywordBenchmarkDao {
    @Query("SELECT * FROM keyword_benchmark_cache WHERE roleKey = :roleKey AND cachedAt >= :minTimestamp LIMIT 1")
    suspend fun getValidBenchmark(roleKey: String, minTimestamp: Long): KeywordBenchmarkCacheEntity?

    @Query("SELECT * FROM keyword_benchmark_cache WHERE roleKey = :roleKey LIMIT 1")
    suspend fun getByRoleKey(roleKey: String): KeywordBenchmarkCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cache: KeywordBenchmarkCacheEntity)

    @Query("DELETE FROM keyword_benchmark_cache WHERE cachedAt < :minTimestamp")
    suspend fun pruneExpired(minTimestamp: Long)
}

@Dao
interface PlatformAlertDao {
    @Query("SELECT * FROM platform_alerts ORDER BY receivedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<PlatformAlertEntity>>

    @Query("SELECT * FROM platform_alerts WHERE isRead = 0 ORDER BY receivedAt DESC")
    fun observeUnread(): Flow<List<PlatformAlertEntity>>

    @Query("SELECT * FROM platform_alerts ORDER BY receivedAt DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 50): List<PlatformAlertEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM platform_alerts WHERE externalId = :externalId AND externalId != '')")
    suspend fun existsByExternalId(externalId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: PlatformAlertEntity): Long

    @Query("UPDATE platform_alerts SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM platform_alerts WHERE receivedAt < :minTimestamp")
    suspend fun pruneOlderThan(minTimestamp: Long)
}
