package com.jobpilot.app.data.model

import com.jobpilot.app.data.db.ResumeProfileEntity
import java.util.Locale

data class JobValidityResult(
    val status: String,
    val redFlags: List<String>,
    val matchScore: Int,
    val matchRationale: String
)

object JobValidityChecker {
    private val SCAM_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("\\b(registration fee|pay to apply|processing fee|security deposit|application fee|paid training fee|refundable deposit)\\b", RegexOption.IGNORE_CASE) to
            "Asks for a fee or security deposit",
        Regex("\\b(training bond|service bond|employment bond|bond of \\d+\\s*(year|yr|month))\\b", RegexOption.IGNORE_CASE) to
            "Mentions a training or service bond",
        Regex("\\b(unpaid internship|unpaid role|unpaid position|volunteer only|no stipend|without stipend)\\b", RegexOption.IGNORE_CASE) to
            "Unpaid / no-stipend role",
        Regex("\\b(whatsapp only|ping on whatsapp|message on whatsapp|telegram only|join telegram|t\\.me/|wa\\.me/)\\b", RegexOption.IGNORE_CASE) to
            "WhatsApp/Telegram-only recruiter contact",
        Regex("\\b(mlm|multi[- ]level marketing|network marketing|commission[- ]only|100% commission|earn \\d+k daily|guaranteed income)\\b", RegexOption.IGNORE_CASE) to
            "MLM / commission-only bait language"
    )

    private val NON_TECH_EXCLUSIONS: List<String> = listOf(
        "head of marketing", "marketing manager", "growth marketing", "digital marketing",
        "communications", "public relations", "pr manager",
        "sales executive", "account executive", "sales manager", "business development",
        "hr manager", "human resources", "people ops", "people operations",
        "recruiter", "talent acquisition",
        "legal counsel", "attorney", "lawyer",
        "finance manager", "accountant", "accounting", "payroll",
        "event manager", "social media manager", "content writer", "copywriter",
        "customer support", "office manager", "facilities", "bookkeeper"
    )

    private val EXECUTIVE_TITLE_REGEX = Regex(
        "\\b(vp|vice president|chief|cxo|cto|cfo|cmo|coo|director|head of|svp|evp)\\b",
        RegexOption.IGNORE_CASE
    )

    private val SENIOR_IC_REGEX = Regex(
        "\\b(principal|staff engineer|distinguished)\\b",
        RegexOption.IGNORE_CASE
    )

    private val SHORTENER_REGEX = Regex(
        "https?://(bit\\.ly|tinyurl\\.com|t\\.co|shorturl\\.at|rb\\.gy|is\\.gd|cutt\\.ly)/",
        RegexOption.IGNORE_CASE
    )

    private val GENERIC_EMAIL_DOMAINS = setOf(
        "gmail.com", "yahoo.com", "hotmail.com", "outlook.com", "rediffmail.com", "icloud.com"
    )

    private val TRUSTED_BOARD_PATTERNS = listOf(
        "greenhouse.io",
        "lever.co",
        "ashbyhq.com",
        "myworkdayjobs.com",
        "workday",
        "wellfound.com",
        "workatastartup.com",
        "linkedin.com",
        "internshala.com",
        "naukri.com",
        "instahyre.com",
        "unstop.com",
        "remotive.com",
        "arbeitnow.com",
        "jobicy.com",
        "remoteok.com"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "will", "have", "are",
        "you", "our", "all", "can", "who", "role", "job", "work", "team", "experience",
        "using", "years", "year", "looking", "hiring", "intern", "internship", "fresher",
        "full", "time", "part", "remote", "hybrid", "india", "good", "strong", "ability",
        "skills", "required", "preferred", "responsibilities", "qualifications"
    )

    /**
     * Deterministic gate blocking non-tech / executive mismatches (e.g. "Head of Marketing
     * and Communications") unless that keyword is explicitly requested in [targetRoles].
     */
    fun isRelevantToTargetRoles(
        title: String,
        description: String = "",
        targetRoles: List<String> = emptyList()
    ): Boolean {
        val titleLower = title.lowercase(Locale.US).trim()
        if (titleLower.isBlank()) return false

        val rolesLower = targetRoles.map { it.lowercase(Locale.US).trim() }.filter { it.isNotBlank() }
        val wantsExecutiveOrNonTech = { term: String ->
            rolesLower.any { role -> role.contains(term) }
        }

        // Hard-exclude non-tech / executive mismatches unless explicitly in user's target roles
        for (term in NON_TECH_EXCLUSIONS) {
            if (term in titleLower && !wantsExecutiveOrNonTech(term)) {
                return false
            }
        }

        val seekingEarlyCareer = rolesLower.any { role ->
            "intern" in role || "fresher" in role || "junior" in role || "sde" in role || "entry" in role
        }
        if (seekingEarlyCareer && EXECUTIVE_TITLE_REGEX.containsMatchIn(titleLower)) {
            val explicitlyWanted = rolesLower.any { role ->
                EXECUTIVE_TITLE_REGEX.containsMatchIn(role)
            }
            if (!explicitlyWanted) return false
        }

        if (rolesLower.isEmpty()) return true

        val roleTokens = rolesLower.flatMap { tokenize(it) }.toSet()
        if (roleTokens.isEmpty()) return true

        val haystackLower = "$titleLower ${description.take(400).lowercase(Locale.US)}"
        val titleMatches = roleTokens.any { token ->
            Regex("\\b${Regex.escape(token)}\\b").containsMatchIn(titleLower)
        }
        if (titleMatches) return true

        // Fallback: allow generic tech engineering titles when the user targets software/dev roles
        val coreTechTitle = Regex(
            "\\b(software|engineer|developer|android|kotlin|backend|frontend|full[- ]?stack|machine learning|ml|ai|llm|genai|data scientist|data engineer|python|devops|sre|sde|research|intern)\\b",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(titleLower)
        if (coreTechTitle) return true

        // Otherwise require at least 2 role token matches in the snippet/description
        val descHits = roleTokens.count { token ->
            Regex("\\b${Regex.escape(token)}\\b").containsMatchIn(haystackLower)
        }
        return descHits >= 2
    }

    fun evaluate(
        title: String,
        company: String,
        location: String,
        url: String,
        source: String,
        description: String,
        contactEmail: String,
        isRemote: Boolean,
        resume: ResumeProfileEntity? = null,
        targetRoles: List<String> = emptyList(),
        preferredLocations: List<String> = emptyList(),
        expandNearby: Boolean = true,
        includeRemote: Boolean = true
    ): JobValidityResult {
        val combinedText = "$title\n$company\n$description\n$url"
        val lowerText = combinedText.lowercase(Locale.US)
        val lowerUrl = url.lowercase(Locale.US)
        val lowerSource = source.lowercase(Locale.US)

        val redFlags = mutableListOf<String>()
        var severeFlags = 0

        for ((regex, label) in SCAM_PATTERNS) {
            if (regex.containsMatchIn(combinedText)) {
                redFlags.add(label)
                if (label.contains("fee", ignoreCase = true) ||
                    label.contains("MLM", ignoreCase = true) ||
                    label.contains("WhatsApp", ignoreCase = true)
                ) {
                    severeFlags++
                }
            }
        }

        if (SHORTENER_REGEX.containsMatchIn(url)) {
            redFlags.add("Uses a shortened URL")
        }

        val emailDomain = contactEmail.substringAfter('@', "").lowercase(Locale.US)
        val hasGenericEmail = emailDomain in GENERIC_EMAIL_DOMAINS
        val hasCorporateEmail = emailDomain.isNotBlank() && !hasGenericEmail

        if (company.isBlank() && hasGenericEmail) {
            redFlags.add("Missing company name with generic email ($emailDomain)")
            severeFlags++
        }

        // Positive validity signals
        val trustedBoard = TRUSTED_BOARD_PATTERNS.any { it in lowerUrl || it in lowerSource }
        val hasDecentDescription = description.trim().length >= 120
        val hasKnownCompany = company.trim().length >= 2

        val validityStatus = when {
            severeFlags > 0 || redFlags.size >= 3 -> JobValidityStatus.LIKELY_SCAM.name
            redFlags.isNotEmpty() -> JobValidityStatus.CAUTION.name
            (trustedBoard && hasKnownCompany) || (hasCorporateEmail && hasDecentDescription) ->
                JobValidityStatus.VERIFIED.name
            else -> JobValidityStatus.CAUTION.name
        }

        // Baseline match score (0..100) heavily driven by role relevance + resume skill overlap
        val (score, rationale) = computeMatchScore(
            title = title,
            description = description,
            location = location,
            isRemote = isRemote,
            lowerText = lowerText,
            resume = resume,
            targetRoles = targetRoles,
            preferredLocations = preferredLocations,
            expandNearby = expandNearby,
            includeRemote = includeRemote,
            validityStatus = validityStatus,
            redFlagsCount = redFlags.size
        )

        return JobValidityResult(
            status = validityStatus,
            redFlags = redFlags.distinct(),
            matchScore = score,
            matchRationale = rationale
        )
    }

    private fun computeMatchScore(
        title: String,
        description: String,
        location: String,
        isRemote: Boolean,
        lowerText: String,
        resume: ResumeProfileEntity?,
        targetRoles: List<String>,
        preferredLocations: List<String>,
        expandNearby: Boolean,
        includeRemote: Boolean,
        validityStatus: String,
        redFlagsCount: Int
    ): Pair<Int, String> {
        val titleLower = title.lowercase(Locale.US)
        val rolesLower = targetRoles.map { it.lowercase(Locale.US).trim() }.filter { it.isNotBlank() }
        val roleRelevant = isRelevantToTargetRoles(title, description, targetRoles)

        var score = if (roleRelevant) 36 else 18
        val reasons = mutableListOf<String>()

        if (!roleRelevant) {
            reasons.add("Outside target role focus")
        }

        // 1. Target role title alignment (dominant weight: up to +32)
        val roleTokens = rolesLower.flatMap { tokenize(it) }.toSet()
        if (roleTokens.isNotEmpty()) {
            val exactRolePhrase = rolesLower.any { it.length >= 4 && it in titleLower }
            val titleMatches = roleTokens.count { token ->
                Regex("\\b${Regex.escape(token)}\\b").containsMatchIn(titleLower)
            }
            val descMatches = roleTokens.count { token ->
                Regex("\\b${Regex.escape(token)}\\b").containsMatchIn(lowerText)
            }
            val roleBoost = ((if (exactRolePhrase) 14 else 0) + titleMatches * 8 + descMatches * 2)
                .coerceAtMost(32)
            if (roleBoost > 0) {
                score += roleBoost
                if (titleMatches > 0 || exactRolePhrase) reasons.add("Strong role match")
            }
        }

        // 2. Seniority penalty for early-career targets
        val seekingEarlyCareer = rolesLower.any {
            "intern" in it || "fresher" in it || "junior" in it || "sde" in it
        }
        if (seekingEarlyCareer) {
            when {
                EXECUTIVE_TITLE_REGEX.containsMatchIn(titleLower) -> {
                    score -= 32
                    reasons.add("Executive seniority mismatch")
                }
                SENIOR_IC_REGEX.containsMatchIn(titleLower) -> {
                    score -= 18
                    reasons.add("Principal/Staff seniority")
                }
            }
        }

        // 3. Resume keyword overlap (up to +26)
        val resumeText = buildString {
            if (resume != null) {
                append(resume.rawText)
                append(' ')
                append(resume.parsedJson)
            }
        }
        val resumeKeywords = extractTopKeywords(resumeText, limit = 35)
        if (resumeKeywords.isNotEmpty()) {
            val hits = resumeKeywords.count { kw -> kw in lowerText }
            val ratio = hits.toDouble() / minOf(resumeKeywords.size, 12).coerceAtLeast(1)
            val resumeBoost = (ratio * 26).toInt().coerceIn(0, 26)
            score += resumeBoost
            if (hits >= 3) reasons.add("$hits resume skill matches")
        }

        // 4. Location / Remote fit (up to +10)
        val expandedPref = if (preferredLocations.isNotEmpty()) {
            LocationClusterHelper.expandLocations(preferredLocations.joinToString(","), expandNearby)
        } else {
            emptyList()
        }
        if (LocationClusterHelper.matchesUserLocations(location, isRemote, expandedPref, includeRemote)) {
            score += 10
            reasons.add(if (isRemote && includeRemote) "Remote friendly" else "Preferred location")
        }

        // 5. Validity penalty/bonus
        when (validityStatus) {
            JobValidityStatus.VERIFIED.name -> score += 4
            JobValidityStatus.LIKELY_SCAM.name -> score -= 35
            else -> score -= (redFlagsCount * 6)
        }

        val cappedScore = if (!roleRelevant) score.coerceIn(5, 34) else score.coerceIn(5, 98)
        val rationale = if (reasons.isNotEmpty()) {
            reasons.joinToString(" · ")
        } else {
            when (validityStatus) {
                JobValidityStatus.LIKELY_SCAM.name -> "Flagged with scam risk signals"
                JobValidityStatus.VERIFIED.name -> "Verified source (add resume for deeper match)"
                else -> "Baseline heuristic score"
            }
        }
        return cappedScore to rationale
    }

    private fun tokenize(text: String): List<String> {
        return text.lowercase(Locale.US)
            .split(Regex("[^a-z0-9+#]+"))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in STOP_WORDS }
    }

    private fun extractTopKeywords(text: String, limit: Int): Set<String> {
        if (text.isBlank()) return emptySet()
        return tokenize(text)
            .filter { it.length >= 3 || it in setOf("ai", "ml", "go", "c++", "js", "ts", "sql") }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
            .toSet()
    }
}
