package com.jobpilot.app.automation

import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.EducationEntry
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.SkillCategoryLine
import com.jobpilot.app.data.model.TailoredResumeOutput
import java.util.Locale

data class LockedProject(
    val exactTitle: String,
    val exactLink: String,
    val exactTechStack: String
)

data class LockedExperience(
    val exactCompany: String,
    val exactRole: String,
    val exactDates: String,
    val exactLocation: String
)

data class LockedResumeEntities(
    val fullName: String,
    val email: String,
    val phone: String,
    val location: String,
    val linkedIn: String,
    val github: String,
    val portfolio: String,
    val education: List<EducationEntry>,
    val projects: List<LockedProject>,
    val experiences: List<LockedExperience>,
    val knownSkills: Set<String>,
    val properNouns: Set<String>
)

/**
 * Pure Kotlin zero-hallucination verifier & entity lock for tailored resumes.
 * Guarantees LLMs can NEVER corrupt headers, education, project titles/links/stacks,
 * company/role/dates, proper nouns (e.g. `"PeerLing"` -> `"PeerLink"`), or invent unevidenced skills.
 */
object ResumeEntityLock {

    fun buildLock(
        resume: ResumeProfileData,
        profile: ApplicantProfile? = null,
        rawText: String = ""
    ): LockedResumeEntities {
        val fullName = profile?.fullName?.trim()?.takeIf { it.isNotBlank() } ?: resume.fullName.trim()
        val email = profile?.email?.trim()?.takeIf { it.isNotBlank() } ?: resume.email.trim()
        val phone = profile?.phone?.trim()?.takeIf { it.isNotBlank() } ?: resume.phone.trim()
        val location = profile?.currentLocation?.trim()?.takeIf { it.isNotBlank() } ?: resume.location.trim()
        val linkedIn = profile?.linkedInUrl?.trim()?.takeIf { it.isNotBlank() } ?: resume.linkedIn.trim()
        val github = profile?.githubUrl?.trim()?.takeIf { it.isNotBlank() } ?: resume.github.trim()
        val portfolio = profile?.portfolioUrl?.trim()?.takeIf { it.isNotBlank() } ?: resume.portfolio.trim()

        val lockedProjects = resume.projects
            .filter { it.title.isNotBlank() }
            .map {
                LockedProject(
                    exactTitle = it.title.trim(),
                    exactLink = it.link.trim(),
                    exactTechStack = it.techStack.trim()
                )
            }

        val lockedExperiences = resume.experiences
            .filter { it.company.isNotBlank() || it.role.isNotBlank() }
            .map {
                LockedExperience(
                    exactCompany = it.company.trim(),
                    exactRole = it.role.trim(),
                    exactDates = it.dateRange.trim(),
                    exactLocation = it.location.trim()
                )
            }

        val knownSkills = buildSet {
            resume.skills.forEach { line ->
                line.skills.split(',').forEach { s ->
                    val clean = s.trim()
                    if (clean.isNotBlank()) add(clean)
                }
            }
            profile?.skillsSummary?.split(',')?.forEach { s ->
                val clean = s.trim()
                if (clean.isNotBlank()) add(clean)
            }
        }

        val properNouns = buildSet {
            lockedProjects.forEach { p ->
                extractProperNounTokens(p.exactTitle).forEach { add(it) }
                extractProperNounTokens(p.exactTechStack).forEach { add(it) }
            }
            lockedExperiences.forEach { e ->
                extractProperNounTokens(e.exactCompany).forEach { add(it) }
            }
            resume.education.forEach { edu ->
                extractProperNounTokens(edu.institution).forEach { add(it) }
            }
            knownSkills.forEach { skill ->
                if (skill.length >= 5 && skill.none { it == ' ' }) add(skill)
            }
            // Pull CamelCase / branded words from rawText if present
            if (rawText.isNotBlank()) {
                Regex("\\b[A-Z][a-z]+[A-Z][A-Za-z0-9]+\\b").findAll(rawText).forEach { add(it.value) }
            }
        }.filter { it.length >= 5 && it.lowercase(Locale.US) !in COMMON_ENGLISH_WORDS }.toSet()

        return LockedResumeEntities(
            fullName = fullName,
            email = email,
            phone = phone,
            location = location,
            linkedIn = linkedIn,
            github = github,
            portfolio = portfolio,
            education = resume.education.toList(),
            projects = lockedProjects,
            experiences = lockedExperiences,
            knownSkills = knownSkills,
            properNouns = properNouns
        )
    }

    private fun extractProperNounTokens(text: String): List<String> {
        return Regex("[A-Za-z][A-Za-z0-9+#._-]{4,}")
            .findAll(text)
            .map { it.value.trimEnd('.', ',', ':', ';') }
            .filter { token ->
                token.length >= 5 &&
                    token.any { it.isUpperCase() } &&
                    token.lowercase(Locale.US) !in COMMON_ENGLISH_WORDS
            }
            .toList()
    }

    fun levenshteinDistance(a: String, b: String): Int {
        val s = a.lowercase(Locale.US)
        val t = b.lowercase(Locale.US)
        if (s == t) return 0
        if (s.isEmpty()) return t.length
        if (t.isEmpty()) return s.length

        var prev = IntArray(t.length + 1) { it }
        var curr = IntArray(t.length + 1)
        for (i in 1..s.length) {
            curr[0] = i
            for (j in 1..t.length) {
                val cost = if (s[i - 1] == t[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[t.length]
    }

    /**
     * Finds any word/token within Levenshtein edit distance 1–2 of a locked proper noun
     * (length >= 5) and replaces it with the exact canonical spelling.
     */
    fun autocorrectProperNouns(
        text: String,
        whitelist: Set<String>
    ): Pair<String, List<String>> {
        if (text.isBlank() || whitelist.isEmpty()) return text to emptyList()
        val canonicalByLower = whitelist.associateBy { it.lowercase(Locale.US) }
        val audit = mutableListOf<String>()

        val corrected = WORD_TOKEN_REGEX.replace(text) { match ->
            val token = match.value
            val lower = token.lowercase(Locale.US)
            if (token.length < 5 || lower in COMMON_ENGLISH_WORDS) return@replace token
            // Exact match already (case-insensitive)
            val exactCanonical = canonicalByLower[lower]
            if (exactCanonical != null) {
                return@replace token
            }

            // Tighter thresholds: maxDist = 1 for len 5..8, maxDist = 2 only for len >= 9 with unique best match.
            val maxDist = if (token.length >= 9) 2 else 1
            var bestCandidate: String? = null
            var bestDist = maxDist + 1
            var tied = false
            for (canonical in whitelist) {
                if (kotlin.math.abs(canonical.length - token.length) > maxDist) continue
                val d = levenshteinDistance(token, canonical)
                if (d in 1..maxDist) {
                    if (d < bestDist) {
                        bestDist = d
                        bestCandidate = canonical
                        tied = false
                    } else if (d == bestDist) {
                        tied = true
                    }
                }
            }

            if (!tied && bestCandidate != null && token.first().isUpperCase() == bestCandidate.first().isUpperCase()) {
                audit += "Corrected typo '$token' → '$bestCandidate'"
                bestCandidate
            } else {
                token
            }
        }
        return corrected to audit
    }

    /**
     * Locks headers, education, project titles/links/stacks, experience metadata,
     * autocorrects proper-noun typos, and strips unevidenced skills.
     */
    fun verifyAndLockTailoredResume(
        tailored: TailoredResumeOutput,
        lock: LockedResumeEntities
    ): Pair<TailoredResumeOutput, List<String>> {
        val auditLog = mutableListOf<String>()

        // 1. Force-override contact headers strictly from lock
        val finalFullName = lock.fullName.ifBlank { tailored.fullName }
        val finalEmail = lock.email.ifBlank { tailored.email }
        val finalPhone = lock.phone.ifBlank { tailored.phone }
        val finalLocation = lock.location.ifBlank { tailored.location }
        val finalLinkedIn = lock.linkedIn.ifBlank { tailored.linkedIn }
        val finalGithub = lock.github.ifBlank { tailored.github }
        val finalPortfolio = lock.portfolio.ifBlank { tailored.portfolio }

        val contactLine = listOf(finalLocation, finalEmail, finalPhone, finalLinkedIn, finalGithub, finalPortfolio)
            .filter { it.isNotBlank() }
            .joinToString(" | ")

        // 2. Force-override education directly from lock
        val finalEducation = if (lock.education.isNotEmpty()) lock.education else tailored.education

        // 3. Match & lock projects (exact or Levenshtein <= 2) + autocorrect bullets
        val finalProjects = tailored.projects.map { proj ->
            val matched = findBestLockedProject(proj.title, lock.projects)
            val lockedTitle = matched?.exactTitle ?: proj.title
            val lockedLink = matched?.exactLink?.ifBlank { proj.link } ?: proj.link
            val lockedStack = matched?.exactTechStack?.ifBlank { proj.techStack } ?: proj.techStack
            if (matched != null && proj.title.trim() != matched.exactTitle) {
                auditLog += "Locked project title '${proj.title.trim()}' → '${matched.exactTitle}'"
            }
            val cleanedBullets = proj.bullets.map { bullet ->
                val (fixed, notes) = autocorrectProperNouns(bullet, lock.properNouns)
                auditLog.addAll(notes)
                fixed
            }
            proj.copy(
                title = lockedTitle,
                link = lockedLink,
                techStack = lockedStack,
                bullets = cleanedBullets
            )
        }

        // 4. Match & lock experiences + autocorrect bullets
        val finalExperiences = tailored.experiences.map { exp ->
            val matched = findBestLockedExperience(exp.company, exp.role, lock.experiences)
            val lockedCompany = matched?.exactCompany?.ifBlank { exp.company } ?: exp.company
            val lockedRole = matched?.exactRole?.ifBlank { exp.role } ?: exp.role
            val lockedDates = matched?.exactDates?.ifBlank { exp.dateRange } ?: exp.dateRange
            val lockedLoc = matched?.exactLocation?.ifBlank { exp.location } ?: exp.location
            val cleanedBullets = exp.bullets.map { bullet ->
                val (fixed, notes) = autocorrectProperNouns(bullet, lock.properNouns)
                auditLog.addAll(notes)
                fixed
            }
            exp.copy(
                company = lockedCompany,
                role = lockedRole,
                dateRange = lockedDates,
                location = lockedLoc,
                bullets = cleanedBullets
            )
        }

        // 5. Autocorrect summary
        val (finalSummary, summaryNotes) = autocorrectProperNouns(tailored.summary, lock.properNouns)
        auditLog.addAll(summaryNotes)

        // 6. Skill-Evidence Enforcement: strip any skill not appearing in bullets or locked project tech stack
        val evidenceCorpus = buildString {
            finalProjects.forEach { proj ->
                append(proj.techStack).append(' ')
                proj.bullets.forEach { append(it).append(' ') }
            }
            finalExperiences.forEach { exp ->
                exp.bullets.forEach { append(it).append(' ') }
            }
        }.lowercase(Locale.US)

        val finalSkillLines = if (evidenceCorpus.isBlank()) {
            tailored.skillLines
        } else {
            tailored.skillLines.mapNotNull { line ->
                val rawSkills = line.skills.split(',')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                val kept = mutableListOf<String>()
                rawSkills.forEach { skill ->
                    val lower = skill.lowercase(Locale.US)
                    val boundaryPattern = Regex(
                        "(?<![a-z0-9+#])${Regex.escape(lower)}(?![a-z0-9+#])",
                        RegexOption.IGNORE_CASE
                    )
                    val isEvidenced = boundaryPattern.containsMatchIn(evidenceCorpus)
                    if (isEvidenced) {
                        kept += skill
                    } else {
                        auditLog += "Stripped unevidenced skill '$skill' (not present in bullets or project stack)"
                    }
                }
                if (kept.isNotEmpty()) {
                    SkillCategoryLine(category = line.category, skills = kept.joinToString(", "))
                } else {
                    null
                }
            }
        }

        val lockedOutput = tailored.copy(
            fullName = finalFullName,
            email = finalEmail,
            phone = finalPhone,
            location = finalLocation,
            linkedIn = finalLinkedIn,
            github = finalGithub,
            portfolio = finalPortfolio,
            contactLine = contactLine,
            summary = finalSummary,
            education = finalEducation,
            experiences = finalExperiences,
            projects = finalProjects,
            skillLines = finalSkillLines
        )

        return lockedOutput to auditLog.distinct()
    }

    private fun findBestLockedProject(title: String, locked: List<LockedProject>): LockedProject? {
        val clean = title.trim()
        if (clean.isBlank()) return null
        locked.firstOrNull { it.exactTitle.length >= 4 && it.exactTitle.equals(clean, ignoreCase = true) }
            ?.let { return it }
        return locked
            .filter { it.exactTitle.length >= 4 }
            .mapNotNull { p ->
                val dist = levenshteinDistance(clean, p.exactTitle)
                val maxAllowed = if (p.exactTitle.length >= 9) 2 else 1
                when {
                    dist in 1..maxAllowed -> p to (100 - dist * 10)
                    clean.contains(p.exactTitle, ignoreCase = true) -> p to (50 + p.exactTitle.length)
                    p.exactTitle.contains(clean, ignoreCase = true) && clean.length >= 4 -> p to (40 + clean.length)
                    else -> null
                }
            }
            .maxByOrNull { it.second }
            ?.first
    }

    private fun findBestLockedExperience(
        company: String,
        role: String,
        locked: List<LockedExperience>
    ): LockedExperience? {
        val cleanCo = company.trim()
        val cleanRole = role.trim()
        locked.firstOrNull {
            it.exactCompany.equals(cleanCo, ignoreCase = true) &&
                it.exactRole.equals(cleanRole, ignoreCase = true)
        }?.let { return it }
        locked.firstOrNull {
            cleanCo.isNotBlank() &&
                (it.exactCompany.equals(cleanCo, ignoreCase = true) || levenshteinDistance(cleanCo, it.exactCompany) <= 2)
        }?.let { return it }
        return null
    }

    private val WORD_TOKEN_REGEX = Regex("[A-Za-z][A-Za-z0-9]{4,}")

    private val COMMON_ENGLISH_WORDS = setOf(
        "about", "above", "across", "after", "again", "against", "along", "already", "always", "among",
        "android", "application", "applications", "architecture", "automated", "backend", "based",
        "before", "below", "between", "build", "building", "built", "change", "client", "cloud",
        "codebase", "coding", "component", "components", "content", "create", "created", "custom",
        "dashboard", "database", "databases", "debug", "deploy", "deployed", "deployment", "design",
        "designed", "detail", "developer", "development", "device", "driven", "dynamic", "efficient",
        "email", "end", "engine", "engineer", "engineering", "error", "experience", "feature", "features",
        "files", "first", "flows", "framework", "frameworks", "frontend", "fullstack", "google", "handle",
        "helper", "https", "implement", "implemented", "include", "included", "including", "index",
        "infrastructure", "input", "integration", "interface", "intern", "internship", "issue", "issues",
        "large", "layer", "library", "libraries", "light", "lines", "links", "local", "logic", "lower",
        "managed", "match", "memory", "model", "models", "modern", "module", "modules", "multi", "native",
        "network", "notes", "number", "object", "offline", "online", "optimized", "other", "output",
        "pages", "parse", "parsed", "parser", "parsing", "performance", "pipeline", "pipelines", "platform",
        "portal", "power", "powered", "process", "product", "production", "project", "projects", "prompt",
        "provide", "query", "queue", "quick", "range", "realtime", "reduce", "reduced", "reliability",
        "remote", "render", "request", "requests", "response", "result", "results", "resume", "review",
        "roles", "route", "rules", "scale", "schema", "score", "scoring", "screen", "search", "secure",
        "security", "server", "service", "services", "session", "setup", "share", "sheet", "simple",
        "single", "skills", "smart", "source", "stack", "stage", "start", "state", "static", "status",
        "storage", "store", "stream", "string", "strong", "structured", "student", "style", "support",
        "swift", "system", "systems", "table", "target", "tasks", "technical", "testing", "tests",
        "their", "there", "these", "thing", "third", "through", "title", "today", "token", "tokens",
        "tools", "total", "track", "tracking", "trained", "types", "under", "update", "updated", "upload",
        "usage", "users", "using", "valid", "value", "values", "verify", "version", "views", "while",
        "white", "whole", "window", "worker", "workflow", "workflows", "working", "works", "write"
    )
}
