package com.jobpilot.app.data.network

import com.jobpilot.app.data.model.ParsedPostInfo
import java.util.Locale

class ManualPostParser {
    fun parse(rawText: String): ParsedPostInfo {
        val text = rawText.trim()
        if (text.isBlank()) return ParsedPostInfo()

        val lower = text.lowercase(Locale.US)
        val urls = URL_REGEX.findAll(text).map { cleanUrl(it.value) }.toList()
        val bestUrl = selectBestUrl(urls)
        val email = EMAIL_REGEX.find(text)?.value.orEmpty()
        val isRemote = REMOTE_REGEX.containsMatchIn(lower)
        val isNcr = NCR_REGEX.containsMatchIn(lower)

        val title = extractTitle(text)
        val company = extractCompany(text, email)
        val contactName = extractContactName(text)
        val location = extractLocation(text, isRemote, isNcr)
        val source = inferSource(bestUrl, lower)

        return ParsedPostInfo(
            title = title,
            company = company,
            location = location,
            url = bestUrl,
            description = text,
            contactEmail = email,
            contactName = contactName,
            isRemote = isRemote,
            isNcr = isNcr,
            source = source
        )
    }

    private fun selectBestUrl(urls: List<String>): String {
        if (urls.isEmpty()) return ""
        val priorityPatterns = listOf(
            "docs.google.com/forms",
            "forms.gle",
            "greenhouse.io",
            "lever.co",
            "ashbyhq.com",
            "workable.com",
            "wellfound.com",
            "careers",
            "apply",
            "jobs"
        )
        for (pattern in priorityPatterns) {
            val match = urls.firstOrNull { it.lowercase(Locale.US).contains(pattern) }
            if (match != null) return match
        }
        return urls.first()
    }

    private fun cleanUrl(url: String): String {
        return url.trimEnd('.', ',', ';', ')', ']', '>', '"', '\'')
    }

    private fun extractTitle(text: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }

        val explicitRole = Regex(
            "(?:role|position|job title|title|opening)\\s*[:\\-–]\\s*([^\\n|]{3,70})",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (explicitRole != null) {
            return explicitRole.groupValues[1].trim()
        }

        val hiringMatch = Regex(
            "(?:hiring|looking for|seeking)\\s+(?:an?\\s+)?([^\\n,.!|]{3,60}?(?:intern|engineer|developer|scientist|analyst|designer|architect|manager))",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (hiringMatch != null) {
            return hiringMatch.groupValues[1].trim()
        }

        return lines.firstOrNull { line ->
            !line.startsWith("http", ignoreCase = true) && line.length in 5..80
        } ?: lines.firstOrNull().orEmpty().take(80)
    }

    private fun extractCompany(text: String, email: String): String {
        val explicitCompany = Regex(
            "(?:company|organization|org|startup|team)\\s*[:\\-–]\\s*([^\\n|,]{2,50})",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (explicitCompany != null) {
            return explicitCompany.groupValues[1].trim()
        }

        val atMatch = Regex(
            "\\bat\\s+([A-Z][A-Za-z0-9&.'-]{1,30}(?:\\s+[A-Z][A-Za-z0-9&.'-]{1,20})?)"
        ).find(text)
        if (atMatch != null) {
            val candidate = atMatch.groupValues[1].trim()
            if (candidate.lowercase(Locale.US) !in setOf("least", "most", "home", "all")) {
                return candidate
            }
        }

        val weAtMatch = Regex(
            "\\bwe(?:'re|\\s+are)\\s+hiring\\s+(?:at|for)\\s+([A-Z][A-Za-z0-9&.'-]{1,30})",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (weAtMatch != null) return weAtMatch.groupValues[1].trim()

        if (email.contains('@')) {
            val domain = email.substringAfter('@').substringBefore('.').lowercase(Locale.US)
            if (domain !in FREE_EMAIL_DOMAINS && domain.length >= 2) {
                return domain.replaceFirstChar { it.titlecase(Locale.US) }
            }
        }

        return ""
    }

    private fun extractContactName(text: String): String {
        val match = Regex(
            "(?:contact|reach out to|email|dm|ping|connect with)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)",
            RegexOption.IGNORE_CASE
        ).find(text)
        val candidate = match?.groupValues?.get(1)?.trim().orEmpty()
        val lower = candidate.lowercase(Locale.US)
        return if (lower in setOf("me", "us", "here", "this", "your", "the", "my", "hr", "team")) "" else candidate
    }

    private fun extractLocation(text: String, isRemote: Boolean, isNcr: Boolean): String {
        val explicitLoc = Regex(
            "(?:location|based in|office)\\s*[:\\-–]\\s*([^\\n|]{2,50})",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (explicitLoc != null) {
            return explicitLoc.groupValues[1].trim()
        }

        val lower = text.lowercase(Locale.US)
        return when {
            isRemote && isNcr -> "Remote / Delhi NCR"
            isRemote -> "Remote"
            "gurgaon" in lower || "gurugram" in lower -> "Gurugram, NCR"
            "noida" in lower -> "Noida, NCR"
            "delhi" in lower || "ncr" in lower -> "Delhi NCR"
            else -> ""
        }
    }

    private fun inferSource(url: String, lowerText: String): String {
        val urlLower = url.lowercase(Locale.US)
        return when {
            "docs.google.com/forms" in urlLower || "forms.gle" in urlLower -> "Google Form"
            "linkedin.com" in urlLower || "linkedin" in lowerText -> "LinkedIn Post"
            "x.com" in urlLower || "twitter.com" in urlLower -> "X Post"
            "greenhouse.io" in urlLower -> "Greenhouse"
            "lever.co" in urlLower -> "Lever"
            "ashbyhq.com" in urlLower -> "Ashby"
            else -> "Manual Paste"
        }
    }

    companion object {
        private val URL_REGEX = Regex("https?://\\S+")
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val REMOTE_REGEX = Regex("\\b(remote|work from home|wfh|anywhere|distributed)\\b", RegexOption.IGNORE_CASE)
        private val NCR_REGEX = Regex("\\b(delhi|new delhi|noida|gurgaon|gurugram|faridabad|ghaziabad|ncr)\\b", RegexOption.IGNORE_CASE)
        private val FREE_EMAIL_DOMAINS = setOf(
            "gmail", "yahoo", "outlook", "hotmail", "icloud", "proton", "protonmail", "live", "rediffmail"
        )
    }
}
