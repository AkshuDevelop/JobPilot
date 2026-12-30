package com.jobpilot.app.data.repo

import android.webkit.CookieManager
import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.ChatMessageEntity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.db.JobPilotDatabase
import com.jobpilot.app.data.db.KeywordBenchmarkCacheEntity
import com.jobpilot.app.data.db.PlatformAlertEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.DashboardStats
import com.jobpilot.app.data.model.DiscoveredJob
import com.jobpilot.app.data.model.FilterCatalog
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.JobValidityChecker
import com.jobpilot.app.data.model.JobWithApplication
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.model.PortalCrawlReport
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.ScanSummary
import com.jobpilot.app.data.network.FeedScanner
import com.jobpilot.app.data.network.JdPageFetcher
import com.jobpilot.app.data.network.JobUrlFilter
import com.jobpilot.app.automation.EmailRecipientValidator
import com.jobpilot.app.automation.ai.BatchJobCandidate
import com.jobpilot.app.automation.ai.BatchJobScorer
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
    private val platformAlertDao = database.platformAlertDao()

    val settings: Flow<UserSettings> = preferences.settings
    val keyVaultStatus: StateFlow<KeyVaultStatus> = keyVault.status

    @Volatile
    var lastScanInsertedJobs: List<JobEntity> = emptyList()
        private set

    /**
     * Hook invoked when qualifying jobs are newly discovered so AppContainer can enqueue
     * background pre-generation (PDF/email/autofill) without circular dependencies.
     */
    @Volatile
    var onQualifyingJobsDiscovered: ((List<JobEntity>) -> Unit)? = null

    /**
     * Optional authenticated WebView portal crawler wired in AppContainer.
     */
    @Volatile
    var portalCrawlRunner: (suspend (List<PortalType>, UserSettings, Set<String>) -> PortalCrawlReport)? = null

    /**
     * Optional WebView rendered JD fallback for JS-shell-only job pages.
     */
    @Volatile
    var renderedJdFetcher: (suspend (String) -> String?)? = null

    /**
     * Shared thread-safe batch scorer with `url + SHA-256(description)` LRU cache
     * so pre-filtered jobs are never scored twice.
     */
    val batchJobScorer: BatchJobScorer = BatchJobScorer()

    /**
     * Optional batch AI scoring callback wired in AppContainer (routed through [com.jobpilot.app.automation.AiRouter]
     * using `AiTaskProfile.STRUCTURED_FAST`). Takes `(systemPrompt, userPrompt)` and returns raw JSON.
     */
    @Volatile
    var batchScoreLlm: (suspend (systemPrompt: String, userPrompt: String) -> Result<String>)? = null

    private val jdPageFetcher: JdPageFetcher by lazy {
        JdPageFetcher(okhttp3.OkHttpClient())
    }

    val jobsWithApplications: Flow<List<JobWithApplication>> =
        jobDao.observeJobsWithApplications().map { list ->
            list.map { JobWithApplication(job = it.job, application = it.application) }
        }

    fun observeSavedJobs(): Flow<List<JobWithApplication>> =
        jobDao.observeSavedJobsWithApplications().map { list ->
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
     * Existing jobs are never overwritten or re-scored. Newly inserted jobs receive an instant
     * local scam/validity check + baseline match score so they never sit at "Unscored".
     */
    suspend fun ingestDiscoveredJobs(discovered: List<DiscoveredJob>): Int {
        return ingestDiscoveredJobsReturning(discovered).size
    }

    suspend fun ingestDiscoveredJobsReturning(discovered: List<DiscoveredJob>): List<JobEntity> =
        withContext(Dispatchers.IO) {
            val currentSettings = preferences.getSettingsSnapshot()
            val resume = resumeProfileDao.getProfile()
            val targetRoles = parseRoles(currentSettings.targetRoles)
            val preferredLocs = LocationClusterHelper.parseLocationList(currentSettings.preferredLocations)

            val insertedJobs = mutableListOf<JobEntity>()
            val now = System.currentTimeMillis()
            for (item in discovered) {
                if (item.title.isBlank() && item.url.isBlank()) continue
                if (item.url.isNotBlank() && !JobUrlFilter.isIndividualJobListing(item.url, item.title)) {
                    continue
                }
                val hash = normalizeAndHash(item.url, item.company, item.title)
                if (jobDao.existsByHash(hash)) continue

                val cleanTitle = item.title.trim().ifBlank { "Untitled Role" }
                val cleanCompany = item.company.trim()
                // Never ingest placeholder/unresolvable company names like "Company" or "Unknown".
                if (JdPageFetcher.isPlaceholderCompany(cleanCompany)) {
                    continue
                }
                val cleanSource = item.source.trim().ifBlank { "Web" }
                val cleanUrl = item.url.trim()
                val cleanDesc = item.description.trim()
                // Leave blank instead of falling back to a job-board / generic role mailbox.
                val cleanEmail = if (EmailRecipientValidator.isBlocked(item.contactEmail.trim())) ""
                    else item.contactEmail.trim()

                val compensation = JobValidityChecker.parseCompensation(
                    "${item.compensationLabel} ${item.description}"
                )
                if (!JobValidityChecker.passesPaidStipendGate(
                        compensation = compensation,
                        paidOnly = currentSettings.paidOnly,
                        minStipendFloor = currentSettings.minStipendMonthlyInr
                    )
                ) {
                    continue
                }

                val gate = JobValidityChecker.passesDeterministicGate(
                    title = cleanTitle,
                    location = item.location.trim(),
                    description = cleanDesc,
                    userCountry = currentSettings.country,
                    preferredLocations = preferredLocs,
                    includeRemote = currentSettings.includeRemote,
                    selectedSeniorities = currentSettings.selectedSeniorities,
                    selectedJobTypes = currentSettings.selectedJobTypes
                )
                if (!gate.passed) continue

                val validity = JobValidityChecker.evaluate(
                    title = cleanTitle,
                    company = cleanCompany,
                    location = item.location.trim(),
                    url = cleanUrl,
                    source = cleanSource,
                    description = cleanDesc,
                    contactEmail = cleanEmail,
                    isRemote = item.isRemote,
                    resume = resume,
                    targetRoles = targetRoles,
                    preferredLocations = preferredLocs,
                    expandNearby = currentSettings.expandNearbyCities,
                    includeRemote = currentSettings.includeRemote,
                    applicantProfile = currentSettings.applicantProfile
                )

                val entity = JobEntity(
                    normalizedUrlHash = hash,
                    title = cleanTitle,
                    company = cleanCompany,
                    location = item.location.trim(),
                    source = cleanSource,
                    url = cleanUrl,
                    description = cleanDesc,
                    matchScore = validity.matchScore,
                    matchRationale = validity.matchRationale,
                    isRemote = item.isRemote,
                    isNcr = item.isNcr,
                    hasRedFlags = validity.redFlags.isNotEmpty(),
                    redFlagsJson = json.encodeToString(validity.redFlags),
                    validityStatus = validity.status,
                    contactEmail = cleanEmail,
                    contactName = item.contactName.trim(),
                    createdAt = now,
                    updatedAt = now
                )
                val rowId = jobDao.insertIgnore(entity)
                if (rowId != -1L) {
                    insertedJobs.add(entity.copy(id = rowId))
                }
            }
            insertedJobs
        }

    suspend fun rescoreAllJobsLocally(): Int = withContext(Dispatchers.IO) {
        val currentSettings = preferences.getSettingsSnapshot()
        val resume = resumeProfileDao.getProfile()
        val targetRoles = parseRoles(currentSettings.targetRoles)
        val preferredLocs = LocationClusterHelper.parseLocationList(currentSettings.preferredLocations)
        val allJobs = jobDao.getAllJobs()
        val now = System.currentTimeMillis()

        var updated = 0
        for (job in allJobs) {
            val validity = JobValidityChecker.evaluate(
                title = job.title,
                company = job.company,
                location = job.location,
                url = job.url,
                source = job.source,
                description = job.description,
                contactEmail = job.contactEmail,
                isRemote = job.isRemote,
                resume = resume,
                targetRoles = targetRoles,
                preferredLocations = preferredLocs,
                expandNearby = currentSettings.expandNearbyCities,
                includeRemote = currentSettings.includeRemote,
                applicantProfile = currentSettings.applicantProfile
            )
            jobDao.update(
                job.copy(
                    matchScore = validity.matchScore,
                    matchRationale = validity.matchRationale,
                    hasRedFlags = validity.redFlags.isNotEmpty(),
                    redFlagsJson = json.encodeToString(validity.redFlags),
                    validityStatus = validity.status,
                    updatedAt = now
                )
            )
            updated++
        }
        updated
    }

    /**
     * Scores up to [BatchJobScorer.MAX_BATCH_SIZE] pre-filtered [jobs] via [batchJobScorer]
     * and [batchScoreLlm], persisting updated `matchScore` and `matchRationale` into Room.
     */
    suspend fun scoreJobsInBatch(
        jobs: List<JobEntity>,
        candidateSummary: String
    ): List<JobEntity> = withContext(Dispatchers.IO) {
        val llm = batchScoreLlm ?: return@withContext jobs
        if (jobs.isEmpty()) return@withContext jobs

        val candidates = jobs.take(BatchJobScorer.MAX_BATCH_SIZE).map { job ->
            BatchJobCandidate(
                id = job.id,
                title = job.title,
                company = job.company,
                location = job.location,
                url = job.url,
                description = job.description
            )
        }
        val scores = runCatching {
            batchJobScorer.scoreJobs(candidates, candidateSummary, llm)
        }.getOrDefault(emptyMap())
        if (scores.isEmpty()) return@withContext jobs

        val now = System.currentTimeMillis()
        jobs.map { job ->
            val scored = scores[job.id] ?: return@map job
            val updated = job.copy(
                matchScore = scored.first.coerceIn(0, 100),
                matchRationale = scored.second.ifBlank { job.matchRationale },
                updatedAt = now
            )
            jobDao.update(updated)
            updated
        }
    }

    suspend fun saveJobScoreAndValidity(
        jobId: Long,
        matchScore: Int,
        matchRationale: String,
        validityStatus: String,
        redFlags: List<String>
    ) = withContext(Dispatchers.IO) {
        val existing = jobDao.getJobById(jobId) ?: return@withContext
        jobDao.update(
            existing.copy(
                matchScore = matchScore.coerceIn(0, 100),
                matchRationale = matchRationale,
                validityStatus = validityStatus,
                hasRedFlags = redFlags.isNotEmpty(),
                redFlagsJson = json.encodeToString(redFlags),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun purgeInvalidSearchJobs(): Int = withContext(Dispatchers.IO) {
        val settings = preferences.getSettingsSnapshot()
        val preferredLocs = LocationClusterHelper.parseLocationList(settings.preferredLocations)
        val allJobs = jobDao.getAllJobs()
        var purged = 0
        for (job in allJobs) {
            val badUrl = !JobUrlFilter.isIndividualJobUrl(job.url, job.title)
            val badCompany = JdPageFetcher.isPlaceholderCompany(job.company)
            val closedMarker = JdPageFetcher.detectClosedReason(job.description)
            val gateFailed = !JobValidityChecker.passesDeterministicGate(
                title = job.title,
                location = job.location,
                description = job.description,
                userCountry = settings.country,
                preferredLocations = preferredLocs,
                includeRemote = settings.includeRemote,
                selectedSeniorities = settings.selectedSeniorities,
                selectedJobTypes = settings.selectedJobTypes,
                expandNearby = settings.expandNearbyCities,
                isRemote = job.isRemote
            ).passed
            if (badUrl || badCompany || closedMarker.isNotBlank() || gateFailed) {
                jobDao.deleteById(job.id)
                purged++
            }
        }
        purged
    }

    /**
     * Startup purge: blank cached job-board / generic role contact emails already stored in Room
     * (e.g. complaints@internshala.com, support@naukri.com) so they never surface as a referrer.
     * Leaves the address blank instead of falling back to the portal email.
     */
    suspend fun purgeJobBoardEmails(): Int = withContext(Dispatchers.IO) {
        var purged = 0
        // Blank cached job-board / generic role contact emails stored on jobs.
        for (job in jobDao.getAllJobs()) {
            val email = job.contactEmail.trim()
            if (email.isNotBlank() && EmailRecipientValidator.isBlocked(email)) {
                jobDao.update(job.copy(contactEmail = "", updatedAt = System.currentTimeMillis()))
                purged++
            }
        }
        // Blank cached job-board / generic role emails stored on pending referrals too.
        for (referral in referralDao.getAllReferrals()) {
            val email = referral.contactEmail.trim()
            if (email.isNotBlank() && EmailRecipientValidator.isBlocked(email)) {
                referralDao.update(referral.copy(contactEmail = ""))
                purged++
            }
        }
        purged
    }

    suspend fun scanAllSources(): ScanSummary = withContext(Dispatchers.IO) {
        runCatching { purgeInvalidSearchJobs() }
        runCatching { purgeJobBoardEmails() }

        val currentSettings = preferences.getSettingsSnapshot()
        val targetRoles = parseRoles(currentSettings.targetRoles)
        val resume = resumeProfileDao.getProfile()
        val resumeKeywords = JobValidityChecker.extractResumeKeywords(
            resume = resume,
            profile = currentSettings.applicantProfile
        )
        val isEarlyCareer = targetRoles.any { role ->
            val l = role.lowercase(Locale.US)
            "intern" in l || "fresher" in l || "junior" in l || "entry" in l || "graduate" in l
        } && targetRoles.none { role ->
            val l = role.lowercase(Locale.US)
            "senior" in l || "lead" in l || "staff" in l || "principal" in l
        }

        val collected = mutableListOf<DiscoveredJob>()
        val succeeded = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val portalsNeedingLogin = mutableListOf<String>()

        // 1. Free public JSON job feeds + concurrent ATS boards + Bing RSS + DuckDuckGo
        runCatching {
            feedScanner.scanFreeFeeds(
                targetRoles = targetRoles,
                preferredLocations = currentSettings.preferredLocations,
                expandNearby = currentSettings.expandNearbyCities,
                includeRemote = currentSettings.includeRemote,
                resumeKeywords = resumeKeywords,
                isEarlyCareer = isEarlyCareer,
                enabledSources = currentSettings.enabledSources,
                userCountry = currentSettings.country,
                selectedSeniorities = currentSettings.selectedSeniorities,
                selectedJobTypes = currentSettings.selectedJobTypes
            )
        }.onSuccess { jobs ->
            collected.addAll(jobs)
            succeeded.add("Public Feeds")
        }.onFailure { err ->
            errors.add("Public Feeds: ${err.message ?: "failed"}")
        }

        // 2. Authenticated WebView Portal Crawler for enabled portals
        val crawler = portalCrawlRunner
        if (crawler != null) {
            val enabledPortals = FilterCatalog.ALL_SOURCES
                .filter { it.portalType != null && it.id in currentSettings.enabledSources }
                .mapNotNull { it.portalType }
            if (enabledPortals.isNotEmpty()) {
                runCatching {
                    crawler.invoke(enabledPortals, currentSettings, resumeKeywords)
                }.onSuccess { report ->
                    collected.addAll(report.jobs)
                    portalsNeedingLogin.addAll(report.portalsNeedingLogin)
                    if (report.jobs.isNotEmpty()) succeeded.add("Authenticated Portals")
                }.onFailure { err ->
                    errors.add("Portals: ${err.message ?: "crawl failed"}")
                }
            }
        }

        // 3. BYO Serper Google dorks (optional — skipped silently if no key set or disabled)
        val serperKey = keyVault.serperApiKey
        if (serperKey.isNotBlank() && "Serper Dorks" in currentSettings.enabledSources) {
            val queries = serperClient.buildHiddenJobDorkQueries(
                targetRoles = targetRoles,
                preferredLocations = currentSettings.preferredLocations,
                expandNearby = currentSettings.expandNearbyCities,
                includeRemote = currentSettings.includeRemote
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

        val insertedJobs = ingestDiscoveredJobsReturning(collected)
        // Best-effort full JD enrichment for the top 5 newly ingested jobs
        val enrichedTop = insertedJobs.sortedByDescending { it.matchScore }.take(5).mapNotNull { job ->
            if (job.url.isNotBlank() && job.description.length < 400) {
                val cookies = runCatching { CookieManager.getInstance().getCookie(job.url).orEmpty() }.getOrDefault("")
                val details = jdPageFetcher.fetchFullJobPage(job.url, cookies)
                if (details?.isClosed == true) {
                    jobDao.deleteById(job.id)
                    return@mapNotNull null
                }
                val resolvedCompany = when {
                    details != null && !JdPageFetcher.isPlaceholderCompany(details.companyName) &&
                        JdPageFetcher.isPlaceholderCompany(job.company) -> details.companyName
                    else -> job.company
                }
                val fullText = when {
                    details != null && !details.isJsShellOnly && details.fullDescription.length > job.description.length ->
                        details.fullDescription
                    details == null || details.isJsShellOnly ->
                        renderedJdFetcher?.invoke(job.url)?.takeIf { it.length > job.description.length }
                    else -> null
                }
                if (fullText != null || resolvedCompany != job.company) {
                    val updated = job.copy(
                        company = resolvedCompany,
                        description = fullText ?: job.description,
                        location = job.location.ifBlank { details?.location.orEmpty() },
                        contactEmail = job.contactEmail.ifBlank { details?.contactEmails?.firstOrNull().orEmpty() },
                        updatedAt = System.currentTimeMillis()
                    )
                    jobDao.update(updated)
                    updated
                } else {
                    job
                }
            } else {
                job
            }
        }
        // 4. Batch AI score up to 8 pre-filtered newly discovered jobs in 1 LLM call (LRU cached)
        val batchCandidates = buildList {
            addAll(enrichedTop)
            val seenIds = enrichedTop.mapTo(mutableSetOf()) { it.id }
            insertedJobs
                .sortedByDescending { it.matchScore }
                .filter { it.id !in seenIds }
                .take((BatchJobScorer.MAX_BATCH_SIZE - size).coerceAtLeast(0))
                .forEach { add(it) }
        }
        val finalTop = if (batchCandidates.isNotEmpty() && batchScoreLlm != null) {
            val candidateSummary = buildString {
                if (targetRoles.isNotEmpty()) append("Roles: ").append(targetRoles.joinToString(", ")).append(". ")
                if (resumeKeywords.isNotEmpty()) append("Skills: ").append(resumeKeywords.take(20).joinToString(", ")).append(". ")
                if (currentSettings.preferredLocations.isNotBlank()) append("Locations: ").append(currentSettings.preferredLocations)
            }.trim()
            scoreJobsInBatch(batchCandidates, candidateSummary).sortedByDescending { it.matchScore }
        } else {
            enrichedTop
        }
        if (finalTop.isNotEmpty()) {
            onQualifyingJobsDiscovered?.invoke(finalTop.take(5))
        }
        lastScanInsertedJobs = insertedJobs
        ScanSummary(
            fetchedCount = collected.size,
            insertedCount = insertedJobs.size,
            duplicateCount = (collected.size - insertedJobs.size).coerceAtLeast(0),
            sourcesSucceeded = succeeded,
            errors = errors,
            insertedJobIds = insertedJobs.map { it.id },
            portalsNeedingLogin = portalsNeedingLogin.distinct()
        )
    }

    suspend fun parseAndSaveManualPost(rawText: String): JobEntity = withContext(Dispatchers.IO) {
        val parsed = manualPostParser.parse(rawText)
        val hash = normalizeAndHash(parsed.url, parsed.company, parsed.title)
        val existing = jobDao.getByHash(hash)
        if (existing != null) {
            return@withContext existing
        }

        val currentSettings = preferences.getSettingsSnapshot()
        val resume = resumeProfileDao.getProfile()
        val validity = JobValidityChecker.evaluate(
            title = parsed.title.ifBlank { "Untitled Role" },
            company = parsed.company,
            location = parsed.location,
            url = parsed.url,
            source = parsed.source,
            description = parsed.description,
            contactEmail = parsed.contactEmail,
            isRemote = parsed.isRemote,
            resume = resume,
            targetRoles = parseRoles(currentSettings.targetRoles),
            preferredLocations = LocationClusterHelper.parseLocationList(currentSettings.preferredLocations),
            expandNearby = currentSettings.expandNearbyCities,
            includeRemote = currentSettings.includeRemote,
            applicantProfile = currentSettings.applicantProfile
        )

        val now = System.currentTimeMillis()
        val entity = JobEntity(
            normalizedUrlHash = hash,
            title = parsed.title.ifBlank { "Untitled Role" },
            company = parsed.company,
            location = parsed.location,
            source = parsed.source,
            url = parsed.url,
            description = parsed.description,
            matchScore = validity.matchScore,
            matchRationale = validity.matchRationale,
            isRemote = parsed.isRemote,
            isNcr = parsed.isNcr,
            hasRedFlags = validity.redFlags.isNotEmpty(),
            redFlagsJson = json.encodeToString(validity.redFlags),
            validityStatus = validity.status,
            contactEmail = if (EmailRecipientValidator.isBlocked(parsed.contactEmail.trim())) ""
                else parsed.contactEmail.trim(),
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

    suspend fun restoreJob(job: JobEntity): Long = withContext(Dispatchers.IO) {
        jobDao.upsert(job)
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

    suspend fun deleteApplicationByJobId(jobId: Long) = withContext(Dispatchers.IO) {
        applicationDao.deleteByJobId(jobId)
    }

    suspend fun deleteApplication(appId: Long) = withContext(Dispatchers.IO) {
        applicationDao.deleteById(appId)
    }

    suspend fun restoreApplication(app: ApplicationEntity): Long = withContext(Dispatchers.IO) {
        applicationDao.upsert(app)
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

    suspend fun markReferralSentWithIds(
        id: Long,
        threadId: String,
        messageId: String,
        sentToEmail: String,
        companyDomain: String,
        sentAt: Long
    ) = withContext(Dispatchers.IO) {
        referralDao.markSentWithIds(
            id = id,
            threadId = threadId,
            messageId = messageId,
            sentToEmail = sentToEmail,
            companyDomain = companyDomain,
            sentAt = sentAt
        )
    }

    suspend fun updateReferralReplyStatus(referralId: Long, replyStatus: String) = withContext(
        Dispatchers.IO
    ) {
        referralDao.updateReplyStatus(referralId, replyStatus)
    }

    suspend fun updateReferralReply(
        referralId: Long,
        replyStatus: String,
        replySnippet: String,
        replyUpdatedAt: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        referralDao.updateReplyStatusAndSnippet(
            id = referralId,
            replyStatus = replyStatus,
            replySnippet = replySnippet.take(500),
            replyUpdatedAt = replyUpdatedAt
        )
    }

    suspend fun getSentApplicationsForTracking(): List<ApplicationEntity> = withContext(Dispatchers.IO) {
        applicationDao.getSentApplicationsForTracking()
    }

    // ---- Platform Alerts CRUD ----

    val platformAlerts: Flow<List<PlatformAlertEntity>> = platformAlertDao.observeRecent()

    suspend fun insertPlatformAlertIfNew(alert: PlatformAlertEntity): Boolean = withContext(Dispatchers.IO) {
        if (alert.externalId.isNotBlank() && platformAlertDao.existsByExternalId(alert.externalId)) {
            return@withContext false
        }
        platformAlertDao.insert(alert)
        true
    }

    suspend fun getRecentPlatformAlerts(limit: Int = 50): List<PlatformAlertEntity> = withContext(Dispatchers.IO) {
        platformAlertDao.getRecent(limit)
    }

    suspend fun getRepliedReferrals(): List<ReferralEntity> = withContext(Dispatchers.IO) {
        referralDao.getRepliedReferrals()
    }

    suspend fun getSentReferralsForTracking(): List<ReferralEntity> = withContext(Dispatchers.IO) {
        referralDao.getSentReferralsForTracking()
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

    /**
     * Saves the onboarding/autofill profile to DataStore and merges core identity fields
     * into Room's ResumeProfileEntity(id = 1) without overwriting existing rawText/parsedJson.
     */
    suspend fun saveApplicantProfile(
        profile: ApplicantProfile,
        markOnboardingComplete: Boolean = true
    ) = withContext(Dispatchers.IO) {
        preferences.setApplicantProfile(profile)
        if (markOnboardingComplete) {
            preferences.setOnboardingCompleted(true)
        }

        val existing = resumeProfileDao.getProfile() ?: ResumeProfileEntity(id = 1)
        val merged = existing.copy(
            id = 1,
            fullName = profile.fullName.trim().ifBlank { existing.fullName },
            email = profile.email.trim().ifBlank { existing.email },
            phone = profile.phone.trim().ifBlank { existing.phone },
            location = profile.currentLocation.trim().ifBlank { existing.location },
            linkedInUrl = profile.linkedInUrl.trim().ifBlank { existing.linkedInUrl },
            githubUrl = profile.githubUrl.trim().ifBlank { existing.githubUrl },
            portfolioUrl = profile.portfolioUrl.trim().ifBlank { existing.portfolioUrl },
            updatedAt = System.currentTimeMillis()
        )
        resumeProfileDao.upsert(merged)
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

    private fun parseRoles(rawRoles: String): List<String> {
        return rawRoles.split(',').map { it.trim() }.filter { it.isNotBlank() }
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
