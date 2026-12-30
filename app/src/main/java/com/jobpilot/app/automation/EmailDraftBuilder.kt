package com.jobpilot.app.automation

import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ResumeProfileData
import java.util.Locale

/**
 * Pure Kotlin deterministic, human-sounding email draft builder.
 * Guarantees that Smart Apply's "Send Email" and Referral Review drafts are NEVER blank
 * (even when Gemini returns 503 or no API key is configured) and strictly use the candidate's
 * real identity and real matching projects from their Master Resume / ApplicantProfile.
 */
object EmailDraftBuilder {

    /**
     * Derives a clean display name from an email local-part ONLY as a fallback when
     * neither ApplicantProfile nor Master Resume contains a full name.
     */
    fun deriveNameFromEmail(email: String): String {
        val local = email.trim().substringBefore('@')
        if (local.isBlank()) return ""
        val parts = local
            .replace(Regex("[._+-]+"), " ")
            .replace(Regex("\\d+"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.length >= 2 }
        if (parts.isEmpty()) return ""
        return parts.take(3).joinToString(" ") { word ->
            word.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
        }
    }

    /**
     * Resolves the authoritative candidate name strictly from:
     * 1. `applicantProfile.fullName`
     * 2. `resume.fullName`
     * 3. `fallbackName`
     * 4. `deriveNameFromEmail(...)`
     * Never outputs `"Your Name"`.
     */
    fun resolveRealName(
        resume: ResumeProfileData?,
        fallbackName: String,
        fallbackEmail: String = "",
        applicantProfile: ApplicantProfile? = null
    ): String {
        val fromProfile = applicantProfile?.fullName?.trim().orEmpty()
        if (fromProfile.isNotBlank() && !isPlaceholderName(fromProfile)) return fromProfile

        val fromResume = resume?.fullName?.trim().orEmpty()
        if (fromResume.isNotBlank() && !isPlaceholderName(fromResume)) return fromResume

        val fromFallback = fallbackName.trim()
        if (fromFallback.isNotBlank() && !isPlaceholderName(fromFallback)) return fromFallback

        val fromProfileEmail = deriveNameFromEmail(applicantProfile?.email.orEmpty())
        if (fromProfileEmail.isNotBlank()) return fromProfileEmail

        val fromResumeEmail = deriveNameFromEmail(resume?.email.orEmpty())
        if (fromResumeEmail.isNotBlank()) return fromResumeEmail

        val fromFallbackEmail = deriveNameFromEmail(fallbackEmail)
        if (fromFallbackEmail.isNotBlank()) return fromFallbackEmail

        return "Candidate"
    }

    private fun isPlaceholderName(name: String): Boolean {
        val lower = name.trim().lowercase(Locale.US)
        return lower == "your name" || lower == "your_name" || lower == "candidate name"
    }

    /**
     * Builds a concise, genuinely human first-person cold application email.
     * Returns `Pair(subject, body)`.
     */
    fun buildColdApplicationEmail(
        job: JobEntity,
        resume: ResumeProfileData?,
        fallbackName: String,
        fallbackEmail: String,
        applicantProfile: ApplicantProfile? = null
    ): Pair<String, String> {
        val realName = resolveRealName(resume, fallbackName, fallbackEmail, applicantProfile)
        val realEmail = applicantProfile?.email?.trim()?.ifBlank { "" }
            ?.ifBlank { resume?.email?.trim().orEmpty() }
            ?.ifBlank { fallbackEmail.trim() }
            ?: resume?.email?.trim()?.ifBlank { fallbackEmail.trim() }
            ?: fallbackEmail.trim()
        val role = job.title.trim().ifBlank { "this role" }
        val company = job.company.trim().ifBlank { "your team" }
        val greetingName = job.contactName.trim().takeIf {
            it.isNotBlank() && !it.equals("Hiring Contact", ignoreCase = true)
        }?.substringBefore(" ")
        val greeting = if (!greetingName.isNullOrBlank()) "Hi $greetingName," else "Hi $company team,"

        val matchedProjects = selectTopMatchingProjects(job, resume, limit = 2)
        val matchedSkills = extractTopMatchingSkills(job, resume, applicantProfile, limit = 5)

        val subject = "Application for $role - $realName"

        val body = buildString {
            appendLine(greeting)
            appendLine()
            append("I came across the $role opening")
            if (job.company.isNotBlank()) append(" at $company")
            appendLine(" and wanted to reach out directly with my resume attached.")
            appendLine()

            if (matchedProjects.isNotEmpty()) {
                appendLine("A couple of things I have built that map closely to this work:")
                matchedProjects.forEach { proj ->
                    val stackSuffix = if (proj.techStack.isNotBlank()) " (${proj.techStack})" else ""
                    val highlight = proj.bullets.firstOrNull { it.isNotBlank() }?.trim()?.trimEnd('.')
                    if (!highlight.isNullOrBlank()) {
                        appendLine("- ${proj.title}$stackSuffix: $highlight.")
                    } else {
                        appendLine("- ${proj.title}$stackSuffix.")
                    }
                }
                appendLine()
            } else if (matchedSkills.isNotEmpty()) {
                appendLine("Most of my recent hands-on work has been with ${matchedSkills.joinToString(", ")}.")
                appendLine()
            } else if (!applicantProfile?.bioPitch.isNullOrBlank()) {
                appendLine(applicantProfile!!.bioPitch.trim())
                appendLine()
            } else {
                appendLine("I have been building hands-on software projects and would love to contribute to what your team is shipping.")
                appendLine()
            }

            appendLine("If this looks like a fit, I would appreciate a quick chat or the best next step.")

            val github = applicantProfile?.githubUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: resume?.github?.trim()?.takeIf { it.isNotBlank() }
            val linkedIn = applicantProfile?.linkedInUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: resume?.linkedIn?.trim()?.takeIf { it.isNotBlank() }
            val portfolio = applicantProfile?.portfolioUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: resume?.portfolio?.trim()?.takeIf { it.isNotBlank() }

            val links = buildList {
                github?.let { add("GitHub: $it") }
                linkedIn?.let { add("LinkedIn: $it") }
                portfolio?.let { add("Portfolio: $it") }
            }
            if (links.isNotEmpty()) {
                appendLine()
                links.forEach { appendLine(it) }
            }

            appendLine()
            appendLine("Thanks,")
            append(realName)
            if (realEmail.isNotBlank()) {
                append("\n$realEmail")
            }
        }.trim()

        return subject to body
    }

    /**
     * Builds a short, natural referral request note referencing the user's real matching projects.
     * Returns `Pair(subject, body)`.
     */
    fun buildReferralEmail(
        company: String,
        role: String,
        personName: String,
        resume: ResumeProfileData?,
        fallbackName: String,
        applicantProfile: ApplicantProfile? = null
    ): Pair<String, String> {
        val realName = resolveRealName(
            resume = resume,
            fallbackName = fallbackName,
            fallbackEmail = applicantProfile?.email?.ifBlank { resume?.email.orEmpty() } ?: resume?.email.orEmpty(),
            applicantProfile = applicantProfile
        )
        val cleanCompany = company.trim().ifBlank { "your company" }
        val cleanRole = role.trim().ifBlank { "an engineering role" }
        val firstName = personName.trim()
            .takeIf { it.isNotBlank() && !it.equals("Hiring Contact", ignoreCase = true) }
            ?.substringBefore(" ")
        val greeting = if (!firstName.isNullOrBlank()) "Hi $firstName," else "Hi,"

        val fakeJob = JobEntity(
            normalizedUrlHash = "",
            title = cleanRole,
            company = cleanCompany,
            location = "",
            source = "",
            url = "",
            description = "$cleanRole $cleanCompany"
        )
        val topProjects = selectTopMatchingProjects(fakeJob, resume, limit = 2)
        val subject = "Quick question about $cleanRole at $cleanCompany"

        val body = buildString {
            appendLine(greeting)
            appendLine()
            appendLine("I saw you are at $cleanCompany and noticed the $cleanRole opening. I am planning to apply and wondered if you would be open to sharing a referral or a quick pointer on what the team looks for.")
            appendLine()

            if (topProjects.isNotEmpty()) {
                val projDesc = topProjects.joinToString(" and ") { proj ->
                    val stack = if (proj.techStack.isNotBlank()) " (${proj.techStack})" else ""
                    "${proj.title}$stack"
                }
                appendLine("For quick context, I recently built $projDesc.")
                appendLine()
            } else if (!applicantProfile?.skillsSummary.isNullOrBlank()) {
                appendLine("For quick context, I work primarily with ${applicantProfile!!.skillsSummary.trim()}.")
                appendLine()
            }

            appendLine("No worries at all if you are busy. Happy to share my resume right away if it helps.")

            val profileLink = applicantProfile?.githubUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: resume?.github?.trim()?.takeIf { it.isNotBlank() }
                ?: applicantProfile?.linkedInUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: resume?.linkedIn?.trim()?.takeIf { it.isNotBlank() }
            if (!profileLink.isNullOrBlank()) {
                appendLine()
                appendLine(profileLink)
            }

            appendLine()
            appendLine("Best,")
            append(realName)
        }.trim()

        return subject to body
    }

    private fun selectTopMatchingProjects(
        job: JobEntity,
        resume: ResumeProfileData?,
        limit: Int
    ) = resume?.projects.orEmpty()
        .filter { it.title.isNotBlank() }
        .sortedByDescending { proj ->
            val jobWords = tokenize("${job.title} ${job.description}")
            val projWords = tokenize("${proj.title} ${proj.techStack} ${proj.bullets.joinToString(" ")}")
            jobWords.intersect(projWords).size
        }
        .take(limit)

    private fun extractTopMatchingSkills(
        job: JobEntity,
        resume: ResumeProfileData?,
        applicantProfile: ApplicantProfile?,
        limit: Int
    ): List<String> {
        val fromResume = resume?.skills.orEmpty()
            .flatMap { it.skills.split(',') }
        val fromProfile = applicantProfile?.skillsSummary.orEmpty().split(',')
        val allSkills = (fromResume + fromProfile)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        if (allSkills.isEmpty()) return emptyList()

        val jdLower = "${job.title} ${job.description}".lowercase(Locale.US)
        val matched = allSkills.filter { jdLower.contains(it.lowercase(Locale.US)) }
        return (matched + allSkills).distinct().take(limit)
    }

    private fun tokenize(text: String): Set<String> {
        return Regex("[a-z0-9+#.]{2,}")
            .findAll(text.lowercase(Locale.US))
            .map { it.value }
            .filter { it !in STOP_WORDS }
            .toSet()
    }

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "our", "are", "you",
        "will", "have", "has", "was", "were", "can", "into", "about", "team", "role", "work",
        "using", "built", "build", "make", "intern", "developer", "engineer", "software"
    )

    /**
     * Hook-Proof-Ask email: ultra-short cold outreach (<150 words body, subject <50 chars)
     * designed to get a reply, not a rejection. One sentence hook, one project proof, one ask.
     */
    fun buildHookProofAskEmail(
        job: JobEntity,
        resume: ResumeProfileData?,
        fallbackName: String,
        fallbackEmail: String,
        applicantProfile: ApplicantProfile? = null
    ): Pair<String, String> {
        val realName = resolveRealName(resume, fallbackName, fallbackEmail, applicantProfile)
        val role = job.title.trim().ifBlank { "this role" }
        val company = job.company.trim().ifBlank { "your team" }
        val greetingName = job.contactName.trim().takeIf {
            it.isNotBlank() && !it.equals("Hiring Contact", ignoreCase = true)
        }?.substringBefore(" ")
        val greeting = if (!greetingName.isNullOrBlank()) "Hi $greetingName," else "Hi $company team,"

        val matchedProjects = selectTopMatchingProjects(job, resume, limit = 1)
        val projLine = if (matchedProjects.isNotEmpty()) {
            val proj = matchedProjects.first()
            val stack = if (proj.techStack.isNotBlank()) " using ${proj.techStack}" else ""
            val firstBullet = proj.bullets.firstOrNull { it.isNotBlank() }?.trim()?.trimEnd('.')
            if (!firstBullet.isNullOrBlank()) {
                "I built ${proj.title}${stack} — $firstBullet."
            } else {
                "I built ${proj.title}${stack}."
            }
        } else {
            "I build hands-on software and ship production features."
        }

        val subject = "Quick question: $role"
        val body = buildString {
            appendLine(greeting)
            appendLine()
            append("I saw the $role opening at $company and wanted to introduce myself briefly. ")
            appendLine(projLine)
            appendLine()
            append("I’d love to chat for 10 minutes about how I can help your team. Are you open to a brief call this week?")
            appendLine()
            appendLine("Thanks,")
            append(realName)
        }.trim()

        return subject to body
    }

    /**
     * Follow-up email for Day 5-7 / Day 14 after an application was sent.
     * Short, polite, no pressure.
     */
    fun buildFollowUpEmail(
        job: JobEntity,
        resume: ResumeProfileData?,
        fallbackName: String,
        fallbackEmail: String,
        applicantProfile: ApplicantProfile? = null,
        daysSinceApplied: Int
    ): Pair<String, String> {
        val realName = resolveRealName(resume, fallbackName, fallbackEmail, applicantProfile)
        val role = job.title.trim().ifBlank { "this role" }
        val company = job.company.trim().ifBlank { "your team" }
        val greetingName = job.contactName.trim().takeIf {
            it.isNotBlank() && !it.equals("Hiring Contact", ignoreCase = true)
        }?.substringBefore(" ")
        val greeting = if (!greetingName.isNullOrBlank()) "Hi $greetingName," else "Hi $company team,"
        val dayPhrase = when {
            daysSinceApplied <= 7 -> "a few days ago"
            else -> "a couple of weeks ago"
        }

        val subject = "Following up: $role at $company"
        val body = buildString {
            appendLine(greeting)
            appendLine()
            append("I applied for the $role at $company $dayPhrase and wanted to follow up briefly. ")
            appendLine("I’m still very interested and would welcome the chance to discuss how I can contribute. ")
            appendLine("No rush — just let me know if there’s any additional info I can share.")
            appendLine()
            appendLine("Thanks,")
            append(realName)
        }.trim()

        return subject to body
    }
}
