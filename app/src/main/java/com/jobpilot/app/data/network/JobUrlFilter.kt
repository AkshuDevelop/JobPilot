package com.jobpilot.app.data.network

import java.net.URI
import java.util.Locale

/**
 * Pure Kotlin filter rejecting search-result, directory, and aggregator pages
 * so only direct individual job listing URLs are ever ingested into JobPilot.
 */
object JobUrlFilter {
    private val AGGREGATOR_TITLE_REGEX = Regex(
        "\\b\\d{1,5}\\+?\\s+(?:[a-zA-Z0-9/+.#&-]+\\s+){0,5}(?:jobs|internships?|openings?|vacancies|roles)\\b",
        RegexOption.IGNORE_CASE
    )

    private val REJECT_URL_PATTERNS: List<Regex> = listOf(
        Regex("linkedin\\.com/jobs/search", RegexOption.IGNORE_CASE),
        Regex("linkedin\\.com/jobs/collections", RegexOption.IGNORE_CASE),
        Regex("linkedin\\.com/jobs/[^/]*-jobs-[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("indeed\\.com/q-[^/?#]*-jobs", RegexOption.IGNORE_CASE),
        Regex("indeed\\.com/jobs\\?", RegexOption.IGNORE_CASE),
        Regex("indeed\\.com/cmp/[^/]+/jobs/?(?:\\?|$)", RegexOption.IGNORE_CASE),
        Regex("naukri\\.com/[^/]*-jobs-in-[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("naukri\\.com/[^/]*-jobs\\?", RegexOption.IGNORE_CASE),
        Regex("naukri\\.com/jobs-in-[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("internshala\\.com/internships/[^/]*-internship", RegexOption.IGNORE_CASE),
        Regex("internshala\\.com/jobs/[^/]*-jobs", RegexOption.IGNORE_CASE),
        Regex("glassdoor\\.[^/]+/Job/[^/?#]*jobs", RegexOption.IGNORE_CASE),
        Regex("wellfound\\.com/role/", RegexOption.IGNORE_CASE),
        Regex("unstop\\.com/(?:internships|jobs)/?(?:\\?|$)", RegexOption.IGNORE_CASE),
        Regex("instahyre\\.com/search-jobs", RegexOption.IGNORE_CASE),
        Regex("workatastartup\\.com/jobs/?(?:\\?|$)", RegexOption.IGNORE_CASE)
    )

    private val ACCEPT_URL_PATTERNS: List<Regex> = listOf(
        Regex("linkedin\\.com/jobs/view/", RegexOption.IGNORE_CASE),
        Regex("linkedin\\.com/posts/", RegexOption.IGNORE_CASE),
        Regex("internshala\\.com/internship/detail/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("internshala\\.com/job/detail/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("unstop\\.com/(?:internships|jobs)/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("wellfound\\.com/jobs/[a-z0-9][a-z0-9-]+", RegexOption.IGNORE_CASE),
        Regex("boards\\.greenhouse\\.io/[^/]+/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("job-boards\\.greenhouse\\.io/[^/]+/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("jobs\\.lever\\.co/[^/]+/[0-9a-f-]{8,}", RegexOption.IGNORE_CASE),
        Regex("jobs\\.ashbyhq\\.com/[^/]+/[0-9a-f-]{8,}", RegexOption.IGNORE_CASE),
        Regex("workatastartup\\.com/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("docs\\.google\\.com/forms/d/(?:e/)?[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("forms\\.gle/[A-Za-z0-9]+", RegexOption.IGNORE_CASE),
        Regex("naukri\\.com/job-listings-[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("instahyre\\.com/job-\\d+", RegexOption.IGNORE_CASE),
        Regex("remotive\\.com/remote-jobs/[^/]+/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("jobicy\\.com/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("remoteok\\.com/remote-jobs/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("arbeitnow\\.com/jobs/companies/[^/]+/[^/?#]+", RegexOption.IGNORE_CASE)
    )

    private val BARE_DIRECTORY_PATHS = setOf(
        "", "/", "/jobs", "/jobs/", "/careers", "/careers/",
        "/internships", "/internships/", "/openings", "/openings/"
    )

    fun isAggregatorTitle(title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return false
        return AGGREGATOR_TITLE_REGEX.containsMatchIn(trimmed)
    }

    fun isIndividualJobListing(url: String, title: String = ""): Boolean {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) return false
        if (isAggregatorTitle(title)) return false

        val normalized = trimmedUrl.lowercase(Locale.US)
        if (!normalized.startsWith("https://") && !normalized.startsWith("http://")) {
            return false
        }

        if (REJECT_URL_PATTERNS.any { it.containsMatchIn(trimmedUrl) }) {
            return false
        }

        if (ACCEPT_URL_PATTERNS.any { it.containsMatchIn(trimmedUrl) }) {
            return true
        }

        // Allow direct company /careers/<slug> or /jobs/<slug> leaf pages, never bare directories
        val uri = runCatching { URI(trimmedUrl) }.getOrNull() ?: return false
        val path = (uri.path ?: "").lowercase(Locale.US)
        if (path in BARE_DIRECTORY_PATHS) return false

        val hasLeafSegment = Regex("/(?:careers|jobs|positions|openings|role)/[a-z0-9][a-z0-9._-]{3,}/?$")
            .containsMatchIn(path)
        return hasLeafSegment
    }
}
