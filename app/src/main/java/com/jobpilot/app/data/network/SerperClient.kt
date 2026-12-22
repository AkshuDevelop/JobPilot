package com.jobpilot.app.data.network

import com.jobpilot.app.data.model.DiscoveredJob
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.model.ReferralCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Locale

class SerperClient(
    private val httpClient: OkHttpClient,
    private val json: Json
) {
    @Serializable
    private data class SerperRequest(
        val q: String,
        val num: Int = 10,
        val gl: String = "in"
    )

    @Serializable
    private data class SerperResponse(
        val organic: List<SerperOrganicResult> = emptyList()
    )

    @Serializable
    private data class SerperOrganicResult(
        val title: String = "",
        val link: String = "",
        val snippet: String = "",
        val date: String = ""
    )

    suspend fun searchHiddenJobs(
        apiKey: String,
        query: String,
        num: Int = 10
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || query.isBlank()) return@withContext emptyList()

        val results = executeSearch(apiKey, query, num.coerceIn(1, 20))
        results.mapNotNull { item ->
            val link = item.link.trim()
            val title = item.title.trim()
            if (link.isBlank() && title.isBlank()) return@mapNotNull null

            val combinedText = "$title\n${item.snippet}"
            val lower = combinedText.lowercase(Locale.US)
            val source = inferSourceFromUrl(link)
            val email = EMAIL_REGEX.find(combinedText)?.value.orEmpty()
            val company = inferCompany(title, item.snippet, link)
            val isRemote = REMOTE_REGEX.containsMatchIn(lower)
            val isNcr = NCR_REGEX.containsMatchIn(lower)
            val location = inferLocation(combinedText, isRemote, isNcr)

            DiscoveredJob(
                title = cleanTitle(title),
                company = company,
                location = location,
                source = source,
                url = link,
                description = item.snippet.trim(),
                isRemote = isRemote,
                isNcr = isNcr,
                contactEmail = email,
                contactName = inferContactName(item.snippet)
            )
        }
    }

    suspend fun searchReferralPeople(
        apiKey: String,
        company: String,
        roleHint: String = "",
        num: Int = 8
    ): List<ReferralCandidate> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || company.isBlank()) return@withContext emptyList()

        val roleClause = if (roleHint.isNotBlank()) {
            """ (engineer OR recruiter OR "hiring manager" OR talent OR founder OR "${roleHint.trim()}")"""
        } else {
            """ (engineer OR recruiter OR "hiring manager" OR talent OR founder)"""
        }
        val query = """site:linkedin.com/in "${company.trim()}"$roleClause"""
        val results = executeSearch(apiKey, query, num.coerceIn(1, 15))

        results.mapNotNull { item ->
            val url = item.link.trim()
            if (!url.contains("linkedin.com/in", ignoreCase = true)) return@mapNotNull null

            val cleaned = item.title
                .replace(Regex("\\s*[|\\-–—]\\s*LinkedIn.*$", RegexOption.IGNORE_CASE), "")
                .trim()
            val parts = cleaned.split(Regex("\\s+[\\-–—|]\\s+"), limit = 2)
            val name = parts.getOrNull(0)?.trim().orEmpty()
            val title = parts.getOrNull(1)?.trim().orEmpty()
            val email = EMAIL_REGEX.find(item.snippet)?.value.orEmpty()

            if (name.isBlank()) return@mapNotNull null
            ReferralCandidate(
                name = name,
                title = title,
                company = company.trim(),
                linkedInUrl = url,
                email = email,
                source = "LinkedIn Dork",
                snippet = item.snippet.trim()
            )
        }
    }

    suspend fun searchBenchmarkPostings(
        apiKey: String,
        roleTitle: String,
        num: Int = 3
    ): List<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || roleTitle.isBlank()) return@withContext emptyList()

        val query = """"$roleTitle" (requirements OR qualifications OR responsibilities) (site:greenhouse.io OR site:lever.co OR site:ashbyhq.com OR site:linkedin.com/jobs)"""
        val results = executeSearch(apiKey, query, num.coerceIn(1, 5))
        results.map { item ->
            val snippet = item.snippet.replace('\n', ' ').trim()
            "${item.title.trim()} | ${item.link.trim()} | $snippet"
        }
    }

    fun buildHiddenJobDorkQueries(
        targetRoles: List<String>,
        preferredLocations: String,
        expandNearby: Boolean,
        includeRemote: Boolean
    ): List<String> {
        val rolesClause = targetRoles
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(5)
            .joinToString(" OR ") { "\"$it\"" }
            .ifBlank { "\"AI ML Intern\" OR \"Android Developer\" OR \"Software Engineer Intern\"" }

        val expandedCities = LocationClusterHelper.expandLocations(preferredLocations, expandNearby)
        val locationTerms = buildList {
            if (includeRemote) add("\"remote\"")
            addAll(expandedCities.take(8).map { "\"$it\"" })
        }
        val locSuffix = if (locationTerms.isNotEmpty()) {
            " (${locationTerms.joinToString(" OR ")})"
        } else {
            ""
        }

        return listOf(
            "site:workatastartup.com ($rolesClause)$locSuffix",
            "site:linkedin.com/jobs ($rolesClause)$locSuffix",
            "site:linkedin.com/posts ($rolesClause) (\"hiring\" OR \"looking for\" OR \"DM\" OR \"send resume\")$locSuffix",
            "site:internshala.com ($rolesClause)$locSuffix",
            "site:instahyre.com ($rolesClause)$locSuffix",
            "site:wellfound.com ($rolesClause)$locSuffix",
            "site:naukri.com ($rolesClause)$locSuffix",
            "site:unstop.com ($rolesClause)$locSuffix",
            "site:docs.google.com/forms ($rolesClause) (\"hiring\" OR \"intern\" OR \"apply\")$locSuffix",
            "(site:greenhouse.io OR site:lever.co OR site:ashbyhq.com) ($rolesClause)$locSuffix",
            "site:x.com ($rolesClause) (\"hiring\" OR \"apply\" OR \"DM\")$locSuffix"
        )
    }

    private fun executeSearch(apiKey: String, query: String, num: Int): List<SerperOrganicResult> {
        val payload = json.encodeToString(SerperRequest(q = query, num = num))
        val request = Request.Builder()
            .url(SERPER_ENDPOINT)
            .addHeader("X-API-KEY", apiKey.trim())
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Serper HTTP ${response.code}: ${response.message}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            return json.decodeFromString<SerperResponse>(body).organic
        }
    }

    private fun inferSourceFromUrl(url: String): String {
        val lower = url.lowercase(Locale.US)
        return when {
            "workatastartup.com" in lower -> "YC"
            "linkedin.com/posts" in lower -> "LinkedIn Post"
            "linkedin.com/jobs" in lower -> "LinkedIn Jobs"
            "internshala.com" in lower -> "Internshala"
            "instahyre.com" in lower -> "Instahyre"
            "wellfound.com" in lower -> "Wellfound"
            "naukri.com" in lower -> "Naukri"
            "unstop.com" in lower -> "Unstop"
            "x.com" in lower || "twitter.com" in lower -> "X Post"
            "docs.google.com/forms" in lower -> "Google Form"
            "greenhouse.io" in lower -> "Greenhouse"
            "lever.co" in lower -> "Lever"
            "ashbyhq.com" in lower -> "Ashby"
            else -> "Web Search"
        }
    }

    private fun cleanTitle(rawTitle: String): String {
        return rawTitle
            .replace(
                Regex("\\s*[|\\-–—]\\s*(LinkedIn|X|Twitter|Greenhouse|Lever|Ashby|Google Forms|Internshala|Wellfound|Naukri).*$", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()
            .ifBlank { rawTitle.trim() }
    }

    private fun inferCompany(title: String, snippet: String, url: String): String {
        val atMatch = Regex("\\bat\\s+([A-Z][A-Za-z0-9&.'-]{1,30}(?:\\s+[A-Z][A-Za-z0-9&.'-]{1,20})?)").find("$title $snippet")
        if (atMatch != null) return atMatch.groupValues[1].trim()

        val atsCompany = Regex("(?:boards\\.greenhouse\\.io|jobs\\.lever\\.co|jobs\\.ashbyhq\\.com)/([a-zA-Z0-9_-]+)")
            .find(url)
        if (atsCompany != null) {
            return atsCompany.groupValues[1]
                .replace('-', ' ')
                .replace('_', ' ')
                .split(' ')
                .joinToString(" ") { part ->
                    part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                }
        }

        val liPostAuthor = Regex("^([^|–—\\-:]{2,40})\\s+on\\s+LinkedIn", RegexOption.IGNORE_CASE).find(title)
        if (liPostAuthor != null) return liPostAuthor.groupValues[1].trim()

        return ""
    }

    private fun inferLocation(text: String, isRemote: Boolean, isNcr: Boolean): String {
        val lower = text.lowercase(Locale.US)
        return when {
            isRemote && isNcr -> "Remote / Delhi NCR"
            isRemote -> "Remote"
            "bengaluru" in lower || "bangalore" in lower -> "Bangalore"
            "gurgaon" in lower || "gurugram" in lower -> "Gurugram, NCR"
            "noida" in lower -> "Noida, NCR"
            "delhi" in lower || "ncr" in lower -> "Delhi NCR"
            "hyderabad" in lower -> "Hyderabad"
            "pune" in lower -> "Pune"
            "mumbai" in lower -> "Mumbai"
            "chennai" in lower -> "Chennai"
            else -> ""
        }
    }

    private fun inferContactName(snippet: String): String {
        val match = Regex("(?:reach out to|contact|dm|email)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)", RegexOption.IGNORE_CASE)
            .find(snippet)
        val candidate = match?.groupValues?.get(1)?.trim().orEmpty()
        return if (candidate.lowercase(Locale.US) in setOf("me", "us", "here", "this", "the", "your")) "" else candidate
    }

    companion object {
        private const val SERPER_ENDPOINT = "https://google.serper.dev/search"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val REMOTE_REGEX = Regex("\\b(remote|work from home|wfh|anywhere|distributed)\\b", RegexOption.IGNORE_CASE)
        private val NCR_REGEX = Regex("\\b(delhi|new delhi|noida|greater noida|gurgaon|gurugram|faridabad|ghaziabad|ncr)\\b", RegexOption.IGNORE_CASE)
    }
}
