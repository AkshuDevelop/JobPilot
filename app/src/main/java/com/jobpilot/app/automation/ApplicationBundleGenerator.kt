package com.jobpilot.app.automation

import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.SkillCategoryLine
import com.jobpilot.app.data.model.TailoredExperience
import com.jobpilot.app.data.model.TailoredProject
import com.jobpilot.app.data.model.TailoredResumeOutput
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class ApplicationBundle(
    val tailoredResume: TailoredResumeOutput,
    val coldEmailSubject: String = "",
    val coldEmailBody: String = "",
    val linkedinDm: String = "",
    val coverNote: String = ""
)

/**
 * Single-shot Application Bundle generator combining tailored resume JSON (all projects preserved
 * and locked via [ResumeEntityLock]), cold email (<150w Hook-Proof-Ask), LinkedIn DM, and cover note
 * into ONE LLM call — plus a deterministic zero-AI fallback so users are never blocked.
 */
object ApplicationBundleGenerator {

    private val parser = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseBundleJson(rawJson: String): Result<ApplicationBundle> {
        val cleaned = rawJson.trim()
            .removePrefix("```json").removePrefix("```JSON").removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val slice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        return runCatching {
            parser.decodeFromString<ApplicationBundle>(slice)
        }
    }

    /**
     * Builds a clean, strictly honest 1-page tailored resume bundle directly from the locked
     * Master Resume (reordering projects by JD keyword overlap, preserving ALL projects).
     */
    fun buildDeterministicFallbackBundle(
        job: JobEntity,
        masterResume: ResumeProfileData,
        applicantProfile: ApplicantProfile? = null
    ): ApplicationBundle {
        val jdTokens = tokenize("${job.title} ${job.description}")
        val orderedProjects = masterResume.projects
            .map { p ->
                val pTokens = tokenize("${p.title} ${p.techStack} ${p.bullets.joinToString(" ")}")
                p to pTokens.intersect(jdTokens).size
            }
            .sortedByDescending { it.second }
            .map { (p, _) ->
                TailoredProject(
                    title = p.title,
                    techStack = p.techStack,
                    link = p.link,
                    bullets = p.bullets
                )
            }

        val realName = EmailDraftBuilder.resolveRealName(
            resume = masterResume,
            fallbackName = masterResume.fullName,
            fallbackEmail = masterResume.email,
            applicantProfile = applicantProfile
        )
        val rawTailored = TailoredResumeOutput(
            fullName = realName,
            email = masterResume.email,
            phone = masterResume.phone,
            location = masterResume.location,
            linkedIn = masterResume.linkedIn,
            github = masterResume.github,
            portfolio = masterResume.portfolio,
            summary = masterResume.summary,
            education = masterResume.education,
            experiences = masterResume.experiences.map { e ->
                TailoredExperience(
                    role = e.role,
                    company = e.company,
                    location = e.location,
                    dateRange = e.dateRange,
                    bullets = e.bullets
                )
            },
            projects = orderedProjects,
            skillLines = masterResume.skills.map { SkillCategoryLine(it.category, it.skills) },
            certifications = masterResume.certifications
        )

        val lock = ResumeEntityLock.buildLock(masterResume, applicantProfile)
        val (lockedResume, _) = ResumeEntityLock.verifyAndLockTailoredResume(rawTailored, lock)
        val (emailSubject, emailBody) = EmailDraftBuilder.buildHookProofAskEmail(
            job = job,
            resume = masterResume,
            fallbackName = realName,
            fallbackEmail = masterResume.email,
            applicantProfile = applicantProfile
        )
        val dm = "Hi, I applied for ${job.title} at ${job.company}. " +
            "I built ${orderedProjects.firstOrNull()?.title ?: "several relevant projects"} matching your stack — happy to share my tailored resume if you're open to referring!"
        val coverNote = "Excited to contribute to ${job.title} at ${job.company}. " +
            orderedProjects.take(2).joinToString(" ") { p ->
                "Built ${p.title} (${p.techStack})."
            }.ifBlank { "My background aligns closely with the role requirements." }

        return ApplicationBundle(
            tailoredResume = lockedResume,
            coldEmailSubject = emailSubject,
            coldEmailBody = emailBody,
            linkedinDm = dm,
            coverNote = coverNote
        )
    }

    private fun tokenize(text: String): Set<String> =
        Regex("[a-z0-9+#.-]{2,}")
            .findAll(text.lowercase(Locale.US))
            .map { it.value }
            .toSet()
}
