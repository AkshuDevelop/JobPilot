package com.jobpilot.app.automation

import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.repo.JobPilotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Orchestrates the full end-to-end tailoring workflow for a single job:
 * 1. Load cached Master Resume from Room.
 * 2. Check 7-day cached keyword benchmark (or run 1 Serper benchmark call if key set).
 * 3. Execute ONE single structured Gemini call (scoring + tailoring + red flags + email/referral draft).
 * 4. Build an ATS-proof 1-page PDF on device with exact trimming log.
 * 5. Persist updated Job, Application (READY), and optional pending Referral (NEVER auto-sent).
 */
class TailoringPipeline(
    private val repository: JobPilotRepository,
    private val geminiClient: GeminiClient,
    private val keywordBenchmarker: KeywordBenchmarker,
    private val atsPdfBuilder: AtsPdfBuilder,
    private val json: Json
) {
    /**
     * One-tap Smart Apply helper: returns the existing tailored [ApplicationEntity] immediately
     * if its PDF file is already present on disk, otherwise runs [tailorJob] automatically.
     */
    suspend fun ensureTailoredApplication(job: JobEntity): Result<ApplicationEntity> =
        withContext(Dispatchers.IO) {
            val existing = repository.getApplicationByJobId(job.id)
            if (existing != null &&
                existing.tailoredPdfPath.isNotBlank() &&
                File(existing.tailoredPdfPath).exists()
            ) {
                return@withContext Result.success(existing)
            }
            tailorJob(job)
        }

    suspend fun tailorJob(job: JobEntity): Result<ApplicationEntity> = withContext(Dispatchers.IO) {
        val profileEntity = repository.resumeProfile.firstOrNull()
            ?: return@withContext Result.failure(
                IllegalStateException(
                    "Master Resume not uploaded yet. Go to Profile -> BYO Engine -> Master Resume PDF first."
                )
            )

        val masterResume = runCatching {
            json.decodeFromString<ResumeProfileData>(profileEntity.parsedJson)
        }.getOrElse {
            ResumeProfileData(
                fullName = profileEntity.fullName,
                email = profileEntity.email,
                phone = profileEntity.phone,
                location = profileEntity.location,
                linkedIn = profileEntity.linkedInUrl,
                github = profileEntity.githubUrl,
                portfolio = profileEntity.portfolioUrl
            )
        }

        val realName = EmailDraftBuilder.resolveRealName(
            masterResume,
            profileEntity.fullName,
            profileEntity.email
        )
        val realEmail = masterResume.email.trim().ifBlank { profileEntity.email.trim() }

        // 1. Keyword benchmark (7-day Room cache first)
        val benchmark = keywordBenchmarker.benchmarkForRole(job.title, job.description)

        // 2. Single structured Gemini evaluation + tailoring call (with retry/fallback + identity guard)
        val eval = geminiClient.evaluateAndTailorJob(
            job = job,
            masterResume = masterResume.copy(
                fullName = if (realName != "Your Name") realName else masterResume.fullName,
                email = realEmail
            ),
            benchmarkContext = benchmark.contextText
        ).getOrElse { return@withContext Result.failure(it) }

        val safeTailoredResume = eval.tailoredResume.copy(
            fullName = if (realName != "Your Name") realName else eval.tailoredResume.fullName,
            email = realEmail.ifBlank { eval.tailoredResume.email }
        )

        // 3. Build 1-page ATS-proof PDF on device
        val pdfResult = runCatching {
            atsPdfBuilder.buildResumePdf(safeTailoredResume, job.title)
        }.getOrElse { return@withContext Result.failure(it) }

        val (fallbackEmailSubj, fallbackEmailBody) = EmailDraftBuilder.buildColdApplicationEmail(
            job = job,
            resume = masterResume,
            fallbackName = realName,
            fallbackEmail = realEmail
        )
        val finalEmailSubject = eval.emailSubject.ifBlank { fallbackEmailSubj }
        val finalEmailBody = eval.emailBody.ifBlank { fallbackEmailBody }

        val mergedChangeLog = (eval.changeLog + pdfResult.trimLog).distinct()
        val matchedKeywords = (
            eval.keywordAnalysis.mustHaveMatched +
                eval.keywordAnalysis.preferredMatched +
                eval.keywordAnalysis.verbPhrasesMatched
            ).distinct()
        val gapKeywords = eval.keywordAnalysis.genuineGaps.distinct()
        val now = System.currentTimeMillis()

        // 4. Persist updated JobEntity
        val updatedJob = job.copy(
            matchScore = eval.matchScore.coerceIn(0, 100),
            matchRationale = eval.matchRationale,
            roleMode = eval.roleMode.name,
            isRemote = eval.isRemote || job.isRemote,
            isNcr = eval.isNcr || job.isNcr,
            hasRedFlags = eval.redFlags.isNotEmpty(),
            redFlagsJson = json.encodeToString(eval.redFlags),
            contactEmail = eval.emailTo.ifBlank { job.contactEmail },
            contactName = eval.contactName.ifBlank { job.contactName },
            updatedAt = now
        )
        repository.updateJob(updatedJob)

        // 5. Persist ApplicationEntity in READY stage
        val application = ApplicationEntity(
            jobId = job.id,
            stage = JobStage.READY.name,
            tailoredPdfPath = pdfResult.file.absolutePath,
            tailoredPdfFilename = pdfResult.filename,
            tailoredJson = json.encodeToString(safeTailoredResume),
            keywordsMatchedJson = json.encodeToString(matchedKeywords),
            keywordsGapsJson = json.encodeToString(gapKeywords),
            changeLogJson = json.encodeToString(mergedChangeLog),
            redFlagsJson = json.encodeToString(eval.redFlags),
            emailSubject = finalEmailSubject,
            emailBody = finalEmailBody,
            emailTo = eval.emailTo.ifBlank { job.contactEmail },
            sentAt = null,
            updatedAt = now
        )
        val savedAppId = repository.upsertApplication(application)
        val savedApplication = application.copy(id = savedAppId)

        // 6. Save pending Referral draft if recruiter/referrer email & draft exist (requires explicit approval!)
        val targetReferralEmail = eval.emailTo.ifBlank { job.contactEmail }.trim()
        if (targetReferralEmail.isNotBlank() && eval.referralDraftBody.isNotBlank()) {
            runCatching {
                repository.upsertReferral(
                    ReferralEntity(
                        jobId = job.id,
                        personName = eval.contactName.ifBlank { "Hiring Contact" },
                        company = job.company,
                        role = job.title,
                        contactEmail = targetReferralEmail,
                        linkedInUrl = "",
                        draftSubject = eval.referralDraftSubject.ifBlank { "Referral inquiry: ${job.title}" },
                        draftMessage = eval.referralDraftBody,
                        status = ReferralStatus.PENDING.name,
                        sentAt = null,
                        createdAt = now
                    )
                )
            }
        }

        Result.success(savedApplication)
    }
}
