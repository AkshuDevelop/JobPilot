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
import org.jsoup.Jsoup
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
    val suggestedDmMessage: String = "",
    val companyCareersFallbackEmail: String? = null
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
        candidateName: String = "",
        jobUrl: String = ""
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
            // Never seed a referral with a job-board / generic role mailbox; leave blank instead.
            val safeKnownEmail = if (EmailRecipientValidator.isBlocked(knownEmail)) "" else knownEmail
            if (safeKnownEmail.isNotBlank() || knownName.isNotBlank()) {
                collected.add(
                    ReferralCandidate(
                        name = knownName.ifBlank { safeKnownEmail.substringBefore('@').replace('.', ' ') },
                        title = "Job Posting Contact",
                        company = cleanCompany,
                        linkedInUrl = "",
                        email = safeKnownEmail,
                        source = "Job Post",
                        snippet = "Listed directly on this job posting."
                    )
                )
                sourcesUsed.add("Job Post Contact")
            }
        }

        if (jobDescription.isNotBlank()) {
            EmailRecipientValidator.filterClearEmails(extractEmailsFromJd(jobDescription))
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

        // Stage 1: Resolve real company domain (never a job-board domain)
        val resolvedDomain = resolveCompanyDomain(cleanCompany, jobUrl, jobDescription)

        // 3. Hunter.io Domain Search (if BYO Hunter key exists)
        val hunterKey = keyVault.hunterApiKey.trim()
        if (hunterKey.isNotBlank() && resolvedDomain.isNotBlank()) {
            runCatching {
                searchHunterDomain(hunterKey, resolvedDomain, cleanCompany)
            }.onSuccess { results ->
                collected.addAll(results)
                if (results.isNotEmpty()) sourcesUsed.add("Hunter.io")
            }.onFailure { err ->
                errors.add("Hunter.io: ${err.message ?: "search failed"}")
            }
        }

        // 4. Serper LinkedIn dorks (if BYO Serper key exists)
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

        // Stage 2: Zero-key direct company site crawl (/, /careers, /jobs, /contact, /about, /team)
        // Parses both a[href^="mailto:"] and visible text emails; keeps hr@/careers@/jobs@/talent@.
        if (collected.none { it.email.isNotBlank() } && resolvedDomain.isNotBlank()) {
            runCatching {
                scrapeCompanyTeamEmails(resolvedDomain, cleanCompany)
            }.onSuccess { results ->
                if (results.isNotEmpty()) {
                    collected.addAll(results)
                    sourcesUsed.add("Company Site Emails")
                }
            }
        }

        // Stage 3a: Zero-key GitHub org public email enrichment for tech startups
        if (collected.none { it.email.isNotBlank() }) {
            runCatching {
                searchGitHubOrgEmail(cleanCompany)
            }.onSuccess { results ->
                if (results.isNotEmpty()) {
                    collected.addAll(results)
                    sourcesUsed.add("GitHub Org")
                }
            }
        }

        // Stage 3b: Zero-key public web discovery for referring/hiring posts & LinkedIn profiles
        val namedHumanCount = collected.count { c ->
            c.name.contains(" ") && !EmailRecipientValidator.isRoleOrCareersMailbox(c.email)
        }
        if (namedHumanCount < 3) {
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

        // Stage 4: Separate generic careers fallback (NEVER placed inside human referral candidates!)
        var careersFallbackEmail: String? = null
        val verbatimCareers = collected
            .map { it.email.trim() }
            .firstOrNull { it.isNotBlank() && EmailRecipientValidator.isRoleOrCareersMailbox(it) && !EmailRecipientValidator.isBlocked(it) }
        if (verbatimCareers != null) {
            careersFallbackEmail = verbatimCareers
        }

        if (collected.none { it.email.isNotBlank() && !EmailRecipientValidator.isBlockedForReferral(it.email) } && resolvedDomain.isNotBlank()) {
            val hasMx = hasMxRecordViaDoH(resolvedDomain)
            val topNamed = collected.firstOrNull {
                it.name.contains(" ") && !it.name.contains("Team", ignoreCase = true)
            }
            if (topNamed != null) {
                val parts = topNamed.name.trim().split(Regex("\\s+"))
                val patternEmail = patternFallbackEmail(parts.first(), parts.last(), resolvedDomain)
                if (patternEmail != null && !EmailRecipientValidator.isBlockedForReferral(patternEmail)) {
                    val label = if (hasMx) "MX Verified · Pattern Guess" else "Pattern Guess (MX Unverified)"
                    collected.add(
                        ReferralCandidate(
                            name = topNamed.name,
                            title = topNamed.title.ifBlank { "Recruiter / Team" },
                            company = cleanCompany,
                            linkedInUrl = topNamed.linkedInUrl,
                            email = patternEmail,
                            source = "Pattern Guess",
                            snippet = label
                        )
                    )
                    sourcesUsed.add(label)
                }
            }
            if (careersFallbackEmail == null && hasMx) {
                careersFallbackEmail = "careers@$resolvedDomain"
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

        val ranked = deduped
            .filter { candidate ->
                val email = candidate.email
                if (email.isBlank()) true
                // Always drop job-board / generic role mailboxes, even when listed on a job post.
                else if (EmailRecipientValidator.isBlocked(email)) false
                else {
                    !isGenericNonHumanEmail(email) ||
                        isAllowedHiringMailbox(email) ||
                        candidate.source == "Job Post" ||
                        candidate.source == "Company Site" ||
                        candidate.source == "MX Suggested"
                }
            }
            .sortedBy { rankCandidate(it, cleanRole) }

        ReferralSearchResult(
            candidates = ranked.filterNot {
                it.email.isNotBlank() && EmailRecipientValidator.isBlockedForReferral(it.email)
            },
            linkedInSearchUrl = linkedInSearchUrl,
            sourcesUsed = sourcesUsed,
            errors = errors,
            suggestedDmMessage = suggestedDm,
            companyCareersFallbackEmail = careersFallbackEmail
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
     * Ranks referral candidates by likelihood of referring/hiring for [roleHint]. Lower = better.
     *
     * HR-first prioritisation:
     *   0: Talent Acquisition / Campus / University Recruiter / HR / People Ops / Hiring Manager
     *   1: Peer SWE / Android / developer (most likely to refer a peer)
     *   2: VIPS / GGSIPU alumni signal (when visible in title/snippet)
     *  25: Demoted executives (CEO / Founder / CTO / VP / Director) unless headcount &lt; 25
     *  10: Other
     */
    private fun rankCandidate(candidate: ReferralCandidate, roleHint: String): Int {
        val hasPersonalEmail = candidate.email.isNotBlank() && !isGenericNonHumanEmail(candidate.email)
        val sourceRank = when {
            candidate.source == "Job Post" && candidate.email.isNotBlank() -> 0
            candidate.source == "Apollo.io" && hasPersonalEmail -> 10
            candidate.source == "Hunter.io" && hasPersonalEmail -> 15
            hasPersonalEmail -> 20
            else -> 40
        }
        val title = "${candidate.title} ${candidate.snippet}".lowercase(Locale.US)
        val roleBonus = roleBonusFor(candidate.title, candidate.snippet)
        return sourceRank + roleBonus
    }

    private fun searchHunterDomain(apiKey: String, domain: String, company: String): List<ReferralCandidate> {
        val url = "https://api.hunter.io/v2/domain-search?domain=$domain&api_key=$apiKey&limit=10"
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException("Hunter HTTP ${resp.code}")
            }
            return parseHunterDomainResponse(body, company)
        }
    }

    private fun resolveCompanyDomain(company: String, jobUrl: String, jobDescription: String): String {
        extractCompanyDomainFromUrl(jobUrl)?.takeIf { it.isNotBlank() }?.let { return it }

        // Look for non-board website links inside the fetched JD text.
        if (jobDescription.isNotBlank()) {
            val urls = Regex("https?://[A-Za-z0-9.-]+\\.[A-Za-z]{2,}(?:/[^\\s]*)?")
                .findAll(jobDescription)
                .map { it.value }
                .take(8)
            for (u in urls) {
                val d = extractCompanyDomainFromUrl(u)
                if (!d.isNullOrBlank() && !isIgnoredDomainForCompany(d)) {
                    return d
                }
            }
        }

        // Free web search fallback for "<Company>" official website (works without paid keys).
        runCatching {
            val q = URLEncoder.encode("\"$company\" official website", StandardCharsets.UTF_8.name())
            val req = Request.Builder()
                .url("https://html.duckduckgo.com/html/?q=$q")
                .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/126.0 Mobile Safari/537.36")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val html = resp.body?.string().orEmpty()
                DDG_RESULT_REGEX.findAll(html).take(5).forEach { m ->
                    val actual = extractActualUrl(m.groupValues[1])
                    val d = extractCompanyDomainFromUrl(actual)
                    if (!d.isNullOrBlank() && !isIgnoredDomainForCompany(d)) {
                        return d
                    }
                }
            }
        }

        return inferCompanyDomain(company)
    }

    private fun isIgnoredDomainForCompany(domain: String): Boolean {
        val lower = domain.lowercase(Locale.US)
        return lower in setOf(
            "linkedin.com", "naukri.com", "indeed.com", "internshala.com", "wellfound.com",
            "unstop.com", "instahyre.com", "glassdoor.com", "google.com", "github.com",
            "twitter.com", "x.com", "facebook.com", "instagram.com", "youtube.com",
            "wikipedia.org", "crunchbase.com", "ambitionbox.com", "reddit.com", "medium.com"
        )
    }

    private fun searchGitHubOrgEmail(company: String): List<ReferralCandidate> {
        val q = URLEncoder.encode("$company type:org", StandardCharsets.UTF_8.name())
        val req = Request.Builder()
            .url("https://api.github.com/search/users?q=$q&per_page=1")
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("User-Agent", "JobPilot-Android")
            .get()
            .build()
        val login = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val raw = resp.body?.string().orEmpty()
            val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyList()
            root["items"]?.jsonArray?.firstOrNull()?.jsonObject?.get("login")?.jsonPrimitive?.contentOrNull
        } ?: return emptyList()

        val orgReq = Request.Builder()
            .url("https://api.github.com/users/$login")
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("User-Agent", "JobPilot-Android")
            .get()
            .build()
        httpClient.newCall(orgReq).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val raw = resp.body?.string().orEmpty()
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyList()
            val email = obj["email"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (email.isBlank() || EmailRecipientValidator.isBlocked(email)) return emptyList()
            return listOf(
                ReferralCandidate(
                    name = "$company Team",
                    title = "Public GitHub Org Contact",
                    company = company,
                    linkedInUrl = "",
                    email = email,
                    source = "GitHub Org",
                    snippet = "Public email on github.com/$login"
                )
            )
        }
    }

    private fun scrapeCompanyTeamEmails(domain: String, company: String): List<ReferralCandidate> {
        val paths = listOf("", "/careers", "/jobs", "/contact", "/about", "/team")
        val emails = linkedSetOf<String>()
        for (path in paths) {
            runCatching {
                val req = Request.Builder()
                    .url("https://$domain$path")
                    .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/126.0")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val html = resp.body?.string().orEmpty()
                    if (html.isBlank()) return@use
                    extractEmailsFromHtml(html, domain).forEach { emails.add(it) }
                }
            }
            if (emails.size >= 4) break
        }
        return emails.map { email ->
            ReferralCandidate(
                name = email.substringBefore('@').replace('.', ' ').replace('_', ' ')
                    .split(' ')
                    .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase(Locale.US) } },
                title = if (isAllowedHiringMailbox(email)) "Hiring / Careers Mailbox" else "Company Contact",
                company = company,
                linkedInUrl = "",
                email = email,
                source = "Company Site",
                snippet = "Found on https://$domain"
            )
        }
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

        private val GENERIC_EMAIL_PREFIXES = setOf(
            "info", "support", "noreply", "no-reply", "privacy", "legal", "admin", "help",
            "sales", "billing", "press", "security", "notifications", "mailer-daemon",
            "contact", "hello", "team"
        )

        private val HIRING_MAILBOX_PREFIXES = setOf(
            "hr", "careers", "career", "jobs", "talent", "recruiting", "recruitment", "people", "hiring"
        )

        /**
         * Pure JVM-testable helper allowing direct company hiring mailboxes (`hr@`, `careers@`,
         * `jobs@`, `talent@`, `recruiting@`) while never allowing portal/support mailboxes.
         */
        fun isAllowedHiringMailbox(email: String): Boolean {
            val clean = email.trim().lowercase(Locale.US)
            if (!clean.contains('@')) return false
            if (EmailRecipientValidator.isBlocked(clean)) return false
            val prefix = clean.substringBefore('@')
            return prefix in HIRING_MAILBOX_PREFIXES
        }

        /**
         * Pure JVM-testable HTML extractor parsing both `a[href^="mailto:"]` links AND visible text
         * emails on a company domain, keeping hiring mailboxes and named employees while dropping
         * blocked portal/support addresses.
         */
        fun extractEmailsFromHtml(html: String, domain: String): List<String> {
            if (html.isBlank()) return emptyList()
            val doc = Jsoup.parse(html)
            val found = linkedSetOf<String>()
            val emailRegex = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")

            doc.select("a[href^=mailto:]").forEach { el ->
                val raw = el.attr("href")
                    .removePrefix("mailto:")
                    .substringBefore('?')
                    .trim()
                    .lowercase(Locale.US)
                if (raw.contains('@')) found.add(raw)
            }
            emailRegex.findAll(doc.text()).forEach { m ->
                found.add(m.value.trim().trimEnd('.', ',', ';').lowercase(Locale.US))
            }

            val cleanDomain = domain.trim().lowercase(Locale.US)
            return found.filter { email ->
                !email.endsWith(".png") && !email.endsWith(".jpg") &&
                    !email.contains("example.com") && !email.contains("sentry.io") &&
                    !EmailRecipientValidator.isBlocked(email) &&
                    (cleanDomain.isBlank() || email.endsWith("@$cleanDomain", ignoreCase = true)) &&
                    (!isGenericNonHumanEmail(email) || isAllowedHiringMailbox(email))
            }
        }

        /**
         * Pure JVM-testable check rejecting non-human/generic role mailboxes.
         */
        fun isGenericNonHumanEmail(email: String): Boolean {
            val clean = email.trim().lowercase(Locale.US)
            if (!clean.contains('@')) return true
            val prefix = clean.substringBefore('@')
            return prefix in GENERIC_EMAIL_PREFIXES
        }

        /**
         * HR-first role bonus (lower = better). Public & pure so it can be unit-tested directly.
         */
        fun roleBonusFor(title: String, snippet: String): Int {
            val t = "${title} ${snippet}".lowercase(Locale.US)
            return when {
                // Executives are demoted unless headcount < 25 (headcount unknown here, so demote).
                t.contains("chief executive") ||
                    t.startsWith("ceo ") || t.equals("ceo") || t.contains(" ceo ") ||
                    t.startsWith("founder ") || t.equals("founder") || t.contains(" founder ") ||
                    t.startsWith("co-founder ") || t.equals("co-founder") || t.contains(" co-founder ") ||
                    t.startsWith("cto ") || t.equals("cto") || t.contains(" cto ") ||
                    t.contains("chief technology") ||
                    t.startsWith("vp ") || t.contains(" vp ") ||
                    t.contains("vice president") ||
                    t.startsWith("director ") || t.contains(" director ") -> 25
                t.contains("talent acquisition") ||
                    t.contains("campus recruiter") ||
                    t.contains("university recruiter") ||
                    t.contains("people ops") ||
                    t.contains("people operations") ||
                    t.contains("hr manager") ||
                    t.contains("human resources") ||
                    t.contains("hiring manager") ||
                    t.contains("technical recruiter") ||
                    t.contains("tech recruiter") ||
                    t.contains("recruiter") -> 0
                t.contains("software engineer") ||
                    t.contains("android developer") ||
                    t.contains("swe") ||
                    t.contains("developer") ||
                    t.contains("engineer") -> 1
                t.contains("vips") || t.contains("ggsipu") -> 2
                else -> 10
            }
        }

        /**
         * Source rank component (lower = better). Named verified humans ALWAYS outrank
         * pattern guesses and generic mailboxes.
         */
        fun sourceRankFor(source: String, email: String): Int {
            val isHumanEmail = email.isNotBlank() && !EmailRecipientValidator.isBlockedForReferral(email)
            return when {
                source == "Job Post" && isHumanEmail -> 0
                source == "Apollo.io" && isHumanEmail -> 10
                source == "Hunter.io" && isHumanEmail -> 12
                source == "Pattern Guess" -> 60
                source == "MX Suggested" -> 80
                isHumanEmail -> 15
                else -> 20 // Verified named LinkedIn human without email yet
            }
        }

        /**
         * Builds a `first.last@domain` pattern-guess email, explicitly labelled "Pattern (unverified)".
         * Used only as a last-resort fallback when no verified address exists; never presented as verified.
         */
        fun patternFallbackEmail(firstName: String, lastName: String, domain: String): String? {
            val first = firstName.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
            val last = lastName.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
            val cleanDomain = domain.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9.-]"), "")
            return if (first.isNotBlank() && last.isNotBlank() && cleanDomain.isNotBlank()) {
                "$first.$last@$cleanDomain"
            } else null
        }

        /**
         * Best-effort domain resolution proxy for MX-availability. Returns true when the domain
         * resolves to at least one address (a weak signal that the domain can receive mail).
         * True MX lookup requires a DNS library; this keeps the dependency footprint zero.
         */
        fun domainResolves(domain: String): Boolean {
            val clean = domain.trim().lowercase(Locale.US)
            return if (clean.isNotBlank() && clean.contains('.')) {
                runCatching {
                    java.net.InetAddress.getAllByName(clean).isNotEmpty()
                }.getOrDefault(false)
            } else false
        }

        /**
         * Derives a candidate company domain (slug.com) from a company name.
         */
        fun inferCompanyDomain(company: String): String {
            val slug = company.lowercase(Locale.US)
                .replace(Regex("\\b(inc|ltd|llc|pvt|private|limited|technologies|technology|corp|labs)\\b"), "")
                .replace(Regex("[^a-z0-9]"), "")
                .trim()
            return if (slug.length >= 2) "$slug.com" else ""
        }

        /**
         * Real DNS MX check using Google DNS-over-HTTPS (`type == 15`).
         * Returns false on failure/timeout — never falsely claims MX verification!
         */
        fun hasMxRecordViaDoH(domain: String): Boolean {
            val clean = domain.trim().lowercase(Locale.US)
            if (clean.isBlank() || !clean.contains('.')) return false
            return runCatching {
                val url = java.net.URL("https://dns.google/resolve?name=${URLEncoder.encode(clean, "UTF-8")}&type=MX")
                val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    requestMethod = "GET"
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                body.contains("\"type\":15") || body.contains("\"type\": 15")
            }.getOrDefault(false)
        }

        private val MULTI_PART_SUFFIXES = setOf(
            "co.in", "co.uk", "com.au", "org.in", "ac.in", "net.in", "gov.in", "co.jp", "com.sg"
        )

        /**
         * Extracts a candidate company domain from a job posting URL, properly preserving
         * multi-part public suffixes (`careers.razorpay.co.in` -> `razorpay.co.in`).
         * Never returns a job-board or ATS host.
         */
        fun extractCompanyDomainFromUrl(jobUrl: String): String? {
            if (jobUrl.isBlank()) return null
            val host = runCatching { java.net.URL(jobUrl).host.removePrefix("www.") }.getOrNull() ?: return null
            val lower = host.lowercase(Locale.US)
            if (EmailRecipientValidator.isJobBoardDomain(lower)) return null
            val atsHosts = listOf("greenhouse.io", "lever.co", "ashbyhq.com", "workday.com", "myworkdayjobs.com", "workable.com")
            val isAts = atsHosts.any { lower == it || lower.endsWith(".$it") }
            if (lower.contains(".") && !isAts) {
                val parts = lower.split(".")
                if (parts.size >= 3) {
                    val lastTwo = "${parts[parts.size - 2]}.${parts.last()}"
                    if (lastTwo in MULTI_PART_SUFFIXES) {
                        return parts.takeLast(3).joinToString(".")
                    }
                }
                if (parts.size >= 2) {
                    return parts.takeLast(2).joinToString(".")
                }
            }
            // ATS board URL: extract company slug from path
            val path = runCatching { java.net.URL(jobUrl).path }.getOrNull().orEmpty()
            val segments = path.split("/").filter { it.isNotBlank() }
            val companySlug = segments.firstOrNull { seg ->
                seg.lowercase(Locale.US) !in setOf("jobs", "job", "careers", "apply", "postings", "boards")
            }
            if (companySlug != null) {
                return inferCompanyDomain(companySlug)
            }
            return null
        }

        /**
         * Suggests company-domain email addresses (careers@, hr@, jobs@, talent@)
         * verified via best-effort domain resolution. Results are explicitly unverified.
         * Never suggests job-board domains.
         */
        fun suggestCompanyEmails(company: String, jobUrl: String): List<String> {
            val suggested = mutableListOf<String>()
            val domain = extractCompanyDomainFromUrl(jobUrl) ?: inferCompanyDomain(company)
            if (domain.isBlank()) return suggested
            listOf("careers", "hr", "jobs", "talent").forEach { prefix ->
                val email = "$prefix@$domain"
                if (domainResolves(domain)) {
                    suggested.add(email)
                }
            }
            return suggested
        }

        /**
         * Pure JVM-testable parser for Hunter.io `GET /v2/domain-search` JSON responses.
         */
        fun parseHunterDomainResponse(rawJson: String, company: String): List<ReferralCandidate> {
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            val root = runCatching { parser.parseToJsonElement(rawJson).jsonObject }.getOrNull()
                ?: return emptyList()
            val emails = root["data"]?.jsonObject?.get("emails")?.jsonArray ?: return emptyList()

            return emails.mapNotNull { el ->
                val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val email = obj["value"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (email.isBlank() || isGenericNonHumanEmail(email)) return@mapNotNull null

                val firstName = obj["first_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val lastName = obj["last_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val fullName = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
                    .ifBlank { email.substringBefore('@').replace('.', ' ') }
                val position = obj["position"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val linkedIn = obj["linkedin"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()

                ReferralCandidate(
                    name = fullName,
                    title = position.ifBlank { "Team Member" },
                    company = company,
                    linkedInUrl = linkedIn,
                    email = email,
                    source = "Hunter.io",
                    snippet = listOf(position, company).filter { it.isNotBlank() }.joinToString(" at ")
                )
            }
        }
    }
}
