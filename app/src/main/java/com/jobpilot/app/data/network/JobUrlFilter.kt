package com.jobpilot.app.data.network

import java.util.Locale

/**
 * Strict positive leaf-URL whitelist rejecting all search-result, directory, and
 * aggregator pages. Default decision is REJECT unless explicitly matched.
 */
object JobUrlFilter {
    private val AGGREGATOR_TITLE_REGEX = Regex(
        "\\b\\d{1,5}\\+?\\s+(?:[a-zA-Z0-9/+.#&-]+\\s+){0,5}(?:jobs|internships?|openings?|vacancies|roles)\\b",
        RegexOption.IGNORE_CASE
    )

    private val EXTRA_AGGREGATOR_TITLE_REGEX = Regex(
        "\\b\\d+\\+?\\s+(?:open\\s+)?jobs\\b|jobs in |internships in |\\btop \\d+\\b",
        RegexOption.IGNORE_CASE
    )

    private val REJECT_URL_PATTERNS: List<Regex> = listOf(
        Regex("linkedin\\.com/jobs/search", RegexOption.IGNORE_CASE),
        Regex("linkedin\\.com/jobs/collections", RegexOption.IGNORE_CASE),
        Regex("linkedin\\.com/jobs/[^/?#]*-jobs", RegexOption.IGNORE_CASE),
        Regex("[?&]keywords=", RegexOption.IGNORE_CASE),
        Regex("naukri\\.com/[^/?#]*-jobs(?:/|$|\\?)", RegexOption.IGNORE_CASE),
        Regex("[^/?#]*-jobs-in-[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("/jobs-in-[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("internshala\\.com/internships/[^/?#]*-internship", RegexOption.IGNORE_CASE),
        Regex("internshala\\.com/jobs/[^/?#]*-jobs", RegexOption.IGNORE_CASE),
        Regex("indeed\\.com/jobs\\?", RegexOption.IGNORE_CASE),
        Regex("indeed\\.com/q-[^/?#]*-jobs", RegexOption.IGNORE_CASE),
        Regex("indeed\\.com/cmp/[^/]+/jobs/?(?:\\?|$)", RegexOption.IGNORE_CASE),
        Regex("glassdoor\\.[^/]+/Job/[^/?#]*jobs", RegexOption.IGNORE_CASE),
        Regex("wellfound\\.com/role/", RegexOption.IGNORE_CASE),
        Regex("wellfound\\.com/location/", RegexOption.IGNORE_CASE),
        Regex("unstop\\.com/(?:internships|jobs)/?(?:\\?|$)", RegexOption.IGNORE_CASE),
        Regex("instahyre\\.com/search-jobs", RegexOption.IGNORE_CASE),
        Regex("workatastartup\\.com/jobs/?(?:\\?|$)", RegexOption.IGNORE_CASE)
    )

    private val ALLOW_URL_PATTERNS: List<Regex> = listOf(
        // LinkedIn individual job / hiring post
        Regex("linkedin\\.com/jobs/view/\\d+", RegexOption.IGNORE_CASE),
        Regex("linkedin\\.com/posts/[^/?#]+", RegexOption.IGNORE_CASE),
        // Naukri individual listing
        Regex("naukri\\.com/job-listings-[^/?#]*\\d{5,}", RegexOption.IGNORE_CASE),
        // Internshala individual detail
        Regex("internshala\\.com/(?:internship|job)/detail/[^/?#]+", RegexOption.IGNORE_CASE),
        // Indeed individual job
        Regex("indeed\\.com/(?:viewjob|rc/clk)\\?.*\\bjk=[A-Za-z0-9]+", RegexOption.IGNORE_CASE),
        // Wellfound individual job
        Regex("wellfound\\.com/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("wellfound\\.com/l/[A-Za-z0-9_-]+", RegexOption.IGNORE_CASE),
        // Unstop individual job/internship
        Regex("unstop\\.com/(?:internships|jobs)/[^/?#]*-\\d+", RegexOption.IGNORE_CASE),
        // Direct ATS & Forms
        Regex("boards\\.greenhouse\\.io/[^/]+/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("job-boards\\.greenhouse\\.io/[^/]+/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("jobs\\.lever\\.co/[^/]+/[0-9a-f-]{8,}", RegexOption.IGNORE_CASE),
        Regex("jobs\\.ashbyhq\\.com/[^/]+/[0-9a-f-]{8,}", RegexOption.IGNORE_CASE),
        Regex("workatastartup\\.com/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("docs\\.google\\.com/forms/d/e/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("docs\\.google\\.com/forms/d/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("forms\\.gle/[A-Za-z0-9]+", RegexOption.IGNORE_CASE),
        // Single-job public API / board URLs
        Regex("instahyre\\.com/job-\\d+", RegexOption.IGNORE_CASE),
        Regex("remotive\\.com/remote-jobs/[^/]+/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("jobicy\\.com/jobs/\\d+", RegexOption.IGNORE_CASE),
        Regex("remoteok\\.com/remote-jobs/[^/?#]+", RegexOption.IGNORE_CASE),
        Regex("arbeitnow\\.com/jobs/companies/[^/]+/[^/?#]+", RegexOption.IGNORE_CASE)
    )

    fun isAggregatorTitle(title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return false
        return AGGREGATOR_TITLE_REGEX.containsMatchIn(trimmed) ||
            EXTRA_AGGREGATOR_TITLE_REGEX.containsMatchIn(trimmed)
    }

    fun isIndividualJobUrl(url: String, title: String = ""): Boolean =
        isIndividualJobListing(url, title)

    fun isIndividualJobListing(url: String, title: String = ""): Boolean {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) return false
        if (isAggregatorTitle(title)) return false

        val normalized = trimmedUrl.lowercase(Locale.US)
        if (!normalized.startsWith("https://") && !normalized.startsWith("http://")) {
            return false
        }

        // Reject currentJobId= unless it is already a /view/ URL
        if ("currentjobid=" in normalized && "/jobs/view/" !in normalized) {
            return false
        }

        if (REJECT_URL_PATTERNS.any { it.containsMatchIn(trimmedUrl) }) {
            return false
        }

        return ALLOW_URL_PATTERNS.any { it.containsMatchIn(trimmedUrl) }
    }
}
