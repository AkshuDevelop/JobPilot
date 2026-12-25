package com.jobpilot.app.data.network

import com.jobpilot.app.automation.EmailRecipientValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.Locale
import java.util.concurrent.TimeUnit

data class FetchedJobDetails(
    val fullDescription: String,
    val location: String = "",
    val contactEmails: List<String> = emptyList(),
    val yearsRequired: Int? = null,
    val isJsShellOnly: Boolean = false,
    val companyName: String = "",
    val isClosed: Boolean = false,
    val closedReason: String = ""
)

class JdPageFetcher(
    private val httpClient: OkHttpClient
) {
    private val fetchClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun fetchFullJobPage(
        url: String,
        cookieHeader: String = ""
    ): FetchedJobDetails? = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return@withContext null
        }

        val reqBuilder = Request.Builder()
            .url(trimmed)
            .addHeader("Accept", "text/html,application/xhtml+xml")
            .addHeader(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
        if (cookieHeader.isNotBlank()) {
            reqBuilder.addHeader("Cookie", cookieHeader)
        }

        var httpCode = 0
        var finalUrl = trimmed
        val html = runCatching {
            fetchClient.newCall(reqBuilder.build()).execute().use { response ->
                httpCode = response.code
                finalUrl = response.request.url.toString()
                if (httpCode == 404 || httpCode == 410) return@use ""
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull() ?: return@withContext null

        if (httpCode == 404 || httpCode == 410) {
            return@withContext FetchedJobDetails(
                fullDescription = "",
                isClosed = true,
                closedReason = "HTTP $httpCode"
            )
        }
        val redirectedToSearch = finalUrl != trimmed &&
            !JobUrlFilter.isIndividualJobUrl(finalUrl) &&
            (finalUrl.contains("/jobs/search", ignoreCase = true) ||
                finalUrl.contains("/jobs-in-", ignoreCase = true))
        if (redirectedToSearch) {
            return@withContext FetchedJobDetails(
                fullDescription = "",
                isClosed = true,
                closedReason = "Redirected to search/directory page"
            )
        }

        extractFromHtml(html, finalUrl)
    }

    fun extractFromHtml(html: String, url: String = ""): FetchedJobDetails {
        val doc = Jsoup.parse(html, url)

        // Extract structured company name BEFORE stripping <script> tags.
        val companyName = extractCompanyName(doc)

        doc.select("script, style, nav, footer, header, noscript, iframe, svg").remove()

        val mainEl = doc.selectFirst("article, main, [role=main], .job-description, #job-description, .posting")
            ?: doc.body()
        val rawText = mainEl?.text().orEmpty()
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .take(12_000)

        val closedReason = detectClosedReason(rawText)

        val emails = EMAIL_REGEX.findAll(rawText)
            .map { it.value.trim().lowercase(Locale.US) }
            .filterNot { email ->
                INVALID_EMAIL_SUFFIXES.any { email.endsWith(it) } ||
                    email.contains("example.com") ||
                    email.contains("sentry.io") ||
                    email.contains("wixpress.com") ||
                    EmailRecipientValidator.isBlocked(email)
            }
            .distinct()
            .take(5)
            .toList()

        val yearsRequired = YEARS_REGEX.findAll(rawText)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 0..20 }
            .minOrNull()

        val location = doc.selectFirst("[data-test=location], .location, .posting-categories .location")
            ?.text()
            ?.trim()
            .orEmpty()

        return FetchedJobDetails(
            fullDescription = rawText,
            location = location,
            contactEmails = emails,
            yearsRequired = yearsRequired,
            isJsShellOnly = rawText.length < 180 && closedReason.isBlank(),
            companyName = companyName,
            isClosed = closedReason.isNotBlank(),
            closedReason = closedReason
        )
    }

    companion object {
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val YEARS_REGEX = Regex("\\b(\\d{1,2})\\+?\\s*(?:years?|yrs?)\\b", RegexOption.IGNORE_CASE)
        private val INVALID_EMAIL_SUFFIXES = listOf(".png", ".jpg", ".jpeg", ".gif", ".svg", ".webp")
        private val JSON_LD_ORG_REGEX = Regex(
            "\"hiringOrganization\"\\s*:\\s*\\{[^{}]*\"name\"\\s*:\\s*\"([^\"]{2,80})\"",
            RegexOption.IGNORE_CASE
        )
        private val CLOSED_MARKERS = listOf(
            "no longer accepting applications",
            "job expired",
            "this job has expired",
            "position filled",
            "position has been filled",
            "listing closed",
            "this job is no longer available",
            "this listing is no longer available",
            "application closed",
            "applications are closed",
            "job posting has closed"
        )
        private val PLACEHOLDER_COMPANY_NAMES = setOf(
            "", "company", "unknown", "n/a", "na", "hiring", "confidential", "none", "tbd"
        )

        /**
         * Pure JVM-testable detector returning the matched closed-job marker or blank if still live.
         */
        fun detectClosedReason(text: String): String {
            if (text.isBlank()) return ""
            val lower = text.lowercase(Locale.US)
            return CLOSED_MARKERS.firstOrNull { marker -> lower.contains(marker) }.orEmpty()
        }

        /**
         * Pure JVM-testable check rejecting placeholder company names.
         */
        fun isPlaceholderCompany(name: String): Boolean {
            val norm = name.trim().lowercase(Locale.US)
            return norm in PLACEHOLDER_COMPANY_NAMES
        }

        /**
         * Extracts the real employer name from JSON-LD `hiringOrganization.name`, OpenGraph meta,
         * or `<title>` patterns (`"at <Company>"`, `"<Role> - <Company>"`).
         */
        fun extractCompanyName(doc: org.jsoup.nodes.Document): String {
            // 1. JSON-LD hiringOrganization.name
            for (script in doc.select("script[type=application/ld+json]")) {
                val match = JSON_LD_ORG_REGEX.find(script.data())?.groupValues?.get(1)?.trim().orEmpty()
                if (!isPlaceholderCompany(match)) return match
            }
            // 2. Title patterns: "Role at Company | Board" or "Role - Company"
            val title = doc.title().trim()
            if (title.isNotBlank()) {
                val withoutBoard = title.split("|").first().trim()
                val atMatch = Regex("\\bat\\s+([^|–—-]{2,60})$", RegexOption.IGNORE_CASE)
                    .find(withoutBoard)?.groupValues?.get(1)?.trim().orEmpty()
                if (!isPlaceholderCompany(atMatch)) return atMatch
                val parts = withoutBoard.split(Regex("\\s+[-–—]\\s+"))
                if (parts.size >= 2) {
                    val candidate = parts.last().trim()
                    if (!isPlaceholderCompany(candidate) && candidate.length in 2..60 &&
                        !candidate.contains("intern", ignoreCase = true) &&
                        !candidate.contains("engineer", ignoreCase = true)
                    ) {
                        return candidate
                    }
                }
            }
            // 3. og:site_name (only if not a known job board)
            val ogSite = doc.selectFirst("meta[property=og:site_name]")?.attr("content")?.trim().orEmpty()
            val boardNames = setOf("linkedin", "naukri", "indeed", "internshala", "wellfound", "unstop", "instahyre", "glassdoor")
            if (!isPlaceholderCompany(ogSite) && ogSite.lowercase(Locale.US) !in boardNames) {
                return ogSite
            }
            return ""
        }
    }
}
