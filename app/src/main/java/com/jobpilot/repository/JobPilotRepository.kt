package com.jobpilot.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.rxjava3.RxDataStore
import androidx.lifecycle.LiveData
import androidx.lifecycle.map
import com.jobpilot.data.JobPilotDatabase
import com.jobpilot.data.ApplicationEntity
import com.jobpilot.data.JobEntity
import com.jobpilot.data.ReferralEntity
import com.jobpilot.data.ChatMessageEntity
import com.jobpilot.data.ProfileStatsEntity
import com.jobpilot.data.UserSettingsEntity
import com.jobpilot.data.TailoredPdfEntity
import com.jobpilot.ui.applications.ApplicationStatus
import com.jobpilot.ui.applications.ApplicationsSegment
import com.jobpilot.ui.applications.DeliveryStatus
import com.jobpilot.ui.home.JobCardData
import com.jobpilot.ui.home.JobStatus
import com.jobpilot.ui.referrals.ReferralData
import com.jobpilot.ui.referrals.ReferralStatus
import com.jobpilot.ui.referrals.ReferralsSegment
import com.jobpilot.ui.sheets.ChangeLogEntry
import com.jobpilot.ui.sheets.ChangeType
import com.jobpilot.ui.sheets.TailoredPdfData
import com.jobpilot.JobPilotApplication
import com.jobpilot.ui.theme.AppearanceMode
import com.jobpilot.ui.theme.AppearanceModeKey
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// ============================================================================
// REPOSITORY — Bridges Room/DataStore to ViewModels
// ============================================================================

class JobPilotRepository(private val context: Context) {

    private val db = JobPilotDatabase.getDatabase(context)
    private val app = context.applicationContext as JobPilotApplication
    private val dataStore: RxDataStore<Preferences> = app.dataStore

    // Serialization for JSON arrays
    private val json = Json { ignoreUnknownKeys = true }

    // ========================================================================
    // JOBS
    // ========================================================================

    fun getJobs(): Flow<List<JobCardData>> = db.jobDao().getAllJobs()
        .map { entities ->
            entities.map { toJobCardData(it) }
        }

    fun getJobsByStatus(status: JobStatus): Flow<List<JobCardData>> = db.jobDao().getJobsByStatus(status)
        .map { entities ->
            entities.map { toJobCardData(it) }
        }

    suspend fun updateJobStatus(id: String, status: JobStatus) {
        db.jobDao().updateJobStatus(id, status, System.currentTimeMillis())
    }

    suspend fun insertJobs(jobs: List<JobCardData>) {
        val entities = jobs.map { toJobEntity(it) }
        db.jobDao().insertAll(entities)
    }

    // ========================================================================
    // APPLICATIONS
    // ========================================================================

    fun getApplicationsBySegment(segment: ApplicationsSegment): Flow<List<ApplicationEntity>> {
        val status = when (segment) {
            ApplicationsSegment.READY_TO_SEND -> ApplicationStatus.READY_TO_SEND
            ApplicationsSegment.IN_PROGRESS -> ApplicationStatus.IN_PROGRESS
            ApplicationsSegment.SENT -> ApplicationStatus.SENT
        }
        return db.applicationDao().getApplicationsByStatus(status)
    }

    fun getHeroApplication(): Flow<ApplicationEntity?> {
        return db.applicationDao().getHeroApplication(ApplicationStatus.READY_TO_SEND)
    }

    suspend fun updateApplicationStatus(
        id: String,
        status: ApplicationStatus,
        deliveryStatus: DeliveryStatus? = null
    ) {
        db.applicationDao().updateApplicationStatus(id, status, deliveryStatus, System.currentTimeMillis())
    }

    suspend fun insertApplications(apps: List<ApplicationEntity>) {
        db.applicationDao().insertAll(apps)
    }

    // ========================================================================
    // REFERRALS
    // ========================================================================

    fun getReferralsBySegment(segment: ReferralsSegment): Flow<List<ReferralData>> {
        val status = when (segment) {
            ReferralsSegment.READY_TO_SEND -> ReferralStatus.READY_TO_SEND
            ReferralsSegment.IN_PROGRESS -> ReferralStatus.IN_PROGRESS
            ReferralsSegment.SENT -> ReferralStatus.SENT
        }
        return db.referralDao().getReferralsByStatus(status)
            .map { entities ->
                entities.map { toReferralData(it) }
            }
    }

    suspend fun updateReferralStatus(
        id: String,
        status: ReferralStatus,
        sentAt: Long? = null,
        deliveryStatus: DeliveryStatus? = null
    ) {
        db.referralDao().updateReferralStatus(id, status, sentAt, deliveryStatus, System.currentTimeMillis())
    }

    suspend fun updateReferralEmailDraft(id: String, emailDraft: String) {
        db.referralDao().updateEmailDraft(id, emailDraft, System.currentTimeMillis())
    }

    suspend fun insertReferrals(referrals: List<ReferralData>) {
        val entities = referrals.map { toReferralEntity(it) }
        db.referralDao().insertAll(entities)
    }

    // ========================================================================
    // CHAT MESSAGES
    // ========================================================================

    fun getChatMessages(): Flow<List<com.jobpilot.ui.home.ChatMessage>> = db.chatDao().getAllMessages()
        .map { entities ->
            entities.map { toChatMessage(it) }
        }

    suspend fun insertChatMessages(messages: List<com.jobpilot.ui.home.ChatMessage>) {
        val entities = messages.map { toChatEntity(it) }
        db.chatDao().insertAll(entities)
    }

    // ========================================================================
    // PROFILE STATS & SETTINGS
    // ========================================================================

    fun getProfileStats(): Flow<com.jobpilot.ui.profile.ProfileStats> = db.profileDao().getStats()
        .map { entity ->
            entity?.let { toProfileStats(it) } ?: com.jobpilot.ui.profile.ProfileStats(0, 0, 0, 0)
        }

    suspend fun updateProfileStats(stats: com.jobpilot.ui.profile.ProfileStats) {
        val entity = ProfileStatsEntity(
            jobsDiscovered = stats.jobsDiscovered,
            applicationsSent = stats.applicationsSent,
            referralsAsked = stats.referralsAsked,
            activeDays = stats.activeDays,
            lastUpdated = System.currentTimeMillis()
        )
        db.profileDao().upsertStats(entity)
    }

    fun getUserSettings(): Flow<com.jobpilot.ui.profile.ProfileSettings> = db.profileDao().getSettings()
        .map { entity ->
            entity?.let { toProfileSettings(it) } ?: com.jobpilot.ui.profile.ProfileSettings(
                appearanceMode = AppearanceMode.SYSTEM,
                minStipend = 0,
                remoteOnly = false,
                delhiNcrWfo = false
            )
        }

    suspend fun updateUserSettings(settings: com.jobpilot.ui.profile.ProfileSettings) {
        val entity = UserSettingsEntity(
            appearanceMode = settings.appearanceMode.name,
            minStipend = settings.minStipend,
            remoteOnly = settings.remoteOnly,
            delhiNcrWfo = settings.delhiNcrWfo,
            geminiApiKey = settings.geminiApiKey,
            serperApiKey = settings.serperApiKey,
            gmailConnected = settings.gmailConnected,
            lastUpdated = System.currentTimeMillis()
        )
        db.profileDao().upsertSettings(entity)
    }

    // ========================================================================
    // TAILORED PDF
    // ========================================================================

    fun getTailoredPdf(jobId: String): Flow<TailoredPdfData?> = db.tailoredPdfDao().getByJobId(jobId)
        .map { entity ->
            entity?.let { toTailoredPdfData(it) }
        }

    suspend fun saveTailoredPdf(data: TailoredPdfData) {
        val entity = toTailoredPdfEntity(data)
        db.tailoredPdfDao().insert(entity)
    }

    // ========================================================================
    // SECURE API KEYS (EncryptedSharedPreferences)
    // ========================================================================

    fun saveGeminiApiKey(key: String): Completable {
        return app.saveGeminiApiKey(key)
    }

    fun getGeminiApiKey(): String? {
        return app.getGeminiApiKey()
    }

    fun saveSerperApiKey(key: String): Completable {
        return app.saveSerperApiKey(key)
    }

    fun getSerperApiKey(): String? {
        return app.getSerperApiKey()
    }

    fun saveGmailTokens(accessToken: String, refreshToken: String): Completable {
        return app.saveGmailTokens(accessToken, refreshToken)
    }

    fun getGmailAccessToken(): String? {
        return app.getGmailAccessToken()
    }

    fun getGmailRefreshToken(): String? {
        return app.getGmailRefreshToken()
    }

    fun clearGmailTokens(): Completable {
        return app.clearGmailTokens()
    }

    // ========================================================================
    // APPEARANCE MODE (DataStore)
    // ========================================================================

    fun observeAppearanceMode(): Flow<AppearanceMode> {
        return dataStore.data
            .map { prefs -> prefs[AppearanceModeKey] ?: AppearanceMode.SYSTEM }
            .distinctUntilChanged()
            .asFlow()
    }

    fun setAppearanceMode(mode: AppearanceMode): Completable {
        return dataStore.updateDataAsync { prefs ->
            prefs.toMutablePreferences().apply { put(AppearanceModeKey, mode) }
        }.subscribeOn(Schedulers.io())
    }

    // ========================================================================
    // MAPPERS
    // ========================================================================

    private fun toJobCardData(entity: JobEntity): JobCardData {
        return JobCardData(
            id = entity.id,
            company = entity.company,
            role = entity.role,
            location = entity.location,
            salaryRange = entity.salaryRange,
            matchScore = entity.matchScore,
            matchRationale = entity.matchRationale,
            companyLogoUrl = entity.companyLogoUrl,
            status = entity.status,
            projectMatch = entity.projectMatch
        )
    }

    private fun toJobEntity(data: JobCardData): JobEntity {
        return JobEntity(
            id = data.id,
            company = data.company,
            role = data.role,
            location = data.location,
            salaryRange = data.salaryRange,
            matchScore = data.matchScore,
            matchRationale = data.matchRationale,
            companyLogoUrl = data.companyLogoUrl,
            status = data.status,
            projectMatch = data.projectMatch
        )
    }

    private fun toReferralData(entity: ReferralEntity): ReferralData {
        return ReferralData(
            id = entity.id,
            referrerName = entity.referrerName,
            referrerCompany = entity.referrerCompany,
            referrerRole = entity.referrerRole,
            targetCompany = entity.targetCompany,
            targetRole = entity.targetRole,
            requestedAt = entity.requestedAt,
            status = entity.status,
            emailDraft = entity.emailDraft,
            sentAt = entity.sentAt,
            deliveryStatus = entity.deliveryStatus
        )
    }

    private fun toReferralEntity(data: ReferralData): ReferralEntity {
        return ReferralEntity(
            id = data.id,
            referrerName = data.referrerName,
            referrerCompany = data.referrerCompany,
            referrerRole = data.referrerRole,
            targetCompany = data.targetCompany,
            targetRole = data.targetRole,
            requestedAt = data.requestedAt,
            status = data.status,
            emailDraft = data.emailDraft,
            sentAt = data.sentAt,
            deliveryStatus = data.deliveryStatus
        )
    }

    private fun toChatMessage(entity: ChatMessageEntity): com.jobpilot.ui.home.ChatMessage {
        return com.jobpilot.ui.home.ChatMessage(
            id = entity.id,
            text = entity.text,
            isUser = entity.isUser,
            timestamp = entity.timestamp
        )
    }

    private fun toChatEntity(data: com.jobpilot.ui.home.ChatMessage): ChatMessageEntity {
        return ChatMessageEntity(
            id = data.id,
            text = data.text,
            isUser = data.isUser,
            timestamp = data.timestamp
        )
    }

    private fun toProfileStats(entity: ProfileStatsEntity): com.jobpilot.ui.profile.ProfileStats {
        return com.jobpilot.ui.profile.ProfileStats(
            jobsDiscovered = entity.jobsDiscovered,
            applicationsSent = entity.applicationsSent,
            referralsAsked = entity.referralsAsked,
            activeDays = entity.activeDays
        )
    }

    private fun toProfileSettings(entity: UserSettingsEntity): com.jobpilot.ui.profile.ProfileSettings {
        return com.jobpilot.ui.profile.ProfileSettings(
            appearanceMode = AppearanceMode.valueOf(entity.appearanceMode),
            minStipend = entity.minStipend,
            remoteOnly = entity.remoteOnly,
            delhiNcrWfo = entity.delhiNcrWfo,
            geminiApiKey = entity.geminiApiKey,
            serperApiKey = entity.serperApiKey,
            gmailConnected = entity.gmailConnected
        )
    }

    private fun toTailoredPdfData(entity: TailoredPdfEntity): TailoredPdfData {
        return TailoredPdfData(
            jobId = entity.jobId,
            company = entity.company,
            role = entity.role,
            keywordsMatched = json.decodeFromString(entity.keywordsMatched),
            keywordsGaps = json.decodeFromString(entity.keywordsGaps),
            changeLog = json.decodeFromString(entity.changeLog),
            jdRedFlags = json.decodeFromString(entity.jdRedFlags),
            pdfPreviewUrl = entity.pdfPreviewUrl,
            atsScore = entity.atsScore
        )
    }

    private fun toTailoredPdfEntity(data: TailoredPdfData): TailoredPdfEntity {
        return TailoredPdfEntity(
            jobId = data.jobId,
            company = data.company,
            role = data.role,
            keywordsMatched = json.encodeToString(data.keywordsMatched),
            keywordsGaps = json.encodeToString(data.keywordsGaps),
            changeLog = json.encodeToString(data.changeLog),
            jdRedFlags = json.encodeToString(data.jdRedFlags),
            pdfPreviewUrl = data.pdfPreviewUrl,
            atsScore = data.atsScore
        )
    }
}