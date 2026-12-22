package com.jobpilot.app.automation

import com.jobpilot.app.data.model.ReferralCandidate
import com.jobpilot.app.data.network.SerperClient
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Aggregated result from [ReferralFinder.findContacts].
 */
data class ReferralSearchResult(
    val candidates: List<ReferralCandidate>,
    val linkedInSearchUrl: String,
    val sourcesUsed: List<String>,
    val errors: List<String>,
    val suggestedDmMessage: String = ""
)

/**
 * Automated Referral Finder that discovers and auto-ranks real contacts for a company/role:
 * 1. Includes known `jobContactEmail`/`jobContactName` at #1 if present.
 * 2. Apollo.io People Search API (if `apolloApiKey` is configured).
 * 3. Serper Google dorks on `site:linkedin.com/in` (if `serperApiKey` is configured).
 * 4. Automatic zero-API-key DuckDuckGo HTML LinkedIn people discovery whenever fewer than 3
 *    contacts were returned above — works out of the box with zero keys!
 * 5. Always includes a direct `linkedInSearchUrl` fallback.
 */
class ReferralFinder(
    private val httpClient: OkHttpClient,
    private val serperClient: SerperClient,
    private val keyVault: SecureKeyVault,
    private val json: Json
) {
    suspend fun findContacts(
        company: String,
        roleHint: String,
        jobContactEmail: String = "",
        jobContactName: String = "",
        jobDescription: String = "",
        cookieHeader: String = "",
        candidateName: String = ""
    ): ReferralSearchResult = withContext(Dispatchers.IO) {
        val cleanCompany = company.trim()
        val cleanRole = roleHint.trim()
        val linkedInSearchUrl = buildLinkedInSearchUrl(cleanCompany, cleanRole)
        val suggestedDm = EmailDraftBuilder.buildReferralEmail(
            company = cleanCompany,
            role = cleanRole,
            personName = jobContactName,
            resume = null,
            fallbackName = candidateName
        ).second

        val collected = mutableListOf<ReferralCandidate>()
        val sourcesUsed = mutableListOf<String>()
        val errors = mutableListOf<String>()

        // Tier 2 (Immediate): Known posting email + any real verbatim email inside the fetched JD
        val knownEmail = jobContactEmail.trim()
        val knownName = jobContactName.trim()
        if (knownEmail.isNotBlank() || knownName.isNotBlank()) {
            collected.add(
                ReferralCandidate(
                    name = knownName.ifBlank { knownEmail.substringBefore('@').replace('.', ' ') },
                    title = "Job Posting Contact",
                    company = cleanCompany,
                    linkedInUrl = "",
                    email = knownEmail,
                    source = "Job Post",
                    snippet = "Listed directly on this job posting."
                )
            )
            sourcesUsed.add("Job Post Contact")
        }

        if (jobDescription.isNotBlank()) {
            extractEmailsFromJd(jobDescription)
                .filterNot { it.equals(knownEmail, ignoreCase = true) }
                .take(3)
                .forEach { jdEmail ->
                    collected.add(
                        ReferralCandidate(
                            name = jdEmail.substringBefore('@').replace('.', ' ').replace('_', ' '),
                            title = "Recruiter / Contact (from JD)",
                            company = cleanCompany,
                            linkedInUrl = "",
                            email = jdEmail,
                            source = "JD Email",
                            snippet = "Extracted verbatim from job description."
                        )
                    )
                }
        }

        if (cleanCompany.isBlank()) {
            return@withContext ReferralSearchResult(
                candidates = collected,
                linkedInSearchUrl = linkedInSearchUrl,
                sourcesUsed = sourcesUsed.ifEmpty { listOf("LinkedIn Search Link") },
                errors = listOf("Company name is missing for referral lookup."),
                suggestedDmMessage = suggestedDm
            )
        }

        // 2. Apollo.io People Search (if BYO Apollo key exists)
        val apolloKey = keyVault.apolloApiKey.trim()
        if (apolloKey.isNotBlank()) {
            runCatching {
                searchApolloPeople(apolloKey, cleanCompany, cleanRole, perPage = 8)
            }.onSuccess { results ->
                collected.addAll(results)
                sourcesUsed.add("Apollo.io")
            }.onFailure { err ->
                errors.add("Apollo.io: ${err.message ?: "search failed"}")
            }
        }

        // 3. Serper LinkedIn dorks (if BYO Serper key exists)
        val serperKey = keyVault.serperApiKey.trim()
        if (serperKey.isNotBlank()) {
            runCatching {
                serperClient.searchReferralPeople(
                    apiKey = serperKey,
                    company = cleanCompany,
                    roleHint = cleanRole,
                    num = 8
                )
            }.onSuccess { results ->
                collected.addAll(results)
                sourcesUsed.add("Serper LinkedIn Dorks")
            }.onFailure { err ->
                errors.add("Serper: ${err.message ?: "search failed"}")
            }
        }

        // 4. Tier 1: Zero-key automatic public web discovery for referring/hiring posts & LinkedIn profiles
        if (collected.size < 3) {
            runCatching {
                searchPublicWebPeople(cleanCompany, cleanRole, cookieHeader)
            }.onSuccess { results ->
                if (results.isNotEmpty()) {
                    collected.addAll(results)
                    sourcesUsed.add("Web People Discovery")
                }
            }.onFailure { err ->
                errors.add("Web Discovery: ${err.message ?: "unavailable"}")
            }
        }

        if (sourcesUsed.isEmpty()) {
            sourcesUsed.add("LinkedIn Search Link")
        }

        val deduped = collected.distinctBy { candidate ->
            when {
                candidate.linkedInUrl.isNotBlank() -> candidate.linkedInUrl.lowercase(Locale.US).trimEnd('/')
                candidate.email.isNotBlank() -> candidate.email.lowercase(Locale.US)
                else -> "${candidate.name.lowercase(Locale.US)}|${candidate.company.lowercase(Locale.US)}"
            }
        }

        val ranked = deduped.sortedBy { rankCandidate(it, cleanRole) }

        ReferralSearchResult(
            candidates = ranked,
            linkedInSearchUrl = linkedInSearchUrl,
            sourcesUsed = sourcesUsed,
            errors = errors,
            suggestedDmMessage = suggestedDm
        )
    }

    private fun extractEmailsFromJd(text: String): List<String> {
        return Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
            .findAll(text)
            .map { it.value.trim().trimEnd('.', ',', ';') }
            .filter { email ->
                val lower = email.lowercase(Locale.US)
                !lower.endsWith(".png") && !lower.endsWith(".jpg") &&
                    !lower.contains("example.com") && !lower.contains("sentry.io") &&
                    !lower.contains("noreply") && !lower.contains("no-reply")
            }
            .distinct()
            .toList()
    }

    /**
     * Ranks referral candidates by likelihood of referring/hiring for [roleHint]:
     * 0: Job post contact with direct email
     * 1: Hiring Manager / Tech Recruiter / Talent Acquisition
     * 2: Engineering Manager / Tech Lead
     * 3: Senior Engineer / matching stack engineer
     * 4: Founder / Co-founder / CTO
     * 5: Other
     */
    private fun rankCandidate(candidate: ReferralCandidate, roleHint: String): Int {
        if (candidate.source == "Job Post" && candidate.email.isNotBlank()) return 0
        val title = "${candidate.title} ${candidate.snippet}".lowercase(Locale.US)
        val hasEmailBoost = if (candidate.email.isNotBlank()) 0 else 1
        val base = when {
            title.contains("hiring manager") ||
                title.contains("tech recruiter") ||
                title.contains("technical recruiter") ||
                title.contains("talent acquisition") ||
                title.contains("recruiter") -> 10
            title.contains("engineering manager") ||
                title.contains("tech lead") ||
                title.contains("staff engineer") ||
                title.contains("principal") -> 20
            title.contains("senior") && (title.contains("engineer") || title.contains("developer")) -> 30
            roleHint.isNotBlank() && roleHint.lowercase(Locale.US).split(" ").any { w -> w.length >= 3 && title.contains(w) } -> 32
            title.contains("founder") || title.contains("cto") || title.contains("vp engineering") -> 40
            else -> 50
        }
        return base + hasEmailBoost
    }

    private fun searchPublicWebPeople(
        company: String,
        roleHint: String,
        cookieHeader: String = ""
    ): List<ReferralCandidate> {
        val rolePart = roleHint.split(" ").take(2).joinToString(" ").trim()
        val query = buildString {
            append("(site:linkedin.com/in OR site:linkedin.com/posts) \"").append(company).append("\" ")
            append("(\"referring\" OR \"happy to refer\" OR recruiter OR \"talent acquisition\" OR \"hiring manager\" OR \"engineering manager\"")
            if (rolePart.isNotBlank()) append(" OR \"$rolePart\"")
            append(")")
        }
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val reqBuilder = Request.Builder()
            .url("https://html.duckduckgo.com/html/?q=$encoded")
            .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
            .get()
        if (cookieHeader.isNotBlank()) {
            reqBuilder.addHeader("Cookie", cookieHeader)
        }
        val request = reqBuilder.build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val html = response.body?.string().orEmpty()
            if (html.isBlank()) return emptyList()

            val results = mutableListOf<ReferralCandidate>()
            DDG_RESULT_REGEX.findAll(html).forEach { match ->
                val rawHref = match.groupValues[1]
                val rawTitle = match.groupValues[2].stripHtml()
                val actualUrl = extractActualUrl(rawHref)
                if (!actualUrl.contains("linkedin.com/in/", ignoreCase = true)) return@forEach

                val titleParts = rawTitle
                    .replace(Regex("\\s*[|\\-–—]\\s*LinkedIn.*$", RegexOption.IGNORE_CASE), "")
                    .split(Regex("\\s+[-–—|]\\s+"), limit = 2)
                val name = titleParts.getOrNull(0)?.trim().orEmpty()
                val headline = titleParts.getOrNull(1)?.trim().orEmpty()
                if (name.length !in 2..60 || name.contains("jobs", ignoreCase = true)) return@forEach

                results.add(
                    ReferralCandidate(
                        name = name,
                        title = headline.ifBlank { "Team Member" },
                        company = company,
                        linkedInUrl = actualUrl,
                        email = "",
                        source = "Web Discovery",
                        snippet = headline
                    )
                )
                if (results.size >= 8) return results
            }
            return results
        }
    }

    private fun extractActualUrl(href: String): String {
        val uddg = Regex("[?&]uddg=([^&]+)").find(href)?.groupValues?.get(1)
        if (!uddg.isNullOrBlank()) {
            return runCatching { URLDecoder.decode(uddg, StandardCharsets.UTF_8.name()) }.getOrDefault(href)
        }
        return if (href.startsWith("//")) "https:$href" else href
    }

    private fun String.stripHtml(): String =
        replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun buildLinkedInSearchUrl(company: String, roleHint: String): String {
        val keywords = buildString {
            if (company.isNotBlank()) append(company).append(' ')
            if (roleHint.isNotBlank()) {
                append(roleHint.split(" ").take(2).joinToString(" ")).append(' ')
            }
            append("recruiter OR engineer OR hiring manager")
        }.trim()
        val encoded = URLEncoder.encode(keywords, StandardCharsets.UTF_8.name())
        return "https://www.linkedin.com/search/results/people/?keywords=$encoded"
    }

    private fun searchApolloPeople(
        apiKey: String,
        company: String,
        roleHint: String,
        perPage: Int
    ): List<ReferralCandidate> {
        val bodyJson = buildJsonObject {
            put("q_organization_name", company)
            put("person_titles", buildJsonArray {
                add(JsonPrimitive("recruiter"))
                add(JsonPrimitive("talent acquisition"))
                add(JsonPrimitive("hiring manager"))
                add(JsonPrimitive("software engineer"))
                if (roleHint.isNotBlank()) {
                    add(JsonPrimitive(roleHint))
                }
            })
            put("per_page", perPage.coerceIn(1, 15))
            put("page", 1)
        }.toString()

        val request = Request.Builder()
            .url(APOLLO_SEARCH_ENDPOINT)
            .addHeader("Content-Type", "application/json")
            .addHeader("Cache-Control", "no-cache")
            .addHeader("X-Api-Key", apiKey)
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Apollo HTTP ${response.code}: ${raw.take(180)}")
            }
            if (raw.isBlank()) return emptyList()
            val root = json.parseToJsonElement(raw).jsonObject
            val people = root["people"]?.jsonArray ?: return emptyList()
            return people.mapNotNull { el ->
                val obj = el.jsonObject
                val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: listOfNotNull(
                        obj["first_name"]?.jsonPrimitive?.contentOrNull,
                        obj["last_name"]?.jsonPrimitive?.contentOrNull
                    ).joinToString(" ").trim()
                if (name.isBlank()) return@mapNotNull null

                val title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val orgName = obj["organization"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull
                    ?: obj["organization_name"]?.jsonPrimitive?.contentOrNull
                    ?: company
                val linkedInUrl = obj["linkedin_url"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val emailRaw = obj["email"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val email = if (emailRaw.contains("email_not_unlocked", ignoreCase = true)) "" else emailRaw

                ReferralCandidate(
                    name = name,
                    title = title,
                    company = orgName.trim(),
                    linkedInUrl = linkedInUrl,
                    email = email,
                    source = "Apollo.io",
                    snippet = listOf(title, orgName).filter { it.isNotBlank() }.joinToString(" at ")
                )
            }
        }
    }

    companion object {
        private const val APOLLO_SEARCH_ENDPOINT = "https://api.apollo.io/v1/mixed_people/search"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val DDG_RESULT_REGEX = Regex(
            "<a[^>]*class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
    }
}
