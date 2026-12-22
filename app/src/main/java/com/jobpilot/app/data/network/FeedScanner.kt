package com.jobpilot.app.data.network

import com.jobpilot.app.data.model.DiscoveredJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

class FeedScanner(
    private val httpClient: OkHttpClient
) {
    suspend fun scanFreeFeeds(
        targetRoles: List<String>,
        remoteOnly: Boolean = false,
        ncrOnly: Boolean = false,
        maxPerFeed: Int = 20
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        val keywords = targetRoles
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() }

        val remotiveJobs = runCatching {
            fetchRemotiveJobs(keywords.firstOrNull().orEmpty(), maxPerFeed)
        }.getOrDefault(emptyList())

        val arbeitnowJobs = runCatching {
            fetchArbeitnowJobs(keywords, maxPerFeed)
        }.getOrDefault(emptyList())

        (remotiveJobs + arbeitnowJobs).filter { job ->
            val remoteOk = !remoteOnly || job.isRemote
            val ncrOk = !ncrOnly || job.isNcr
            remoteOk && ncrOk
        }
    }

    suspend fun fetchRemotiveJobs(
        searchTerm: String = "",
        limit: Int = 20
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(searchTerm.trim(), StandardCharsets.UTF_8.name())
        val url = if (encoded.isNotBlank()) {
            "https://remotive.com/api/remote-jobs?search=$encoded"
        } else {
            "https://remotive.com/api/remote-jobs?category=software-dev"
        }

        val body = executeGet(url) ?: return@withContext emptyList()
        val root = JSONObject(body)
        val jobsArray = root.optJSONArray("jobs") ?: return@withContext emptyList()

        buildList {
            val count = minOf(jobsArray.length(), limit.coerceIn(1, 50))
            for (i in 0 until count) {
                val obj = jobsArray.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val company = obj.optString("company_name").trim()
                val jobUrl = obj.optString("url").trim()
                val location = obj.optString("candidate_required_location").trim().ifBlank { "Remote" }
                val description = stripHtml(obj.optString("description")).take(2500)
                if (title.isBlank() && jobUrl.isBlank()) continue

                val lowerText = "$title $location $description".lowercase(Locale.US)
                val email = EMAIL_REGEX.find(description)?.value.orEmpty()

                add(
                    DiscoveredJob(
                        title = title,
                        company = company,
                        location = location,
                        source = "Remotive",
                        url = jobUrl,
                        description = description,
                        isRemote = true,
                        isNcr = NCR_REGEX.containsMatchIn(lowerText),
                        contactEmail = email
                    )
                )
            }
        }
    }

    suspend fun fetchArbeitnowJobs(
        roleKeywords: List<String> = emptyList(),
        limit: Int = 20
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        val body = executeGet("https://www.arbeitnow.com/api/job-board-api") ?: return@withContext emptyList()
        val root = JSONObject(body)
        val dataArray = root.optJSONArray("data") ?: return@withContext emptyList()

        val matchTokens = roleKeywords
            .flatMap { it.split(' ', '/', ',', '-') }
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.length >= 2 }
            .toSet()

        buildList {
            for (i in 0 until dataArray.length()) {
                if (size >= limit.coerceIn(1, 50)) break
                val obj = dataArray.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val company = obj.optString("company_name").trim()
                val jobUrl = obj.optString("url").trim()
                val location = obj.optString("location").trim()
                val isRemote = obj.optBoolean("remote", false) ||
                    REMOTE_REGEX.containsMatchIn(location)
                val description = stripHtml(obj.optString("description")).take(2500)
                if (title.isBlank() && jobUrl.isBlank()) continue

                val titleLower = title.lowercase(Locale.US)
                if (matchTokens.isNotEmpty() && matchTokens.none { it in titleLower }) {
                    continue
                }

                val lowerText = "$title $location $description".lowercase(Locale.US)
                val email = EMAIL_REGEX.find(description)?.value.orEmpty()

                add(
                    DiscoveredJob(
                        title = title,
                        company = company,
                        location = location.ifBlank { if (isRemote) "Remote" else "" },
                        source = "Arbeitnow",
                        url = jobUrl,
                        description = description,
                        isRemote = isRemote,
                        isNcr = NCR_REGEX.containsMatchIn(lowerText),
                        contactEmail = email
                    )
                )
            }
        }
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .addHeader("User-Agent", "JobPilotAndroid/0.1")
            .get()
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        }.getOrNull()
    }

    private fun stripHtml(raw: String): String {
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    companion object {
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val REMOTE_REGEX = Regex("\\b(remote|work from home|wfh|anywhere)\\b", RegexOption.IGNORE_CASE)
        private val NCR_REGEX = Regex("\\b(delhi|new delhi|noida|gurgaon|gurugram|faridabad|ghaziabad|ncr)\\b", RegexOption.IGNORE_CASE)
    }
}
