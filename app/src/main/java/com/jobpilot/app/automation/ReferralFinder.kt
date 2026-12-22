package com.jobpilot.app.automation

import com.jobpilot.app.data.model.ReferralCandidate
import com.jobpilot.app.data.network.SerperClient
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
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
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Aggregated result from [ReferralFinder.findContacts].
 */
data class ReferralSearchResult(
    val candidates: List<ReferralCandidate>,
    val linkedInSearchUrl: String,
    val sourcesUsed: List<String>,
    val errors: List<String>
)

/**
 * Discovers real referral contacts for a company/role using:
 * 1. Serper Google dorks (`site:linkedin.com/in`) when `serperApiKey` is configured.
 * 2. Apollo.io People Search API when `apolloApiKey` is configured.
 * 3. Always returns a direct `linkedInSearchUrl` fallback so it works even with zero API keys.
 */
class ReferralFinder(
    private val httpClient: OkHttpClient,
    private val serperClient: SerperClient,
    private val keyVault: SecureKeyVault,
    private val json: Json
) {
    suspend fun findContacts(
        company: String,
        roleHint: String
    ): ReferralSearchResult = withContext(Dispatchers.IO) {
        val cleanCompany = company.trim()
        val cleanRole = roleHint.trim()
        val linkedInSearchUrl = buildLinkedInSearchUrl(cleanCompany, cleanRole)

        if (cleanCompany.isBlank()) {
            return@withContext ReferralSearchResult(
                candidates = emptyList(),
                linkedInSearchUrl = linkedInSearchUrl,
                sourcesUsed = listOf("LinkedIn Search Link"),
                errors = listOf("Company name is missing for referral lookup.")
            )
        }

        val collected = mutableListOf<ReferralCandidate>()
        val sourcesUsed = mutableListOf<String>()
        val errors = mutableListOf<String>()

        // 1. Serper LinkedIn dorks (if BYO Serper key exists)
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

        if (sourcesUsed.isEmpty()) {
            sourcesUsed.add("LinkedIn Search Link")
        }

        val deduped = collected.distinctBy { candidate ->
            when {
                candidate.linkedInUrl.isNotBlank() -> candidate.linkedInUrl.lowercase().trimEnd('/')
                candidate.email.isNotBlank() -> candidate.email.lowercase()
                else -> "${candidate.name.lowercase()}|${candidate.company.lowercase()}"
            }
        }

        ReferralSearchResult(
            candidates = deduped,
            linkedInSearchUrl = linkedInSearchUrl,
            sourcesUsed = sourcesUsed,
            errors = errors
        )
    }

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
                add(kotlinx.serialization.json.JsonPrimitive("recruiter"))
                add(kotlinx.serialization.json.JsonPrimitive("talent acquisition"))
                add(kotlinx.serialization.json.JsonPrimitive("hiring manager"))
                add(kotlinx.serialization.json.JsonPrimitive("software engineer"))
                if (roleHint.isNotBlank()) {
                    add(kotlinx.serialization.json.JsonPrimitive(roleHint))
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
    }
}
