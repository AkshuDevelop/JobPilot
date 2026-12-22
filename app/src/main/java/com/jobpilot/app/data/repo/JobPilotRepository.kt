package com.jobpilot.app.data.repo

import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.ChatMessageEntity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.db.JobPilotDatabase
import com.jobpilot.app.data.db.KeywordBenchmarkCacheEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.DashboardStats
import com.jobpilot.app.data.model.DiscoveredJob
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.ScanSummary
import com.jobpilot.app.data.network.FeedScanner
import com.jobpilot.app.data.network.ManualPostParser
import com.jobpilot.app.data.network.SerperClient
import com.jobpilot.app.data.prefs.AppPreferences
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.KeyVaultStatus
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

class JobPilotRepository(
    private val database: JobPilotDatabase,
    private val keyVault: SecureKeyVault,
    private val preferences: AppPreferences,
    private val serperClient: SerperClient,
    private val feedScanner: FeedScanner,
    private val manualPostParser: ManualPostParser,
    private val json: Json
) {
    private val jobDao = database.jobDao()
    private val applicationDao = database.applicationDao()
    private val referralDao = database.referralDao()
    private val chatDao = database.chatDao()
    private val resumeProfileDao = database.resumeProfileDao()
    private val benchmarkDao = database.keywordBenchmarkDao()

    val settings: Flow<UserSettings> = preferences.settings
    val keyVaultStatus: StateFlow<KeyVaultStatus> = keyVault.status

    val jobsWithApplications: Flow<List<JobWithApplication>> =
        jobDao.observeJobsWithApplications().map { list ->
            list.map { JobWithApplication(job = it.job, application = it.application) }
        }

    fun observeJobWithApplication(jobId: Long): Flow<JobWithApplication?> =
        jobDao.observeJobWithApplication(jobId).map { relation ->
            relation?.let { JobWithApplication(job = it.job, application = it.application) }
        }

    fun applicationsByStage(stage: JobStage): Flow<List<JobWithApplication>> =
        jobsWithApplications.map { items ->
            items.filter { it.application?.stage.equals(stage.name, ignoreCase = true) }
        }

    val referrals: Flow<List<ReferralEntity>> = referralDao.observeAll()

    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.observeMessages()

    val resumeProfile: Flow<ResumeProfileEntity?> = resumeProfileDao.observeProfile()

    val dashboardStats: Flow<DashboardStats> = combine(
        jobDao.observeTotalCount(),
        applicationDao.observeCountByStage(JobStage.READY.name),
        applicationDao.observeCountByStage(JobStage.SENT.name),
        referralDao.observeCountByStatus(ReferralStatus.SENT.name),
        preferences.settings
    ) { jobsScanned, readyToSend, appsSent, referralsSent, userSettings ->
        DashboardStats(
            jobsScanned = jobsScanned,
            readyToSend = readyToSend,
            applicationsSent = appsSent,
            referralsSent = referralsSent,
            emailsSentToday = userSettings.emailsSentToday,
            dailyEmailCap = userSettings.dailyEmailCap
        )
    }

    /**
     * Deterministic SHA-256 hash built from a normalized URL (lowercase, tracking params removed)
     * or falling back to normalized company + title when no URL is available.
     */
    fun normalizeAndHash(url: String, company: String, title: String): String {
        val canonicalKey = normalizeUrl(url).ifBlank {
            val normCompany = normalizeText(company)
            val normTitle = normalizeText(title)
            "fallback:$normCompany|$normTitle"
        }
        return sha256(canonicalKey)
    }

    /**
     * Inserts newly discovered jobs while strictly skipping duplicates already stored in Room.
     * Existing jobs are never overwritten or re-scored.
     */
    suspend fun ingestDiscoveredJobs(discovered: List<DiscoveredJob>): Int = withContext(Dispatchers.IO) {
        var inserted = 0
        val now = System.currentTimeMillis()
        for (item in discovered) {
            if (item.title.isBlank() && item.url.isBlank()) continue
            val hash = normalizeAndHash(item.url, item.company, item.title)
            if (jobDao.existsByHash(hash)) continue

            val entity = JobEntity(
                normalizedUrlHash = hash,
                title = item.title.trim().ifBlank { "Untitled Role" },
                company = item.company.trim(),
                location = item.location.trim(),
                source = item.source.trim().ifBlank { "Web" },
                url = item.url.trim(),
                description = item.description.trim(),
                matchScore = -1,
                isRemote = item.isRemote,
                isNcr = item.isNcr,
                contactEmail = item.contactEmail.trim(),
                contactName = item.contactName.trim(),
                createdAt = now,
                updatedAt = now
            )
            val rowId = jobDao.insertIgnore(entity)
            if (rowId != -1L) {
                inserted++
            }
        }
        inserted
    }

    suspend fun scanAllSources(): ScanSummary = withContext(Dispatchers.IO) {
        val currentSettings = preferences.getSettingsSnapshot()
        val targetRoles = currentSettings.targetRoles
            .split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val collected = mutableListOf<DiscoveredJob>()
        val succeeded = mutableListOf<String>()
        val errors = mutableListOf<String>()

        // Free public JSON job feeds (zero API key required)
        runCatching {
            feedScanner.scanFreeFeeds(
                targetRoles = targetRoles,
                remoteOnly = currentSettings.remoteOnly,
                ncrOnly = currentSettings.ncrOnly
            )
        }.onSuccess { jobs ->
            collected.addAll(jobs)
            succeeded.add("Public Feeds")
        }.onFailure { err ->
            errors.add("Public Feeds: ${err.message ?: "failed"}")
        }

        // BYO Serper Google dorks (optional — skipped silently if no key set)
        val serperKey = keyVault.serperApiKey
        if (serperKey.isNotBlank()) {
            val queries = serperClient.buildHiddenJobDorkQueries(
                targetRoles = targetRoles,
                remoteOnly = currentSettings.remoteOnly,
                ncrOnly = currentSettings.ncrOnly
            )
            var serperAnySuccess = false
            for (query in queries) {
                runCatching {
                    serperClient.searchHiddenJobs(serperKey, query, num = 10)
                }.onSuccess { jobs ->
                    collected.addAll(jobs)
                    serperAnySuccess = true
                }.onFailure { err ->
                    errors.add("Serper: ${err.message ?: "query failed"}")
                }
            }
            if (serperAnySuccess) {
                succeeded.add("Serper Dorks")
            }
        }

        val inserted = ingestDiscoveredJobs(collected)
        ScanSummary(
            fetchedCount = collected.size,
            insertedCount = inserted,
            duplicateCount = (collected.size - inserted).coerceAtLeast(0),
            sourcesSucceeded = succeeded,
            errors = errors
        )
    }

    suspend fun parseAndSaveManualPost(rawText: String): JobEntity = withContext(Dispatchers.IO) {
        val parsed = manualPostParser.parse(rawText)
        val hash = normalizeAndHash(parsed.url, parsed.company, parsed.title)
        val existing = jobDao.getByHash(hash)
        if (existing != null) {
            return@withContext existing
        }

        val now = System.currentTimeMillis()
        val entity = JobEntity(
            normalizedUrlHash = hash,
            title = parsed.title.ifBlank { "Untitled Role" },
            company = parsed.company,
            location = parsed.location,
            source = parsed.source,
            url = parsed.url,
            description = parsed.description,
            matchScore = -1,
            isRemote = parsed.isRemote,
            isNcr = parsed.isNcr,
            contactEmail = parsed.contactEmail,
            contactName = parsed.contactName,
            createdAt = now,
            updatedAt = now
        )
        val id = jobDao.upsert(entity)
        jobDao.getJobById(id) ?: entity.copy(id = id)
    }

    // ---- Jobs CRUD ----

    suspend fun getJobById(jobId: Long): JobEntity? = withContext(Dispatchers.IO) {
        jobDao.getJobById(jobId)
    }

    suspend fun getJobWithApplication(jobId: Long): JobWithApplication? = withContext(Dispatchers.IO) {
        jobDao.getJobWithApplication(jobId)?.let {
            JobWithApplication(job = it.job, application = it.application)
        }
    }

    suspend fun getUnscoredJobs(limit: Int = 10): List<JobEntity> = withContext(Dispatchers.IO) {
        jobDao.getUnscoredJobs(limit)
    }

    suspend fun updateJob(job: JobEntity) = withContext(Dispatchers.IO) {
        jobDao.update(job.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun toggleJobSaved(jobId: Long) = withContext(Dispatchers.IO) {
        val current = jobDao.getJobById(jobId) ?: return@withContext
        jobDao.updateSaved(jobId, !current.isSaved)
    }

    suspend fun deleteJob(jobId: Long) = withContext(Dispatchers.IO) {
        jobDao.deleteById(jobId)
    }

    // ---- Applications CRUD ----

    suspend fun getApplicationByJobId(jobId: Long): ApplicationEntity? = withContext(Dispatchers.IO) {
        applicationDao.getByJobId(jobId)
    }

    suspend fun upsertApplication(application: ApplicationEntity): Long = withContext(Dispatchers.IO) {
        val existing = applicationDao.getByJobId(application.jobId)
        val toSave = if (existing != null && application.id == 0L) {
            application.copy(id = existing.id, updatedAt = System.currentTimeMillis())
        } else {
            application.copy(updatedAt = System.currentTimeMillis())
        }
        applicationDao.upsert(toSave)
    }

    suspend fun updateApplicationStage(jobId: Long, stage: JobStage) = withContext(Dispatchers.IO) {
        if (stage == JobStage.SENT) {
            applicationDao.markSentByJobId(jobId)
        } else {
            applicationDao.updateStageByJobId(jobId, stage.name)
        }
    }

    // ---- Referrals CRUD ----

    suspend fun upsertReferral(referral: ReferralEntity): Long = withContext(Dispatchers.IO) {
        referralDao.upsert(referral)
    }

    suspend fun approveReferral(referralId: Long) = withContext(Dispatchers.IO) {
        referralDao.updateStatus(referralId, ReferralStatus.APPROVED.name)
    }

    suspend fun markReferralSent(referralId: Long) = withContext(Dispatchers.IO) {
        referralDao.markSent(referralId)
    }

    suspend fun dismissReferral(referralId: Long) = withContext(Dispatchers.IO) {
        referralDao.updateStatus(referralId, ReferralStatus.DISMISSED.name)
    }

    suspend fun deleteReferral(referralId: Long) = withContext(Dispatchers.IO) {
        referralDao.deleteById(referralId)
    }

    // ---- Chat CRUD ----

    suspend fun addChatMessage(role: String, content: String): Long = withContext(Dispatchers.IO) {
        chatDao.insert(
            ChatMessageEntity(
                role = role.uppercase(Locale.US),
                content = content.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getRecentChatMessages(limit: Int = 20): List<ChatMessageEntity> = withContext(Dispatchers.IO) {
        chatDao.getRecentMessages(limit).reversed()
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        chatDao.clearAll()
    }

    // ---- Resume Profile CRUD ----

    suspend fun getResumeProfile(): ResumeProfileEntity? = withContext(Dispatchers.IO) {
        resumeProfileDao.getProfile()
    }

    suspend fun getParsedResumeProfile(): ResumeProfileData? = withContext(Dispatchers.IO) {
        val entity = resumeProfileDao.getProfile() ?: return@withContext null
        if (entity.parsedJson.isBlank()) return@withContext null
        runCatching { json.decodeFromString<ResumeProfileData>(entity.parsedJson) }.getOrNull()
    }

    suspend fun saveResumeProfile(profile: ResumeProfileEntity) = withContext(Dispatchers.IO) {
        resumeProfileDao.upsert(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveResumeProfileData(
        data: ResumeProfileData,
        rawText: String,
        sourceFileName: String
    ) = withContext(Dispatchers.IO) {
        val encoded = json.encodeToString(data)
        resumeProfileDao.upsert(
            ResumeProfileEntity(
                id = 1,
                fullName = data.fullName,
                email = data.email,
                phone = data.phone,
                location = data.location,
                linkedInUrl = data.linkedIn,
                githubUrl = data.github,
                portfolioUrl = data.portfolio,
                rawText = rawText,
                parsedJson = encoded,
                sourceFileName = sourceFileName,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearResumeProfile() = withContext(Dispatchers.IO) {
        resumeProfileDao.clear()
    }

    // ---- 7-Day Keyword Benchmark Cache ----

    suspend fun getValidBenchmark(roleKey: String): KeywordBenchmarkCacheEntity? = withContext(Dispatchers.IO) {
        val normalizedKey = normalizeRoleKey(roleKey)
        val minTimestamp = System.currentTimeMillis() - BENCHMARK_TTL_MS
        benchmarkDao.getValidBenchmark(normalizedKey, minTimestamp)
    }

    suspend fun saveBenchmark(cache: KeywordBenchmarkCacheEntity) = withContext(Dispatchers.IO) {
        val normalizedKey = normalizeRoleKey(cache.roleKey)
        benchmarkDao.upsert(
            cache.copy(
                roleKey = normalizedKey,
                cachedAt = System.currentTimeMillis()
            )
        )
        benchmarkDao.pruneExpired(System.currentTimeMillis() - BENCHMARK_TTL_MS)
    }

    // ---- Daily Email Quota ----

    suspend fun canSendEmail(): Boolean {
        preferences.resetEmailCounterIfNewDay()
        val s = preferences.getSettingsSnapshot()
        return s.emailsSentToday < s.dailyEmailCap
    }

    suspend fun recordEmailSent(): Int {
        return preferences.incrementEmailsSentToday()
    }

    private fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            val uri = URI(trimmed)
            val scheme = (uri.scheme ?: "https").lowercase(Locale.US)
            val host = (uri.host ?: "").lowercase(Locale.US).removePrefix("www.")
            val path = (uri.path ?: "").trimEnd('/')
            val query = uri.rawQuery
                ?.split('&')
                ?.filter { param ->
                    val key = param.substringBefore('=').lowercase(Locale.US)
                    key.isNotBlank() && !key.startsWith("utm_") && key !in TRACKING_PARAMS
                }
                ?.sorted()
                ?.joinToString("&")
                .orEmpty()
            buildString {
                append(scheme)
                append("://")
                append(host)
                append(path)
                if (query.isNotBlank()) {
                    append('?')
                    append(query)
                }
            }
        }.getOrElse {
            trimmed.lowercase(Locale.US).substringBefore('#').trimEnd('/')
        }
    }

    private fun normalizeText(input: String): String {
        return input.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    private fun normalizeRoleKey(input: String): String {
        return input.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val BENCHMARK_TTL_MS: Long = 7L * 24L * 60L * 60L * 1000L

        private val TRACKING_PARAMS = setOf(
            "ref", "ref_src", "fbclid", "gclid", "mc_cid", "mc_eid",
            "source", "src", "igshid", "si", "trk", "trkinfo", "campaign"
        )
    }
}
