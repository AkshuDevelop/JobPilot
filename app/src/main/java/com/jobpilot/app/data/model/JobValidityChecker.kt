package com.jobpilot.app.data.model

import com.jobpilot.app.data.db.ResumeProfileEntity
import java.util.Locale

data class JobValidityResult(
    val status: String,
    val redFlags: List<String>,
    val matchScore: Int,
    val matchRationale: String
)

data class GateResult(
    val passed: Boolean,
    val reason: String = ""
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

    private val SENIOR_LEVEL_REGEX = Regex(
        "\\b(senior|sr\\.?|lead|staff|principal|architect|manager|head|director|vp|vice president|chief|distinguished|founding|iii|iv|v|l4|l5|l6)\\b",
        RegexOption.IGNORE_CASE
    )

    private val HIGH_EXP_JD_REGEX = Regex(
        "\\b([3-9]|1[0-9])\\+?\\s*(years?|yrs?)\\s+(of\\s+)?(?:[A-Za-z+#./-]+\\s+){0,2}(experience|exp)\\b",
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

    data class CompensationInfo(
        val isPaid: Boolean = true,
        val minStipendMonthlyInr: Int = 0,
        val maxStipendMonthlyInr: Int = 0,
        val label: String = ""
    )

    private val UNPAID_KEYWORDS = listOf(
        "unpaid", "no stipend", "without stipend", "stipend: na", "stipend n/a",
        "performance based only", "commission only", "₹0", "rs 0", "inr 0",
        "zero stipend", "honorarium", "volunteer"
    )

    /**
     * True when the posting was discovered within the last 24 hours (used for the "Fresh" badge).
     * [now] is injectable for deterministic unit tests.
     */
    fun isFreshPosted(postedAtMillis: Long, now: Long = System.currentTimeMillis()): Boolean {
        return postedAtMillis > 0 && (now - postedAtMillis) <= 24 * 60 * 60 * 1000
    }

    /**
     * True when the posting is stale / ghost: older than 21 days with no recent activity.
     * Ghost jobs are listings that stay up long after the role is filled or cancelled.
     * [now] is injectable for deterministic unit tests.
     */
    fun isGhostJob(postedAtMillis: Long, now: Long = System.currentTimeMillis()): Boolean {
        return postedAtMillis > 0 && (now - postedAtMillis) > 21L * 24 * 60 * 60 * 1000
    }

    private val ASSIGNMENT_TRAP_KEYWORDS = listOf(
        "assignment", "test task", "sample work", "trial work", "take home",
        "home assignment", "coding test", "technical test", "skill test",
        "free work", "spec work", "unpaid assignment", "pilot project"
    )

    private val COURSE_FEE_KEYWORDS = listOf(
        "course fee", "training fee", "certification fee", "placement fee",
        "enrollment fee", "join fee", "registration fee", "processing fee"
    )

    /**
     * Pure gate flagging unpaid assignment traps and course-fee/commission scams
     * before AI scoring. Returns the reason string when flagged, null when clean.
     */
    fun flagAssignmentTrapAndCourseFee(title: String, description: String): String? {
        val combined = "$title\n$description".lowercase(Locale.US)
        if (ASSIGNMENT_TRAP_KEYWORDS.any { kw -> kw in combined }) {
            return "Unpaid assignment trap detected"
        }
        if (COURSE_FEE_KEYWORDS.any { kw -> kw in combined }) {
            return "Course / training fee scam detected"
        }
        return null
    }

    private val STIPEND_AMOUNT_REGEX = Regex(
        """(?:₹|rs\.?|inr|rupees?)\s*(\d{1,3}(?:,\d{3})*|\d{2,6})(?!\d)(?!\s*k)\s*(?:per\s*month|/month|/mo|monthly|stipend|pm)?""",
        RegexOption.IGNORE_CASE
    )
    private val STIPEND_K_REGEX = Regex(
        """(?:₹|rs\.?|inr)\s*(\d{1,3}(?:,\d{3})*|\d{1,3})\s*k\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Parses compensation from portal card salary text + JD body.
     * Returns isPaid=false when the text signals unpaid/volunteer/performance-only.
     */
    fun parseCompensation(text: String): CompensationInfo {
        val lower = text.lowercase(Locale.US)
        if (UNPAID_KEYWORDS.any { kw -> kw in lower }) {
            return CompensationInfo(
                isPaid = false,
                minStipendMonthlyInr = 0,
                maxStipendMonthlyInr = 0,
                label = "Unpaid"
            )
        }
        val amounts = mutableListOf<Int>()
        STIPEND_AMOUNT_REGEX.findAll(lower).forEach { m ->
            val raw = m.groupValues[1].replace(",", "")
            raw.toIntOrNull()?.let { amounts += it }
        }
        STIPEND_K_REGEX.findAll(lower).forEach { m ->
            val raw = m.groupValues[1].replace(",", "")
            raw.toIntOrNull()?.let { amounts += it * 1000 }
        }
        if (amounts.isNotEmpty()) {
            val min = amounts.minOrNull() ?: 0
            val max = amounts.maxOrNull() ?: 0
            val label = when {
                min == max -> "₹$min/month"
                else -> "₹$min – ₹$max/month"
            }
            return CompensationInfo(isPaid = true, minStipendMonthlyInr = min, maxStipendMonthlyInr = max, label = label)
        }
        // Paid signal present but no amount parsed (e.g. "stipend", "salary")
        if (listOf("stipend", "salary", "ctc", "per month", "/month", "monthly").any { kw -> kw in lower }) {
            return CompensationInfo(isPaid = true, minStipendMonthlyInr = 0, maxStipendMonthlyInr = 0, label = "Paid")
        }
        return CompensationInfo(isPaid = true, minStipendMonthlyInr = 0, maxStipendMonthlyInr = 0, label = "")
    }

    /**
     * Pure gate enforcing Paid Only (default ON) and the Minimum Monthly Stipend floor
     * before any AI scoring runs.
     */
    fun passesPaidStipendGate(
        compensation: CompensationInfo,
        paidOnly: Boolean,
        minStipendFloor: Int
    ): Boolean {
        if (paidOnly && !compensation.isPaid) return false
        if (minStipendFloor > 0 && compensation.minStipendMonthlyInr > 0 &&
            compensation.minStipendMonthlyInr < minStipendFloor
        ) {
            return false
        }
        return true
    }

    private val CURATED_TECH_KEYWORDS: List<String> = listOf(
        "kotlin", "android", "jetpack compose", "coroutines", "mvvm", "hilt", "dagger",
        "java", "javascript", "typescript", "react", "react native", "next.js", "vue", "angular",
        "node.js", "express", "vite", "tailwind", "html", "css", "redux", "graphql",
        "python", "fastapi", "django", "flask", "pandas", "numpy", "scikit-learn",
        "sql", "postgresql", "postgres", "mysql", "mongodb", "sqlite", "room", "redis", "firebase", "supabase",
        "webrtc", "socket.io", "websocket", "rest", "rest api", "grpc", "microservices",
        "gemini", "openai", "llm", "genai", "rag", "langchain", "hugging face", "nlp",
        "machine learning", "deep learning", "ml", "ai", "pytorch", "tensorflow", "opencv", "computer vision",
        "docker", "kubernetes", "aws", "gcp", "azure", "ci/cd", "github actions", "terraform",
        "git", "linux", "bash", "shell", "fish", "php", "laravel",
        "c++", "c#", "go", "golang", "rust", "ruby", "rails", "scala",
        "flutter", "dart", "swift", "ios", "ktor", "spring boot", "junit", "pytest",
        "data science", "data engineering", "etl", "spark", "airflow", "kafka", "elastic"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "will", "have", "are",
        "you", "our", "all", "can", "who", "role", "job", "work", "team", "experience",
        "using", "years", "year", "looking", "hiring", "intern", "internship", "fresher",
        "full", "time", "part", "remote", "hybrid", "india", "good", "strong", "ability",
        "skills", "required", "preferred", "responsibilities", "qualifications"
    )

    private val INDIA_ELIGIBLE_REGEX = Regex(
        "\\b(india|worldwide|anywhere|global|apac|asia|remote\\s*[-–(,]?\\s*global)\\b",
        RegexOption.IGNORE_CASE
    )

    private val FOREIGN_LOCK_REGEX = Regex(
        "\\b(us only|u\\.s\\. only|usa only|united states only|must be authorized to work in the us|must be authorized to work in the u\\.s|u\\.s\\. work authorization|us work authorization|us citizen|u\\.s\\. citizen|eu only|uk only|europe only|north america only|canada only|australia only|latam only|emea only|germany only|no sponsorship|san francisco|new york|seattle|austin|boston|chicago|los angeles|toronto|vancouver|london|berlin|munich|paris|amsterdam|dublin)\\b",
        RegexOption.IGNORE_CASE
    )

    private val US_STATE_LOC_REGEX = Regex(
        "(?:,\\s*|\\b)(CA|NY|TX|WA|MA)(?:\\b|\\s*$)"
    )

    private val INDIAN_CITY_NAMES = listOf(
        "mumbai", "navi mumbai", "thane", "pune",
        "bangalore", "bengaluru", "whitefield", "electronic city", "mysore", "mysuru",
        "hyderabad", "secunderabad", "gachibowli", "hitec city",
        "chennai", "coimbatore", "madurai",
        "kolkata", "salt lake",
        "ahmedabad", "gandhinagar", "surat", "vadodara", "rajkot",
        "jaipur", "udaipur", "jodhpur",
        "kochi", "cochin", "trivandrum", "thiruvananthapuram", "kozhikode",
        "indore", "bhopal", "nagpur", "nashik",
        "chandigarh", "mohali", "panchkula", "ludhiana", "amritsar",
        "lucknow", "kanpur", "varanasi", "prayagraj",
        "bhubaneswar", "patna", "ranchi", "guwahati", "dehradun",
        "delhi", "new delhi", "gurgaon", "gurugram", "noida", "greater noida", "faridabad", "ghaziabad"
    )

    private val ONSITE_CONTEXT_REGEX = Regex(
        "\\b(on[- ]?site|in[- ]?office|work from office|wfo|office[- ]?based|hybrid|5 days a week|five days a week|relocate to|based in|location\\s*[:\\-])\\b",
        RegexOption.IGNORE_CASE
    )

    /**
     * Pure detector returning a conflicting Indian city when a role requires in-office / on-site /
     * hybrid presence (or explicitly lists a city in location/title) outside [expandedPreferred].
     * Returns null when the city matches [expandedPreferred] or no conflicting office city is found.
     */
    fun detectConflictingOfficeCity(
        title: String,
        location: String,
        description: String,
        expandedPreferred: List<String>
    ): String? {
        if (expandedPreferred.isEmpty()) return null
        val prefSet = expandedPreferred.map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.toSet()
        if (prefSet.isEmpty()) return null

        val locLower = location.lowercase(Locale.US)
        val titleLower = title.lowercase(Locale.US)
        val descLower = description.lowercase(Locale.US)

        // Check if ANY preferred city is explicitly mentioned in location or title.
        val locationHasPreferred = prefSet.any { it in locLower }
        val titleHasPreferred = prefSet.any { it in titleLower }

        // 1. Explicit non-preferred Indian city in location (when no preferred city is listed).
        if (locLower.isNotBlank() && !locationHasPreferred) {
            val found = INDIAN_CITY_NAMES.firstOrNull { city ->
                city !in prefSet && Regex("\\b${Regex.escape(city)}\\b").containsMatchIn(locLower)
            }
            if (found != null) return found
        }

        // 2. Explicit non-preferred Indian city in title (when no preferred city is listed).
        if (!locationHasPreferred && !titleHasPreferred) {
            val foundInTitle = INDIAN_CITY_NAMES.firstOrNull { city ->
                city !in prefSet && Regex("\\b${Regex.escape(city)}\\b").containsMatchIn(titleLower)
            }
            if (foundInTitle != null) return foundInTitle
        }

        // 3. Description demands on-site / in-office / hybrid presence in a non-preferred Indian city
        //    (catches jobs tagged "India" or even "Remote" whose JD actually says "In-office in Mumbai").
        if (ONSITE_CONTEXT_REGEX.containsMatchIn(descLower) || ONSITE_CONTEXT_REGEX.containsMatchIn(locLower)) {
            val descHasPreferredOffice = prefSet.any { city ->
                Regex("\\b${Regex.escape(city)}\\b").containsMatchIn(descLower)
            }
            if (!descHasPreferredOffice && !locationHasPreferred) {
                // Scan a window around each onsite/in-office keyword for a conflicting city name.
                ONSITE_CONTEXT_REGEX.findAll(descLower).forEach { match ->
                    val start = (match.range.first - 40).coerceAtLeast(0)
                    val end = (match.range.last + 80).coerceAtMost(descLower.length)
                    val window = descLower.substring(start, end)
                    val conflict = INDIAN_CITY_NAMES.firstOrNull { city ->
                        city !in prefSet && Regex("\\b${Regex.escape(city)}\\b").containsMatchIn(window)
                    }
                    if (conflict != null) return conflict
                }
            }
        }
        return null
    }

    /**
     * Pure strict city filter: non-remote postings with an explicit city must match at least
     * one city from [expandedPreferred] (e.g. non-remote Chennai/Mumbai/Bangalore is rejected
     * when only Delhi + nearby Gurgaon/Noida/Faridabad/Ghaziabad are selected).
     */
    fun isStrictCityMatch(
        location: String,
        isRemote: Boolean,
        expandedPreferred: List<String>,
        includeRemote: Boolean
    ): Boolean {
        val locLower = location.lowercase(Locale.US).trim()
        val hasOnsiteKeyword = ONSITE_CONTEXT_REGEX.containsMatchIn(locLower)
        val jobIsRemote = !hasOnsiteKeyword && (
            isRemote ||
                "remote" in locLower || "work from home" in locLower || "wfh" in locLower || "anywhere" in locLower
            )
        if (expandedPreferred.isEmpty()) return true
        // If location explicitly names a preferred city, always allow.
        if (expandedPreferred.any { city ->
                val c = city.trim().lowercase(Locale.US)
                c.isNotBlank() && c in locLower
            }
        ) {
            return true
        }
        // If location explicitly names another Indian city, reject when not truly remote.
        val hasOtherIndianCity = INDIAN_CITY_NAMES.any { city ->
            Regex("\\b${Regex.escape(city)}\\b").containsMatchIn(locLower)
        }
        if (hasOtherIndianCity && !jobIsRemote) {
            return false
        }
        if (jobIsRemote && includeRemote) return true
        if (locLower.isBlank() ||
            locLower == "india" ||
            locLower == "pan india" ||
            "multiple locations" in locLower
        ) {
            return includeRemote
        }
        return false
    }

    /**
     * Pure deterministic gate rejecting foreign-restricted jobs, non-matching cities,
     * and seniority/experience mismatches before any AI scoring runs.
     */
    fun passesDeterministicGate(
        title: String,
        location: String,
        description: String,
        userCountry: String = "India",
        preferredLocations: List<String> = emptyList(),
        includeRemote: Boolean = true,
        selectedSeniorities: Set<String> = emptySet(),
        selectedJobTypes: Set<String> = emptySet(),
        expandNearby: Boolean = true,
        isRemote: Boolean = false
    ): GateResult {
        val titleLower = title.lowercase(Locale.US)
        val locLower = location.lowercase(Locale.US)
        val descLower = description.lowercase(Locale.US)
        val combined = "$titleLower\n$locLower\n$descLower"

        // 1. Geo eligibility gate (when userCountry is India)
        if (userCountry.equals("India", ignoreCase = true)) {
            val explicitlyEligible = INDIA_ELIGIBLE_REGEX.containsMatchIn(locLower) ||
                INDIA_ELIGIBLE_REGEX.containsMatchIn(titleLower) ||
                preferredLocations.any { it.isNotBlank() && it.lowercase(Locale.US) in locLower }

            if (!explicitlyEligible) {
                if (FOREIGN_LOCK_REGEX.containsMatchIn(combined) && !INDIA_ELIGIBLE_REGEX.containsMatchIn(descLower)) {
                    return GateResult(false, "Foreign-restricted region")
                }
                if (US_STATE_LOC_REGEX.containsMatchIn(location)) {
                    return GateResult(false, "US state-only location")
                }
            }

            if (preferredLocations.isNotEmpty()) {
                val expanded = LocationClusterHelper.expandLocations(
                    preferredLocations.joinToString(","),
                    expandNearby
                )
                val conflictingCity = detectConflictingOfficeCity(title, location, description, expanded)
                if (conflictingCity != null) {
                    return GateResult(false, "In-office outside preferred city ($conflictingCity)")
                }
                val jobIsRemote = isRemote ||
                    "remote" in locLower || "work from home" in locLower || "wfh" in locLower
                if (!isStrictCityMatch(location, jobIsRemote, expanded, includeRemote)) {
                    return GateResult(false, "Outside selected cities")
                }
            }
        }

        // 2. Seniority / years-of-experience gate
        val hasMidOrSenior = selectedSeniorities.any {
            it.contains("Mid-Level", ignoreCase = true) || it.contains("Senior", ignoreCase = true)
        }
        val earlyOnly = !hasMidOrSenior && (
            selectedSeniorities.any {
                it.contains("Intern", ignoreCase = true) || it.contains("Fresher", ignoreCase = true)
            } || selectedJobTypes.any {
                it.contains("Internship", ignoreCase = true)
            }
        )

        if (earlyOnly) {
            if (SENIOR_LEVEL_REGEX.containsMatchIn(titleLower)) {
                return GateResult(false, "Seniority mismatch: title")
            }
            if (HIGH_EXP_JD_REGEX.containsMatchIn(description)) {
                return GateResult(false, "Requires 3+ years experience")
            }
        }

        // 3. Explicit Internship-only type gate when Internship is selected alone
        if (selectedJobTypes.size == 1 && selectedJobTypes.first().equals("Internship", ignoreCase = true)) {
            val isInternTitle = "intern" in titleLower || "trainee" in titleLower || "apprentice" in titleLower
            if (!isInternTitle && "internship" !in descLower) {
                return GateResult(false, "Not an internship role")
            }
        }

        return GateResult(true)
    }

    /**
     * Extracts real technical skills/languages/frameworks from the user's Master Resume
     * and onboarding skills summary using a curated tech dictionary (~80 keywords).
     */
    fun extractResumeKeywords(
        resume: ResumeProfileEntity?,
        profile: ApplicantProfile? = null
    ): Set<String> {
        val combined = buildString {
            if (resume != null) {
                append(resume.rawText).append(' ')
                append(resume.parsedJson).append(' ')
            }
            if (profile != null) {
                append(profile.skillsSummary).append(' ')
                append(profile.bioPitch).append(' ')
                append(profile.currentRole).append(' ')
                append(profile.branch)
            }
        }.lowercase(Locale.US)

        if (combined.isBlank()) return emptySet()

        return CURATED_TECH_KEYWORDS.filter { keyword ->
            containsKeyword(combined, keyword)
        }.toSet()
    }

    /**
     * Deterministic gate blocking non-tech / executive / senior mismatches when the user
     * is searching for intern/fresher/early-career roles.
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

        val seekingEarlyCareer = isEarlyCareerTarget(rolesLower)
        if (seekingEarlyCareer) {
            if (SENIOR_LEVEL_REGEX.containsMatchIn(titleLower)) {
                return false
            }
            if (HIGH_EXP_JD_REGEX.containsMatchIn(description)) {
                return false
            }
        }

        if (rolesLower.isEmpty()) return true

        val roleTokens = rolesLower.flatMap { tokenize(it) }.toSet()
        if (roleTokens.isEmpty()) return true

        val haystackLower = "$titleLower ${description.take(400).lowercase(Locale.US)}"
        val titleMatches = roleTokens.any { token ->
            containsKeyword(titleLower, token)
        }
        if (titleMatches) return true

        val coreTechTitle = Regex(
            "\\b(software|engineer|developer|android|kotlin|backend|frontend|full[- ]?stack|machine learning|ml|ai|llm|genai|data scientist|data engineer|python|devops|sre|sde|research|intern|fresher|trainee|graduate)\\b",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(titleLower)
        if (coreTechTitle) return true

        val descHits = roleTokens.count { token ->
            containsKeyword(haystackLower, token)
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
        includeRemote: Boolean = true,
        applicantProfile: ApplicantProfile? = null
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

        val (score, rationale) = computeMatchScore(
            title = title,
            description = description,
            location = location,
            isRemote = isRemote,
            lowerText = lowerText,
            resume = resume,
            applicantProfile = applicantProfile,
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
        applicantProfile: ApplicantProfile?,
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

        var score = if (roleRelevant) 30 else 15
        val reasons = mutableListOf<String>()

        if (!roleRelevant) {
            reasons.add("Outside target role focus")
        }

        // 1. Target role title alignment (up to +24)
        val roleTokens = rolesLower.flatMap { tokenize(it) }.toSet()
        if (roleTokens.isNotEmpty()) {
            val exactRolePhrase = rolesLower.any { it.length >= 4 && it in titleLower }
            val titleMatches = roleTokens.count { token -> containsKeyword(titleLower, token) }
            val descMatches = roleTokens.count { token -> containsKeyword(lowerText, token) }
            val roleBoost = ((if (exactRolePhrase) 10 else 0) + titleMatches * 6 + descMatches)
                .coerceAtMost(24)
            if (roleBoost > 0) {
                score += roleBoost
                if (titleMatches > 0 || exactRolePhrase) reasons.add("Strong role match")
            }
        }

        // 2. Heavy weight on REAL resume tech keyword overlaps (+8 per matched skill, up to +48)
        val resumeSkills = extractResumeKeywords(resume, applicantProfile)
        if (resumeSkills.isNotEmpty()) {
            val matchedSkills = resumeSkills.filter { kw -> containsKeyword(lowerText, kw) }
            val skillBoost = (matchedSkills.size * 8).coerceAtMost(48)
            score += skillBoost
            if (matchedSkills.isNotEmpty()) {
                val preview = matchedSkills.take(4).joinToString(", ")
                val suffix = if (matchedSkills.size > 4) " +${matchedSkills.size - 4}" else ""
                reasons.add("Matches $preview$suffix")
            }
        } else {
            // Fallback generic overlap if no curated tech skills extracted yet
            val fallbackText = buildString {
                if (resume != null) {
                    append(resume.rawText).append(' ').append(resume.parsedJson)
                }
            }
            val fallbackKeywords = extractFallbackKeywords(fallbackText, limit = 25)
            if (fallbackKeywords.isNotEmpty()) {
                val hits = fallbackKeywords.count { kw -> kw in lowerText }
                val ratio = hits.toDouble() / minOf(fallbackKeywords.size, 10).coerceAtLeast(1)
                score += (ratio * 24).toInt().coerceIn(0, 24)
                if (hits >= 3) reasons.add("$hits resume skill matches")
            }
        }

        // 3. Harsh seniority mismatch penalty for early-career searches
        if (isEarlyCareerTarget(rolesLower)) {
            if (SENIOR_LEVEL_REGEX.containsMatchIn(titleLower)) {
                score -= 36
                reasons.add("Seniority mismatch")
            } else if (HIGH_EXP_JD_REGEX.containsMatchIn(description)) {
                score -= 28
                reasons.add("Requires 3+ yrs exp")
            }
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

    private fun isEarlyCareerTarget(rolesLower: List<String>): Boolean {
        val wantsEarly = rolesLower.any { role ->
            "intern" in role || "fresher" in role || "junior" in role ||
                "entry" in role || "student" in role || "trainee" in role || "graduate" in role
        }
        val explicitlyWantsSenior = rolesLower.any { role ->
            "senior" in role || "lead" in role || "staff" in role || "principal" in role
        }
        return wantsEarly && !explicitlyWantsSenior
    }

    private fun containsKeyword(haystackLower: String, keyword: String): Boolean {
        val escaped = Regex.escape(keyword.lowercase(Locale.US))
        return if (keyword.any { !it.isLetterOrDigit() }) {
            Regex("(?<![a-z0-9])$escaped(?![a-z0-9])").containsMatchIn(haystackLower)
        } else {
            Regex("\\b$escaped\\b").containsMatchIn(haystackLower)
        }
    }

    private fun tokenize(text: String): List<String> {
        return text.lowercase(Locale.US)
            .split(Regex("[^a-z0-9+#.]+"))
            .map { it.trim('.') }
            .filter { it.length >= 2 && it !in STOP_WORDS }
    }

    private fun extractFallbackKeywords(text: String, limit: Int): Set<String> {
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
