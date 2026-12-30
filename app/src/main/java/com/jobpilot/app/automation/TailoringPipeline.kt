package com.jobpilot.app.automation

import com.jobpilot.app.automation.EmailRecipientValidator
import com.jobpilot.app.data.db.ApplicationEntity
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.EducationEntry
import com.jobpilot.app.data.model.JobStage
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.repo.JobPilotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Orchestrates the full end-to-end tailoring workflow for a single job:
 * 1. Load cached Master Resume from Room and merge [ApplicantProfile] fields if provided.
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
    private val json: Json,
    private val aiRouter: AiRouter? = null
) {
    private val aiProvider: AiProvider
        get() = aiRouter ?: geminiClient
    /**
     * One-tap Smart Apply helper: returns the existing tailored [ApplicationEntity] immediately
     * if its PDF file is already present on disk, otherwise runs [tailorJob] automatically.
     */
    suspend fun ensureTailoredApplication(
        job: JobEntity,
        applicantProfile: ApplicantProfile? = null
    ): Result<ApplicationEntity> =
        withContext(Dispatchers.IO) {
            val existing = repository.getApplicationByJobId(job.id)
            val existingLooksComplete = if (existing != null && existing.tailoredPdfPath.isNotBlank()) {
                val file = File(existing.tailoredPdfPath)
                if (file.exists() && file.length() > 1024L) {
                    val parsed = runCatching {
                        json.decodeFromString<com.jobpilot.app.data.model.TailoredResumeOutput>(existing.tailoredJson)
                    }.getOrNull()
                    parsed != null && (
                        parsed.projects.isNotEmpty() ||
                            parsed.experiences.isNotEmpty() ||
                            parsed.skillLines.isNotEmpty()
                        )
                } else false
            } else false
            if (existingLooksComplete && existing != null) {
                return@withContext Result.success(existing)
            }
            tailorJob(job, applicantProfile)
        }

    suspend fun tailorJob(
        job: JobEntity,
        applicantProfile: ApplicantProfile? = null
    ): Result<ApplicationEntity> = withContext(Dispatchers.IO) {
        val profileEntity = repository.resumeProfile.firstOrNull()
            ?: return@withContext Result.failure(
                IllegalStateException(
                    "Master Resume not uploaded yet. Go to Profile -> BYO Engine -> Master Resume PDF first."
                )
            )

        val baseResume = runCatching {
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

        // Automatically repair any CID-shifted (-29) rawText stored in Room DB from earlier uploads!
        val cleanRawText = ResumeParser.normalizeCidShiftedText(profileEntity.rawText)

        // Re-hydrate missing projects/skills/experiences from cleanRawText so existing DB resumes
        // uploaded during onboarding (or before NVIDIA wiring) NEVER render a blank PDF.
        val hydratedResume = if (
            (baseResume.projects.isEmpty() || baseResume.skills.isEmpty()) &&
            cleanRawText.isNotBlank()
        ) {
            val localSections = ResumeParser.parseStructuredSectionsLocally(cleanRawText)
            baseResume.copy(
                summary = baseResume.summary.ifBlank { localSections.summary },
                education = baseResume.education.ifEmpty { localSections.education },
                experiences = baseResume.experiences.ifEmpty { localSections.experiences },
                projects = baseResume.projects.ifEmpty { localSections.projects },
                skills = baseResume.skills.ifEmpty { localSections.skills }
            )
        } else {
            baseResume
        }

        // Merge real ApplicantProfile fields (name, email, phone, location, links, college, CGPA) before AI
        val masterResume = mergeApplicantProfile(hydratedResume, applicantProfile)

        val realName = EmailDraftBuilder.resolveRealName(
            resume = masterResume,
            fallbackName = profileEntity.fullName,
            fallbackEmail = profileEntity.email,
            applicantProfile = applicantProfile
        )
        val realEmail = masterResume.email.trim().ifBlank { profileEntity.email.trim() }

        // 1. Keyword benchmark (7-day Room cache first)
        val benchmark = keywordBenchmarker.benchmarkForRole(job.title, job.description)

        // 2. Single structured AI evaluation + tailoring call with hard 30s timeout so tailoring never hangs.
        val evalResult = withTimeoutOrNull(TAILOR_TIMEOUT_MS) {
            aiProvider.evaluateAndTailorJob(
                job = job,
                masterResume = masterResume.copy(
                    fullName = if (realName != "Candidate") realName else masterResume.fullName,
                    email = realEmail
                ),
                benchmarkContext = benchmark.contextText,
                masterResumeRawText = cleanRawText
            )
        } ?: Result.failure(
            java.util.concurrent.TimeoutException(
                "AI tailoring timed out after ${TAILOR_TIMEOUT_MS / 1000}s. Tap Retry or generate a clean deterministic ATS PDF from your locked Master Resume."
            )
        )
        val eval = evalResult.getOrElse {
            // Deterministic fallback: generate clean ATS PDF from locked Master Resume (keyword-reordered projects)
            val fallbackBundle = ApplicationBundleGenerator.buildDeterministicFallbackBundle(
                job = job,
                masterResume = masterResume.copy(
                    education = sanitizeEducation(masterResume.education, applicantProfile, cleanRawText)
                ),
                applicantProfile = applicantProfile
            )
            val fallbackPdf = runCatching {
                atsPdfBuilder.buildResumePdf(fallbackBundle.tailoredResume, job.title, job.id)
            }.getOrElse { return@withContext Result.failure(it) }
            val fallbackSafeEmail = if (EmailRecipientValidator.isBlocked(job.contactEmail.trim())) "" else job.contactEmail.trim()
            val fallbackApp = ApplicationEntity(
                jobId = job.id,
                tailoredPdfPath = fallbackPdf.file.absolutePath,
                tailoredPdfFilename = fallbackPdf.filename,
                tailoredJson = json.encodeToString(fallbackBundle.tailoredResume),
                keywordsMatchedJson = json.encodeToString(emptyList<String>()),
                keywordsGapsJson = json.encodeToString(emptyList<String>()),
                changeLogJson = json.encodeToString(
                    listOf("AI fallback (${it.message ?: "error"}) — built locked Master Resume PDF with JD-reordered projects.") +
                        fallbackPdf.trimLog
                ),
                emailTo = fallbackSafeEmail,
                emailSubject = fallbackBundle.coldEmailSubject,
                emailBody = fallbackBundle.coldEmailBody,
                stage = JobStage.READY.name,
                updatedAt = System.currentTimeMillis()
            )
            val savedId = repository.upsertApplication(fallbackApp)
            return@withContext Result.success(fallbackApp.copy(id = savedId))
        }

        val safeEducation = sanitizeEducation(
            entries = eval.tailoredResume.education,
            profile = applicantProfile,
            rawText = cleanRawText
        )

        // 2b. Zero-hallucination Entity Lock & proper-noun typo autocorrect + skill evidence check
        val entityLock = ResumeEntityLock.buildLock(
            resume = masterResume.copy(education = safeEducation),
            profile = applicantProfile,
            rawText = cleanRawText
        )
        val (lockedResumeRaw, lockAuditLog) = ResumeEntityLock.verifyAndLockTailoredResume(
            tailored = eval.tailoredResume.copy(
                fullName = if (realName != "Candidate") realName else eval.tailoredResume.fullName,
                email = realEmail.ifBlank { eval.tailoredResume.email },
                education = safeEducation
            ),
            lock = entityLock
        )

        // ZERO-PROJECT-DELETION SAFETY NET: never let an LLM strip all projects or skills.
        val safeTailoredResume = lockedResumeRaw.copy(
            projects = lockedResumeRaw.projects.ifEmpty {
                masterResume.projects.map { p ->
                    com.jobpilot.app.data.model.TailoredProject(
                        title = p.title,
                        techStack = p.techStack,
                        link = p.link,
                        bullets = p.bullets
                    )
                }
            },
            experiences = lockedResumeRaw.experiences.ifEmpty {
                masterResume.experiences.map { e ->
                    com.jobpilot.app.data.model.TailoredExperience(
                        role = e.role,
                        company = e.company,
                        location = e.location,
                        dateRange = e.dateRange,
                        bullets = e.bullets
                    )
                }
            },
            skillLines = lockedResumeRaw.skillLines.ifEmpty {
                masterResume.skills.map { s ->
                    com.jobpilot.app.data.model.SkillCategoryLine(s.category, s.skills)
                }
            }
        )

        // Guard against producing a blank PDF (header+education only) when rawText has real content
        if (safeTailoredResume.projects.isEmpty() &&
            safeTailoredResume.experiences.isEmpty() &&
            safeTailoredResume.skillLines.isEmpty()
        ) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Tailored resume came back without projects or skills. Re-upload your Master Resume PDF in Profile and try again."
                )
            )
        }

        // 3. Build 1-page ATS-proof PDF on device (per-job directory avoids overwriting same-role PDFs)
        val pdfResult = runCatching {
            atsPdfBuilder.buildResumePdf(safeTailoredResume, job.title, job.id)
        }.getOrElse { return@withContext Result.failure(it) }

        val (fallbackEmailSubj, fallbackEmailBody) = EmailDraftBuilder.buildColdApplicationEmail(
            job = job,
            resume = masterResume,
            fallbackName = realName,
            fallbackEmail = realEmail,
            applicantProfile = applicantProfile
        )
        val finalEmailSubject = eval.emailSubject.ifBlank { fallbackEmailSubj }
        val finalEmailBody = eval.emailBody.ifBlank { fallbackEmailBody }

        val mergedChangeLog = (eval.changeLog + lockAuditLog + pdfResult.trimLog).distinct()
        val matchedKeywords = (
            eval.keywordAnalysis.mustHaveMatched +
                eval.keywordAnalysis.preferredMatched +
                eval.keywordAnalysis.verbPhrasesMatched
            ).distinct()
        val gapKeywords = eval.keywordAnalysis.genuineGaps.distinct()
        val now = System.currentTimeMillis()

        // HARD EMAIL-PROVENANCE GUARD: never trust an AI-invented email address!
        val candidateAiEmail = eval.emailTo.trim()
        val rawVerifiedEmail = when {
            job.contactEmail.isNotBlank() -> job.contactEmail.trim()
            candidateAiEmail.isNotBlank() && (
                job.description.contains(candidateAiEmail, ignoreCase = true) ||
                    job.url.contains(candidateAiEmail, ignoreCase = true)
                ) -> candidateAiEmail
            else -> ""
        }
        // Never trust / propagate a job-board or generic role mailbox as the recipient.
        val verifiedEmailTo = if (EmailRecipientValidator.isBlocked(rawVerifiedEmail)) ""
            else rawVerifiedEmail

        // 4. Persist updated JobEntity
        val updatedJob = job.copy(
            matchScore = eval.matchScore.coerceIn(0, 100),
            matchRationale = eval.matchRationale,
            roleMode = eval.roleMode.name,
            isRemote = eval.isRemote || job.isRemote,
            isNcr = eval.isNcr || job.isNcr,
            hasRedFlags = eval.redFlags.isNotEmpty(),
            redFlagsJson = json.encodeToString(eval.redFlags),
            contactEmail = verifiedEmailTo,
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
            emailTo = verifiedEmailTo,
            sentAt = null,
            updatedAt = now
        )
        val savedAppId = repository.upsertApplication(application)
        val savedApplication = application.copy(id = savedAppId)

        // 6. Save pending Referral draft ONLY when a REAL verified email exists (never invented!)
        val targetReferralEmail = verifiedEmailTo
        if (targetReferralEmail.isNotBlank() && eval.referralDraftBody.isNotBlank()) {
            val sanitizedRefBody = eval.referralDraftBody
            runCatching {
                repository.upsertReferral(
                    ReferralEntity(
                        jobId = job.id,
                        personName = eval.contactName.ifBlank { job.contactName.ifBlank { "Hiring Contact" } },
                        company = job.company,
                        role = job.title,
                        contactEmail = targetReferralEmail,
                        linkedInUrl = "",
                        draftSubject = eval.referralDraftSubject.ifBlank { "Referral inquiry: ${job.title}" },
                        draftMessage = sanitizedRefBody,
                        status = ReferralStatus.PENDING.name,
                        sentAt = null,
                        createdAt = now
                    )
                )
            }
        }

        Result.success(savedApplication)
    }

    private fun mergeApplicantProfile(
        resume: ResumeProfileData,
        profile: ApplicantProfile?
    ): ResumeProfileData {
        if (profile == null) return resume
        val mergedEdu = if (resume.education.isEmpty() && profile.college.isNotBlank()) {
            listOf(
                EducationEntry(
                    institution = profile.college.trim(),
                    degree = listOf(profile.degree.trim(), profile.branch.trim()).filter { it.isNotBlank() }.joinToString(" in "),
                    location = profile.currentLocation.trim(),
                    dateRange = profile.graduationYear.trim(),
                    gpa = profile.cgpa.trim()
                )
            )
        } else if (resume.education.isNotEmpty() && profile.cgpa.isNotBlank()) {
            resume.education.mapIndexed { idx, entry ->
                if (idx == 0 && entry.gpa.isBlank()) entry.copy(gpa = profile.cgpa.trim()) else entry
            }
        } else {
            resume.education
        }

        return resume.copy(
            fullName = profile.fullName.trim().ifBlank { resume.fullName },
            email = profile.email.trim().ifBlank { resume.email },
            phone = profile.phone.trim().ifBlank { resume.phone },
            location = profile.currentLocation.trim().ifBlank { resume.location },
            linkedIn = profile.linkedInUrl.trim().ifBlank { resume.linkedIn },
            github = profile.githubUrl.trim().ifBlank { resume.github },
            portfolio = profile.portfolioUrl.trim().ifBlank { resume.portfolio },
            education = mergedEdu
        )
    }

    /**
     * Prevents hallucinated/bare "Expected Graduation" dates without a year by enforcing
     * the candidate's real graduation year from [profile] or raw resume text.
     */
    private fun sanitizeEducation(
        entries: List<EducationEntry>,
        profile: ApplicantProfile?,
        rawText: String
    ): List<EducationEntry> {
        val realGradYear = profile?.graduationYear?.trim()?.takeIf { YEAR_REGEX.containsMatchIn(it) }
            ?: EXPECTED_GRAD_YEAR_REGEX.find(rawText)?.groupValues?.getOrNull(1).orEmpty()
        val realRangeFromRaw = EDU_RANGE_REGEX.find(rawText)?.value?.trim().orEmpty()

        val sourceEntries = if (entries.isEmpty() && profile != null && profile.college.isNotBlank()) {
            listOf(
                EducationEntry(
                    institution = profile.college.trim(),
                    degree = listOf(profile.degree.trim(), profile.branch.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" in "),
                    location = profile.currentLocation.trim(),
                    dateRange = realRangeFromRaw.ifBlank {
                        if (realGradYear.isNotBlank()) "Expected $realGradYear" else ""
                    },
                    gpa = profile.cgpa.trim()
                )
            )
        } else {
            entries
        }

        return sourceEntries.mapIndexed { idx, entry ->
            val rawDate = entry.dateRange.trim()
            val hasYear = YEAR_REGEX.containsMatchIn(rawDate)
            val fixedDate = when {
                hasYear -> rawDate
                rawDate.contains("expected", ignoreCase = true) ||
                    rawDate.contains("grad", ignoreCase = true) ||
                    rawDate.isBlank() -> {
                    when {
                        realRangeFromRaw.isNotBlank() && idx == 0 -> realRangeFromRaw
                        realGradYear.isNotBlank() -> "Expected $realGradYear"
                        else -> ""
                    }
                }
                else -> rawDate
            }

            val cleanedHighlights = entry.highlights.mapNotNull { h ->
                val trimmed = h.trim()
                val bareExpected = (trimmed.contains("expected graduation", ignoreCase = true) ||
                    trimmed.contains("expected grad", ignoreCase = true)) &&
                    !YEAR_REGEX.containsMatchIn(trimmed)
                when {
                    !bareExpected -> trimmed
                    realGradYear.isNotBlank() -> "Expected Graduation: $realGradYear"
                    else -> null
                }
            }

            val fixedGpa = entry.gpa.ifBlank {
                if (idx == 0) profile?.cgpa?.trim().orEmpty() else ""
            }
            val fixedInstitution = entry.institution.ifBlank {
                if (idx == 0) profile?.college?.trim().orEmpty() else ""
            }

            entry.copy(
                institution = fixedInstitution,
                dateRange = fixedDate,
                gpa = fixedGpa,
                highlights = cleanedHighlights
            )
        }
    }

    companion object {
        private const val TAILOR_TIMEOUT_MS = 45_000L
        private val YEAR_REGEX = Regex("\\b(19|20)\\d{2}\\b")
        private val EXPECTED_GRAD_YEAR_REGEX = Regex(
            "(?:expected\\s+grad(?:uation)?|grad(?:uating)?|class\\s+of)[:\\s\\-–—]*(20\\d{2})",
            RegexOption.IGNORE_CASE
        )
        private val EDU_RANGE_REGEX = Regex(
            "\\b(20\\d{2})\\s*[-–—]\\s*(20\\d{2})\\b"
        )
    }
}
