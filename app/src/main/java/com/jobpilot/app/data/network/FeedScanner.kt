package com.jobpilot.app.data.network

import com.jobpilot.app.data.model.DiscoveredJob
import com.jobpilot.app.data.model.FilterCatalog
import com.jobpilot.app.data.model.JobValidityChecker
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.model.ReferralCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit

class FeedScanner(
    private val httpClient: OkHttpClient
) {
    private val shortClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .callTimeout(11, TimeUnit.SECONDS)
            .build()
    }

    suspend fun scanFreeFeeds(
        targetRoles: List<String>,
        preferredLocations: String = "",
        expandNearby: Boolean = true,
        includeRemote: Boolean = true,
        maxPerFeed: Int = 35,
        resumeKeywords: Set<String> = emptySet(),
        isEarlyCareer: Boolean = true,
        enabledSources: Set<String> = FilterCatalog.ALL_SOURCE_IDS,
        userCountry: String = "India",
        selectedSeniorities: Set<String> = emptySet(),
        selectedJobTypes: Set<String> = emptySet()
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        val keywords = targetRoles
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() }
        val matchTokens = buildRoleTokens(keywords) + resumeKeywords.map { it.lowercase(Locale.US) }
        val expandedPreferred = LocationClusterHelper.expandLocations(preferredLocations, expandNearby)
        val effectiveSources = enabledSources.ifEmpty { FilterCatalog.ALL_SOURCE_IDS }

        val allJobs = coroutineScope {
            val greenhouseJobs = if ("Greenhouse" in effectiveSources) {
                GREENHOUSE_SLUGS.map { slug ->
                    async { runCatching { fetchGreenhouseBoard(slug, matchTokens) }.getOrDefault(emptyList()) }
                }
            } else {
                emptyList()
            }
            val leverJobs = if ("Lever" in effectiveSources) {
                LEVER_SLUGS.map { slug ->
                    async { runCatching { fetchLeverBoard(slug, matchTokens) }.getOrDefault(emptyList()) }
                }
            } else {
                emptyList()
            }
            val ashbyJobs = if ("Ashby" in effectiveSources) {
                ASHBY_SLUGS.map { slug ->
                    async { runCatching { fetchAshbyBoard(slug, matchTokens) }.getOrDefault(emptyList()) }
                }
            } else {
                emptyList()
            }
            val bingJobs = async {
                runCatching {
                    fetchBingRssIndiaJobs(
                        targetRoles = keywords,
                        resumeKeywords = resumeKeywords,
                        expandedLocations = expandedPreferred,
                        includeRemote = includeRemote,
                        isEarlyCareer = isEarlyCareer
                    )
                }.getOrDefault(emptyList())
            }
            val ddgJobs = async {
                runCatching {
                    fetchDuckDuckGoIndiaJobs(keywords, expandedPreferred, includeRemote)
                }.getOrDefault(emptyList())
            }
            val remotiveJobs = if ("Remotive" in effectiveSources) {
                async {
                    runCatching { fetchRemotiveJobs(keywords.firstOrNull().orEmpty(), maxPerFeed) }
                        .getOrDefault(emptyList())
                }
            } else {
                async { emptyList() }
            }
            val arbeitnowJobs = if ("Arbeitnow" in effectiveSources) {
                async { runCatching { fetchArbeitnowJobs(keywords, maxPerFeed) }.getOrDefault(emptyList()) }
            } else {
                async { emptyList() }
            }
            val jobicyJobs = if ("Jobicy" in effectiveSources) {
                async { runCatching { fetchJobicyJobs(keywords, maxPerFeed) }.getOrDefault(emptyList()) }
            } else {
                async { emptyList() }
            }
            val remoteOkJobs = if ("RemoteOK" in effectiveSources) {
                async { runCatching { fetchRemoteOkJobs(keywords, maxPerFeed) }.getOrDefault(emptyList()) }
            } else {
                async { emptyList() }
            }

            val linkedInGuestJobs = if ("LinkedIn" in effectiveSources) {
                async {
                    runCatching {
                        fetchLinkedInGuestJobs(
                            targetRoles = keywords,
                            preferredLocations = expandedPreferred,
                            includeRemote = includeRemote,
                            isEarlyCareer = isEarlyCareer
                        )
                    }.getOrDefault(emptyList())
                }
            } else {
                async { emptyList() }
            }
            val unstopPublicJobs = if ("Unstop" in effectiveSources) {
                async {
                    runCatching {
                        fetchUnstopPublicJobs(
                            targetRoles = keywords,
                            isEarlyCareer = isEarlyCareer
                        )
                    }.getOrDefault(emptyList())
                }
            } else {
                async { emptyList() }
            }
            val internshalaPublicJobs = if ("Internshala" in effectiveSources) {
                async {
                    runCatching {
                        fetchInternshalaPublicJobs(
                            targetRoles = keywords,
                            preferredLocations = expandedPreferred
                        )
                    }.getOrDefault(emptyList())
                }
            } else {
                async { emptyList() }
            }

            buildList {
                addAll(greenhouseJobs.awaitAll().flatten())
                addAll(leverJobs.awaitAll().flatten())
                addAll(ashbyJobs.awaitAll().flatten())
                addAll(linkedInGuestJobs.await())
                addAll(unstopPublicJobs.await())
                addAll(internshalaPublicJobs.await())
                addAll(bingJobs.await())
                addAll(ddgJobs.await())
                addAll(remotiveJobs.await())
                addAll(arbeitnowJobs.await())
                addAll(jobicyJobs.await())
                addAll(remoteOkJobs.await())
            }
        }

        allJobs
            .filter { job ->
                JobUrlFilter.isIndividualJobListing(job.url, job.title)
            }
            .filter { job ->
                JobValidityChecker.passesDeterministicGate(
                    title = job.title,
                    location = job.location,
                    description = job.description,
                    userCountry = userCountry,
                    preferredLocations = expandedPreferred,
                    includeRemote = includeRemote,
                    selectedSeniorities = selectedSeniorities,
                    selectedJobTypes = selectedJobTypes
                ).passed
            }
            .filter { job ->
                JobValidityChecker.isRelevantToTargetRoles(job.title, job.description, targetRoles)
            }
            .filter { job ->
                !isForeignRestrictedJob(job.title, job.location, job.description, expandedPreferred)
            }
            .filter { job ->
                if (expandedPreferred.isEmpty() && includeRemote) {
                    true
                } else {
                    LocationClusterHelper.matchesUserLocations(
                        location = job.location,
                        isRemote = job.isRemote,
                        preferred = expandedPreferred,
                        includeRemote = includeRemote
                    )
                }
            }
            .distinctBy { it.url.ifBlank { "${it.company}|${it.title}".lowercase(Locale.US) } }
            .take(250)
    }

    /**
     * Zero-API-key public web search via DuckDuckGo HTML for real LinkedIn `/in/` profiles
     * at the target company.
     */
    suspend fun searchPublicWebPeople(
        company: String,
        roleHint: String = "",
        limit: Int = 8
    ): List<ReferralCandidate> = withContext(Dispatchers.IO) {
        val cleanCompany = company.trim()
        if (cleanCompany.isBlank()) return@withContext emptyList()

        val roleClause = if (roleHint.isNotBlank()) {
            """(recruiter OR "talent acquisition" OR "hiring manager" OR "engineering manager" OR engineer OR "${roleHint.trim()}")"""
        } else {
            """(recruiter OR "talent acquisition" OR "hiring manager" OR "engineering manager" OR engineer)"""
        }
        val query = """site:linkedin.com/in "$cleanCompany" $roleClause"""
        val html = fetchDuckDuckGoHtml(query) ?: return@withContext emptyList()
        val parsed = parseDuckDuckGoResults(html)

        parsed.mapNotNull { result ->
            if (!result.url.contains("linkedin.com/in", ignoreCase = true)) return@mapNotNull null

            val cleanTitle = result.title
                .replace(Regex("\\s*[|\\-–—]\\s*LinkedIn.*$", RegexOption.IGNORE_CASE), "")
                .trim()
            val parts = cleanTitle.split(Regex("\\s+[\\-–—|]\\s+"), limit = 2)
            val name = parts.getOrNull(0)?.trim().orEmpty()
            val headline = parts.getOrNull(1)?.trim().orEmpty()
            if (name.length < 2) return@mapNotNull null

            ReferralCandidate(
                name = name,
                title = headline,
                company = cleanCompany,
                linkedInUrl = result.url,
                email = EMAIL_REGEX.find(result.snippet)?.value.orEmpty(),
                source = "Web Search",
                snippet = result.snippet
            )
        }
            .distinctBy { it.linkedInUrl.lowercase(Locale.US) }
            .take(limit.coerceIn(1, 15))
    }

    // ---- Zero-Key Bing RSS Search for India Boards ----

    private fun fetchBingRssIndiaJobs(
        targetRoles: List<String>,
        resumeKeywords: Set<String>,
        expandedLocations: List<String>,
        includeRemote: Boolean,
        isEarlyCareer: Boolean
    ): List<DiscoveredJob> {
        val skillHint = resumeKeywords.take(3).joinToString(" OR ")
        val roleSeed = targetRoles.take(3).ifEmpty {
            listOf("Software Engineer Intern", "Android Developer", "AI ML Intern")
        }.joinToString(" OR ") { "\"$it\"" }
        val seniorityClause = if (isEarlyCareer) " (intern OR internship OR fresher OR \"entry level\")" else ""
        val roleClause = if (skillHint.isNotBlank()) "($roleSeed OR $skillHint)$seniorityClause" else "($roleSeed)$seniorityClause"

        val locTerms = buildList {
            add("India")
            addAll(expandedLocations.take(4))
            if (includeRemote) add("remote")
        }.distinct()
        val locClause = "(${locTerms.joinToString(" OR ")})"

        val queries = listOf(
            "site:internshala.com $roleClause $locClause",
            "site:unstop.com $roleClause $locClause",
            "site:wellfound.com $roleClause $locClause",
            "site:linkedin.com/jobs $roleClause $locClause",
            "site:naukri.com $roleClause $locClause",
            "site:instahyre.com $roleClause $locClause",
            "site:workatastartup.com $roleClause $locClause"
        )

        return buildList {
            for (query in queries) {
                val xml = fetchBingRssXml(query) ?: continue
                val items = parseBingRssItems(xml)
                for (item in items.take(15)) {
                    val combined = "${item.title}\n${item.snippet}"
                    val lower = combined.lowercase(Locale.US)
                    val isRemote = REMOTE_REGEX.containsMatchIn(lower)
                    val isNcr = NCR_REGEX.containsMatchIn(lower)
                    add(
                        DiscoveredJob(
                            title = cleanWebJobTitle(item.title),
                            company = inferCompanyFromWebResult(item.title, item.snippet),
                            location = inferIndiaLocation(combined, isRemote, isNcr),
                            source = inferSourceFromUrl(item.url),
                            url = item.url,
                            description = item.snippet,
                            isRemote = isRemote,
                            isNcr = isNcr,
                            contactEmail = EMAIL_REGEX.find(combined)?.value.orEmpty()
                        )
                    )
                }
            }
        }
    }

    private fun fetchBingRssXml(query: String): String? {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val request = Request.Builder()
            .url("https://www.bing.com/search?format=rss&q=$encoded")
            .addHeader("Accept", "application/rss+xml, application/xml, text/xml")
            .addHeader(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
            .get()
            .build()

        return runCatching {
            shortClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        }.getOrNull()
    }

    private fun parseBingRssItems(xml: String): List<DdgResult> {
        return RSS_ITEM_REGEX.findAll(xml).mapNotNull { match ->
            val block = match.groupValues[1]
            val title = extractXmlTag(block, "title")
            val link = extractXmlTag(block, "link")
            val desc = extractXmlTag(block, "description")
            if (title.isBlank() || link.isBlank()) return@mapNotNull null
            DdgResult(
                title = stripHtml(title),
                url = link.trim(),
                snippet = stripHtml(desc)
            )
        }.toList()
    }

    private fun extractXmlTag(block: String, tag: String): String {
        val match = Regex("<$tag[^>]*>(.*?)</$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(block) ?: return ""
        return match.groupValues[1]
            .replace("<![CDATA[", "")
            .replace("]]>", "")
            .trim()
    }

    // ---- Public ATS JSON Boards ----

    private fun fetchGreenhouseBoard(slug: String, matchTokens: Set<String>): List<DiscoveredJob> {
        val body = executeGet(
            url = "https://boards-api.greenhouse.io/v1/boards/$slug/jobs?content=true",
            client = shortClient
        ) ?: return emptyList()

        val root = JSONObject(body)
        val jobs = root.optJSONArray("jobs") ?: return emptyList()
        val companyName = formatCompanySlug(slug)

        return buildList {
            for (i in 0 until jobs.length()) {
                if (size >= 35) break
                val obj = jobs.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val jobUrl = obj.optString("absolute_url").trim()
                if (title.isBlank() || jobUrl.isBlank()) continue

                val location = obj.optJSONObject("location")?.optString("name")?.trim().orEmpty()
                if (matchTokens.isNotEmpty() && !matchesTechRole(title.lowercase(Locale.US), matchTokens)) {
                    continue
                }
                val description = stripHtml(obj.optString("content")).take(2200)
                val lowerText = "$title $location $description".lowercase(Locale.US)
                val isRemote = REMOTE_REGEX.containsMatchIn(location) ||
                    ("worldwide" in lowerText && "remote" in lowerText)

                add(
                    DiscoveredJob(
                        title = title,
                        company = companyName,
                        location = location.ifBlank { if (isRemote) "Remote" else "India" },
                        source = "Greenhouse",
                        url = jobUrl,
                        description = description,
                        isRemote = isRemote,
                        isNcr = NCR_REGEX.containsMatchIn(lowerText),
                        contactEmail = EMAIL_REGEX.find(description)?.value.orEmpty()
                    )
                )
            }
        }
    }

    private fun fetchLeverBoard(slug: String, matchTokens: Set<String>): List<DiscoveredJob> {
        val body = executeGet(
            url = "https://api.lever.co/v0/postings/$slug?mode=json",
            client = shortClient
        ) ?: return emptyList()

        val jobs = runCatching { JSONArray(body) }.getOrNull() ?: return emptyList()
        val companyName = formatCompanySlug(slug)

        return buildList {
            for (i in 0 until jobs.length()) {
                if (size >= 35) break
                val obj = jobs.optJSONObject(i) ?: continue
                val title = obj.optString("text").trim()
                val jobUrl = obj.optString("hostedUrl").trim()
                    .ifBlank { obj.optString("applyUrl").trim() }
                if (title.isBlank() || jobUrl.isBlank()) continue

                val categories = obj.optJSONObject("categories")
                val location = categories?.optString("location")?.trim().orEmpty()
                if (matchTokens.isNotEmpty() && !matchesTechRole(title.lowercase(Locale.US), matchTokens)) {
                    continue
                }
                val workplaceType = obj.optString("workplaceType").trim().lowercase(Locale.US)
                val description = stripHtml(
                    obj.optString("descriptionPlain").ifBlank { obj.optString("description") }
                ).take(2200)
                val lowerText = "$title $location $description".lowercase(Locale.US)
                val isRemote = workplaceType == "remote" || REMOTE_REGEX.containsMatchIn(location)

                add(
                    DiscoveredJob(
                        title = title,
                        company = companyName,
                        location = location.ifBlank { if (isRemote) "Remote" else "India" },
                        source = "Lever",
                        url = jobUrl,
                        description = description,
                        isRemote = isRemote,
                        isNcr = NCR_REGEX.containsMatchIn(lowerText),
                        contactEmail = EMAIL_REGEX.find(description)?.value.orEmpty()
                    )
                )
            }
        }
    }

    private fun fetchAshbyBoard(slug: String, matchTokens: Set<String>): List<DiscoveredJob> {
        val body = executeGet(
            url = "https://api.ashbyhq.com/posting-api/job-board/$slug",
            client = shortClient
        ) ?: return emptyList()

        val root = JSONObject(body)
        val jobs = root.optJSONArray("jobs") ?: return emptyList()
        val companyName = formatCompanySlug(slug)

        return buildList {
            for (i in 0 until jobs.length()) {
                if (size >= 35) break
                val obj = jobs.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val jobUrl = obj.optString("jobUrl").trim()
                    .ifBlank { obj.optString("applyUrl").trim() }
                if (title.isBlank() || jobUrl.isBlank()) continue

                val location = obj.optString("location").trim()
                if (matchTokens.isNotEmpty() && !matchesTechRole(title.lowercase(Locale.US), matchTokens)) {
                    continue
                }
                val isRemote = obj.optBoolean("isRemote", false) || REMOTE_REGEX.containsMatchIn(location)
                val description = stripHtml(
                    obj.optString("descriptionPlain").ifBlank { obj.optString("descriptionHtml") }
                ).take(2200)
                val lowerText = "$title $location $description".lowercase(Locale.US)

                add(
                    DiscoveredJob(
                        title = title,
                        company = companyName,
                        location = location.ifBlank { if (isRemote) "Remote" else "" },
                        source = "Ashby",
                        url = jobUrl,
                        description = description,
                        isRemote = isRemote,
                        isNcr = NCR_REGEX.containsMatchIn(lowerText),
                        contactEmail = EMAIL_REGEX.find(description)?.value.orEmpty()
                    )
                )
            }
        }
    }

    // ---- Zero-Key DuckDuckGo HTML India Job Search ----

    private fun fetchDuckDuckGoIndiaJobs(
        targetRoles: List<String>,
        expandedLocations: List<String>,
        includeRemote: Boolean
    ): List<DiscoveredJob> {
        val coreRoles = targetRoles.take(4).ifEmpty {
            listOf("AI ML Intern", "Android Developer", "Software Engineer Intern", "Backend Developer")
        }
        val roleClause = coreRoles.joinToString(" OR ") { "\"$it\"" }
        val locTerms = buildList {
            add("India")
            addAll(expandedLocations.take(5))
            if (includeRemote) add("remote")
        }.distinct()
        val locClause = locTerms.joinToString(" OR ")

        val queries = listOf(
            "site:workatastartup.com ($roleClause) ($locClause)",
            "site:linkedin.com/jobs ($roleClause) ($locClause)",
            "site:internshala.com ($roleClause) ($locClause)",
            "site:instahyre.com ($roleClause) ($locClause)",
            "site:wellfound.com ($roleClause) ($locClause)",
            "site:naukri.com ($roleClause) ($locClause)",
            "site:unstop.com ($roleClause) ($locClause)"
        )

        return buildList {
            for (query in queries) {
                val html = fetchDuckDuckGoHtml(query) ?: continue
                val results = parseDuckDuckGoResults(html)
                for (item in results.take(8)) {
                    val combined = "${item.title}\n${item.snippet}"
                    val lower = combined.lowercase(Locale.US)
                    val isRemote = REMOTE_REGEX.containsMatchIn(lower)
                    val isNcr = NCR_REGEX.containsMatchIn(lower)
                    val source = inferSourceFromUrl(item.url)
                    add(
                        DiscoveredJob(
                            title = cleanWebJobTitle(item.title),
                            company = inferCompanyFromWebResult(item.title, item.snippet),
                            location = inferIndiaLocation(combined, isRemote, isNcr),
                            source = source,
                            url = item.url,
                            description = item.snippet,
                            isRemote = isRemote,
                            isNcr = isNcr,
                            contactEmail = EMAIL_REGEX.find(combined)?.value.orEmpty()
                        )
                    )
                }
            }
        }
    }

    private data class DdgResult(
        val title: String,
        val url: String,
        val snippet: String
    )

    private fun fetchDuckDuckGoHtml(query: String): String? {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val request = Request.Builder()
            .url("https://html.duckduckgo.com/html/?q=$encoded")
            .addHeader("Accept", "text/html,application/xhtml+xml")
            .addHeader(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
            .get()
            .build()

        return runCatching {
            shortClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        }.getOrNull()
    }

    private fun parseDuckDuckGoResults(html: String): List<DdgResult> {
        val blocks = DDG_RESULT_LINK_REGEX.findAll(html).toList()
        val snippets = DDG_SNIPPET_REGEX.findAll(html).map { stripHtml(it.groupValues[1]) }.toList()

        return blocks.mapIndexedNotNull { idx, match ->
            val rawHref = match.groupValues[1]
            val url = unwrapDuckDuckGoUrl(rawHref)
            val title = stripHtml(match.groupValues[2])
            if (url.isBlank() || title.isBlank()) return@mapIndexedNotNull null
            DdgResult(
                title = title,
                url = url,
                snippet = snippets.getOrNull(idx).orEmpty()
            )
        }
    }

    private fun unwrapDuckDuckGoUrl(rawHref: String): String {
        val normalized = if (rawHref.startsWith("//")) "https:$rawHref" else rawHref
        val uddg = Regex("[?&]uddg=([^&]+)").find(normalized)?.groupValues?.get(1)
        return if (uddg != null) {
            runCatching { URLDecoder.decode(uddg, StandardCharsets.UTF_8.name()) }.getOrDefault(normalized)
        } else {
            normalized
        }
    }

    // ---- Existing Free Public JSON Feeds ----

    suspend fun fetchRemotiveJobs(
        searchTerm: String = "",
        limit: Int = 35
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
                        contactEmail = EMAIL_REGEX.find(description)?.value.orEmpty()
                    )
                )
            }
        }
    }

    suspend fun fetchArbeitnowJobs(
        roleKeywords: List<String> = emptyList(),
        limit: Int = 35
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        val body = executeGet("https://www.arbeitnow.com/api/job-board-api") ?: return@withContext emptyList()
        val root = JSONObject(body)
        val dataArray = root.optJSONArray("data") ?: return@withContext emptyList()

        val matchTokens = buildRoleTokens(roleKeywords)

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
                if (matchTokens.isNotEmpty() && !matchesTechRole(titleLower, matchTokens)) {
                    continue
                }

                val lowerText = "$title $location $description".lowercase(Locale.US)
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
                        contactEmail = EMAIL_REGEX.find(description)?.value.orEmpty()
                    )
                )
            }
        }
    }

    suspend fun fetchJobicyJobs(
        roleKeywords: List<String> = emptyList(),
        limit: Int = 35
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        val tag = when {
            roleKeywords.any { "android" in it } -> "android"
            roleKeywords.any { "ai" in it || "ml" in it || "llm" in it } -> "ai"
            roleKeywords.any { "python" in it || "data" in it } -> "data-science"
            else -> "dev"
        }
        val body = executeGet("https://jobicy.com/api/v2/remote-jobs?count=50&tag=$tag")
            ?: return@withContext emptyList()
        val root = JSONObject(body)
        val jobsArray = root.optJSONArray("jobs") ?: return@withContext emptyList()
        val matchTokens = buildRoleTokens(roleKeywords)

        buildList {
            for (i in 0 until jobsArray.length()) {
                if (size >= limit.coerceIn(1, 50)) break
                val obj = jobsArray.optJSONObject(i) ?: continue
                val title = obj.optString("jobTitle").trim()
                val company = obj.optString("companyName").trim()
                val jobUrl = obj.optString("url").trim()
                val location = obj.optString("jobGeo").trim().ifBlank { "Remote" }
                val rawDesc = obj.optString("jobDescription").ifBlank { obj.optString("jobExcerpt") }
                val description = stripHtml(rawDesc).take(2500)
                if (title.isBlank() && jobUrl.isBlank()) continue

                val titleLower = title.lowercase(Locale.US)
                if (matchTokens.isNotEmpty() && !matchesTechRole(titleLower, matchTokens)) {
                    continue
                }

                val lowerText = "$title $location $description".lowercase(Locale.US)
                add(
                    DiscoveredJob(
                        title = title,
                        company = company,
                        location = location,
                        source = "Jobicy",
                        url = jobUrl,
                        description = description,
                        isRemote = true,
                        isNcr = NCR_REGEX.containsMatchIn(lowerText),
                        contactEmail = EMAIL_REGEX.find(description)?.value.orEmpty()
                    )
                )
            }
        }
    }

    suspend fun fetchRemoteOkJobs(
        roleKeywords: List<String> = emptyList(),
        limit: Int = 35
    ): List<DiscoveredJob> = withContext(Dispatchers.IO) {
        val body = executeGet("https://remoteok.com/api") ?: return@withContext emptyList()
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return@withContext emptyList()
        val matchTokens = buildRoleTokens(roleKeywords)

        buildList {
            for (i in 0 until array.length()) {
                if (size >= limit.coerceIn(1, 50)) break
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("position").trim()
                val company = obj.optString("company").trim()
                val jobUrl = obj.optString("url").trim()
                    .ifBlank { obj.optString("apply_url").trim() }
                if (title.isBlank() || jobUrl.isBlank()) continue

                val titleLower = title.lowercase(Locale.US)
                val tagsText = buildString {
                    val tags = obj.optJSONArray("tags")
                    if (tags != null) {
                        for (t in 0 until tags.length()) {
                            append(tags.optString(t)).append(' ')
                        }
                    }
                }.lowercase(Locale.US)

                if (matchTokens.isNotEmpty() && !matchesTechRole("$titleLower $tagsText", matchTokens)) {
                    continue
                }

                val location = obj.optString("location").trim().ifBlank { "Remote" }
                val description = stripHtml(obj.optString("description")).take(2500)
                val lowerText = "$title $location $description".lowercase(Locale.US)

                add(
                    DiscoveredJob(
                        title = title,
                        company = company,
                        location = location,
                        source = "RemoteOK",
                        url = jobUrl,
                        description = description,
                        isRemote = true,
                        isNcr = NCR_REGEX.containsMatchIn(lowerText),
                        contactEmail = EMAIL_REGEX.find(description)?.value.orEmpty()
                    )
                )
            }
        }
    }

    // ---- Smart Filtering & Helpers ----

    /**
     * Filters out strictly foreign-restricted postings (Argentina/LATAM/North America/EU/UK/US/etc.)
     * across title, location, and description unless they are explicitly India/worldwide/APAC-eligible
     * or match one of the user's preferred locations.
     */
    private fun isForeignRestrictedJob(
        title: String,
        location: String,
        description: String,
        expandedPreferred: List<String>
    ): Boolean {
        val locLower = location.lowercase(Locale.US)
        val titleLower = title.lowercase(Locale.US)
        val descLower = description.lowercase(Locale.US)
        val combined = "$titleLower\n$locLower\n$descLower"

        val explicitlyGlobalOrIndia = GLOBAL_OR_INDIA_REGEX.containsMatchIn(locLower) ||
            GLOBAL_OR_INDIA_REGEX.containsMatchIn(titleLower) ||
            expandedPreferred.any { it.lowercase(Locale.US) in locLower }

        if (explicitlyGlobalOrIndia) return false

        if (REGION_LOCK_REGEX.containsMatchIn(combined)) {
            return !GLOBAL_OR_INDIA_REGEX.containsMatchIn(descLower)
        }

        if (FOREIGN_ONLY_LOC_REGEX.containsMatchIn(locLower) ||
            FOREIGN_ONLY_LOC_REGEX.containsMatchIn(titleLower)
        ) {
            return true
        }

        return false
    }

    private fun buildRoleTokens(roleKeywords: List<String>): Set<String> {
        return roleKeywords
            .flatMap { it.split(' ', '/', ',', '-') }
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.length >= 2 && it !in NOISE_ROLE_TOKENS }
            .toSet()
    }

    private fun matchesTechRole(haystackLower: String, roleTokens: Set<String>): Boolean {
        if (NON_TECH_EXCLUSIONS.any { it in haystackLower }) return false
        return roleTokens.any { token ->
            Regex("\\b${Regex.escape(token)}\\b").containsMatchIn(haystackLower)
        }
    }

    private fun inferSourceFromUrl(url: String): String {
        val lower = url.lowercase(Locale.US)
        return when {
            "workatastartup.com" in lower -> "YC"
            "linkedin.com/jobs" in lower -> "LinkedIn Jobs"
            "linkedin.com/posts" in lower -> "LinkedIn Post"
            "internshala.com" in lower -> "Internshala"
            "instahyre.com" in lower -> "Instahyre"
            "wellfound.com" in lower -> "Wellfound"
            "naukri.com" in lower -> "Naukri"
            "unstop.com" in lower -> "Unstop"
            "greenhouse.io" in lower -> "Greenhouse"
            "lever.co" in lower -> "Lever"
            "ashbyhq.com" in lower -> "Ashby"
            else -> "Web Search"
        }
    }

    private fun cleanWebJobTitle(rawTitle: String): String {
        return rawTitle
            .replace(
                Regex("\\s*[|\\-–—]\\s*(LinkedIn|Internshala|Instahyre|Wellfound|Naukri|Unstop|Work at a Startup|Y Combinator|Greenhouse|Lever|Ashby).*$", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()
            .ifBlank { rawTitle.trim() }
    }

    private fun inferCompanyFromWebResult(title: String, snippet: String): String {
        val atMatch = Regex("\\bat\\s+([A-Z][A-Za-z0-9&.'-]{1,30}(?:\\s+[A-Z][A-Za-z0-9&.'-]{1,20})?)")
            .find("$title $snippet")
        if (atMatch != null) return atMatch.groupValues[1].trim()
        val pipeParts = title.split(Regex("\\s+[\\-–—|]\\s+"))
        return if (pipeParts.size >= 2) pipeParts[1].trim().take(40) else ""
    }

    private fun inferIndiaLocation(text: String, isRemote: Boolean, isNcr: Boolean): String {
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
            "india" in lower -> "India"
            else -> ""
        }
    }

    private fun formatCompanySlug(slug: String): String {
        return slug.split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            }
    }

    // ---- Zero-Login Individual Leaf-Listing Unpackers ----

    private fun fetchLinkedInGuestJobs(
        targetRoles: List<String>,
        preferredLocations: List<String>,
        includeRemote: Boolean,
        isEarlyCareer: Boolean
    ): List<DiscoveredJob> {
        val queries = mutableListOf<String>()
        val primaryRole = targetRoles.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Software Engineer Intern"
        val city = preferredLocations.firstOrNull { !it.equals("remote", ignoreCase = true) } ?: "India"
        val expFilter = if (isEarlyCareer) "&f_E=1,2" else ""
        queries += "https://www.linkedin.com/jobs-guest/jobs/api/seeMoreJobPostings/search?keywords=${encodeUrl(primaryRole)}&location=${encodeUrl(city)}$expFilter"
        if (includeRemote) {
            queries += "https://www.linkedin.com/jobs-guest/jobs/api/seeMoreJobPostings/search?keywords=${encodeUrl(primaryRole)}&location=India&f_WT=2$expFilter"
        }
        val out = mutableListOf<DiscoveredJob>()
        for (url in queries) {
            val html = executeGet(url, client = shortClient) ?: continue
            out.addAll(parseLinkedInGuestHtml(html))
        }
        return out.distinctBy { it.url.lowercase(Locale.US) }.take(30)
    }

    private fun fetchUnstopPublicJobs(
        targetRoles: List<String>,
        isEarlyCareer: Boolean
    ): List<DiscoveredJob> {
        val term = targetRoles.firstOrNull()?.takeIf { it.isNotBlank() } ?: "software"
        val oppType = if (isEarlyCareer) "internships" else "jobs"
        val url = "https://unstop.com/api/public/opportunity/search-new?opportunity=$oppType&searchTerm=${encodeUrl(term)}&per_page=25"
        val body = executeGet(url, client = shortClient) ?: return emptyList()
        return parseUnstopPublicJson(body, oppType)
    }

    private fun fetchInternshalaPublicJobs(
        targetRoles: List<String>,
        preferredLocations: List<String>
    ): List<DiscoveredJob> {
        val primary = targetRoles.firstOrNull()?.lowercase(Locale.US).orEmpty()
        val slug = when {
            "android" in primary || "kotlin" in primary -> "android-app-development"
            "ai" in primary || "ml" in primary || "machine learning" in primary -> "machine-learning"
            "data" in primary -> "data-science"
            "backend" in primary || "node" in primary -> "backend-development"
            "full" in primary -> "full-stack-development"
            "python" in primary -> "python-django"
            else -> "software-development"
        }
        val city = preferredLocations.firstOrNull { !it.equals("remote", ignoreCase = true) }
            ?.lowercase(Locale.US)?.replace(" ", "-")
        val urls = buildList {
            add("https://internshala.com/internships/${slug}-internship/")
            if (!city.isNullOrBlank()) {
                add("https://internshala.com/internships/${slug}-internship-in-$city/")
            }
        }
        val out = mutableListOf<DiscoveredJob>()
        for (url in urls) {
            val html = executeGet(url, client = shortClient) ?: continue
            out.addAll(parseInternshalaListingHtml(html))
        }
        return out.distinctBy { it.url.lowercase(Locale.US) }.take(25)
    }

    private fun encodeUrl(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun executeGet(url: String, client: OkHttpClient = httpClient): String? {
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .addHeader("User-Agent", "JobPilotAndroid/0.7")
            .get()
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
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
        private val GREENHOUSE_SLUGS = listOf(
            "razorpay", "groww", "cred", "postman", "browserstack", "phonepe",
            "stripe", "gitlab", "coinbase", "figma", "notion", "vercel",
            "anthropic", "databricks", "cloudflare", "mongodb", "elastic",
            "confluent", "datadog", "twilio", "dropbox", "airtable",
            "webflow", "reddit", "discord", "samsara", "plaid", "brex"
        )
        private val LEVER_SLUGS = listOf(
            "meesho", "dunzo", "paytm", "zeta", "cred", "atlassian", "spotify"
        )
        private val ASHBY_SLUGS = listOf(
            "linear", "perplexity", "openai", "ramp", "cohere", "langfuse", "supabase"
        )

        private val RSS_ITEM_REGEX = Regex(
            "<item>(.*?)</item>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        private val DDG_RESULT_LINK_REGEX = Regex(
            "<a[^>]*class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        private val DDG_SNIPPET_REGEX = Regex(
            "class=\"result__snippet\"[^>]*>(.*?)</a>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        internal fun parseLinkedInGuestHtml(html: String): List<DiscoveredJob> {
            if (html.isBlank()) return emptyList()
            val doc = Jsoup.parse(html)
            val cards = doc.select("li, div.base-card, div.job-search-card")
            val out = mutableListOf<DiscoveredJob>()
            for (card in cards) {
                val linkEl = card.selectFirst("a.base-card__full-link, a[href*='/jobs/view/']") ?: continue
                val rawHref = linkEl.attr("href").trim().substringBefore("?")
                val idMatch = Regex("/jobs/view/(?:[^/]*-)?(\\d{6,})").find(rawHref)
                val cleanUrl = if (idMatch != null) {
                    "https://www.linkedin.com/jobs/view/${idMatch.groupValues[1]}"
                } else {
                    rawHref
                }
                val title = card.selectFirst("h3.base-search-card__title, h3, .sr-only")?.text()?.trim().orEmpty()
                    .ifBlank { linkEl.text().trim() }
                val company = card.selectFirst("h4.base-search-card__subtitle, h4, a.hidden-nested-link")?.text()?.trim().orEmpty()
                val location = card.selectFirst("span.job-search-card__location")?.text()?.trim().orEmpty()
                if (title.isBlank() || cleanUrl.isBlank()) continue
                if (!JobUrlFilter.isIndividualJobUrl(cleanUrl, title)) continue
                val isRemote = location.contains("remote", ignoreCase = true) || title.contains("remote", ignoreCase = true)
                out += DiscoveredJob(
                    title = title,
                    company = company,
                    location = location.ifBlank { if (isRemote) "Remote" else "India" },
                    source = "LinkedIn",
                    url = cleanUrl,
                    description = "",
                    isRemote = isRemote,
                    isNcr = NCR_REGEX.containsMatchIn(location)
                )
            }
            return out.distinctBy { it.url.lowercase(Locale.US) }
        }

        internal fun parseUnstopPublicJson(rawJson: String, opportunityType: String = "internships"): List<DiscoveredJob> {
            if (rawJson.isBlank()) return emptyList()
            return runCatching {
                val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; isLenient = true }
                val root = json.parseToJsonElement(rawJson) as? kotlinx.serialization.json.JsonObject ?: return emptyList()
                val dataField = root["data"]
                val dataArr: kotlinx.serialization.json.JsonArray = when (dataField) {
                    is kotlinx.serialization.json.JsonObject ->
                        dataField["data"] as? kotlinx.serialization.json.JsonArray ?: return emptyList()
                    is kotlinx.serialization.json.JsonArray -> dataField
                    else -> return emptyList()
                }
                val out = mutableListOf<DiscoveredJob>()
                for (el in dataArr) {
                    val obj = el as? kotlinx.serialization.json.JsonObject ?: continue
                    val id = (obj["id"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                    if (id <= 0L) continue
                    val title = (obj["title"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim().orEmpty()
                    val publicUrl = (obj["public_url"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim().orEmpty()
                    val slug = title.lowercase(Locale.US)
                        .replace(Regex("[^a-z0-9]+"), "-")
                        .trim('-')
                        .ifBlank { "opportunity" }
                    val cleanUrl = when {
                        publicUrl.startsWith("http") -> publicUrl
                        publicUrl.isNotBlank() -> "https://unstop.com/${publicUrl.trimStart('/')}"
                        else -> "https://unstop.com/$opportunityType/$slug-$id"
                    }
                    if (!JobUrlFilter.isIndividualJobUrl(cleanUrl, title)) continue
                    val orgObj = obj["organisation"] as? kotlinx.serialization.json.JsonObject
                    val company = (orgObj?.get("name") as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim().orEmpty()
                    val locArr = obj["locations"] as? kotlinx.serialization.json.JsonArray
                    val location = (locArr?.firstOrNull() as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim().orEmpty()
                        .ifBlank { "India" }
                    val isRemote = location.contains("remote", ignoreCase = true) ||
                        location.contains("work from home", ignoreCase = true)
                    out += DiscoveredJob(
                        title = title,
                        company = company,
                        location = location,
                        source = "Unstop",
                        url = cleanUrl,
                        description = "",
                        isRemote = isRemote,
                        isNcr = NCR_REGEX.containsMatchIn(location)
                    )
                }
                out.distinctBy { it.url.lowercase(Locale.US) }
            }.getOrDefault(emptyList())
        }

        internal fun parseInternshalaListingHtml(html: String): List<DiscoveredJob> {
            if (html.isBlank()) return emptyList()
            val doc = Jsoup.parse(html)
            val cards = doc.select("div.individual_internship, div.internship_meta")
            val out = mutableListOf<DiscoveredJob>()
            for (card in cards) {
                val linkEl = card.selectFirst("a[href*='/internship/detail/'], a[href*='/job/detail/']") ?: continue
                val href = linkEl.attr("href").trim()
                val cleanUrl = when {
                    href.startsWith("http") -> href.substringBefore("?")
                    href.startsWith("/") -> "https://internshala.com${href.substringBefore("?")}"
                    else -> continue
                }
                val title = card.selectFirst("h3.job-internship-name, .job-internship-name, .profile")?.text()?.trim().orEmpty()
                    .ifBlank { linkEl.text().trim() }
                val company = card.selectFirst("p.company-name, .company_name, .company-name")?.text()?.trim().orEmpty()
                val location = card.selectFirst(".locations, .location_link")?.text()?.trim().orEmpty()
                val stipend = card.selectFirst(".stipend")?.text()?.trim().orEmpty()
                if (title.isBlank() || !JobUrlFilter.isIndividualJobUrl(cleanUrl, title)) continue
                val isRemote = location.contains("work from home", ignoreCase = true) ||
                    location.contains("remote", ignoreCase = true)
                out += DiscoveredJob(
                    title = title,
                    company = company,
                    location = location.ifBlank { if (isRemote) "Work from Home" else "India" },
                    source = "Internshala",
                    url = cleanUrl,
                    description = if (stipend.isNotBlank()) "Stipend: $stipend" else "",
                    isRemote = isRemote,
                    isNcr = NCR_REGEX.containsMatchIn(location)
                )
            }
            return out.distinctBy { it.url.lowercase(Locale.US) }
        }

        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val REMOTE_REGEX = Regex("\\b(remote|work from home|wfh|anywhere)\\b", RegexOption.IGNORE_CASE)
        private val NCR_REGEX = Regex("\\b(delhi|new delhi|noida|greater noida|gurgaon|gurugram|faridabad|ghaziabad|ncr)\\b", RegexOption.IGNORE_CASE)

        private val GLOBAL_OR_INDIA_REGEX = Regex(
            "\\b(india|worldwide|anywhere|global|apac|asia)\\b",
            RegexOption.IGNORE_CASE
        )
        private val REGION_LOCK_REGEX = Regex(
            "\\b(us only|u\\.s\\. only|usa only|united states only|must be located in the us|must reside in the us|authorized to work in the us|authorized to work in the u\\.s|us work authorization|us citizen|u\\.s\\. citizen|us-based only|north america only|americas only|canada only|uk only|eu only|europe only|germany only|emea only|latam only|australia only|remote\\s*[-–(,]\\s*us\\b|us remote|no sponsorship|eu work permit required|german fluent|fluent in german)\\b",
            RegexOption.IGNORE_CASE
        )
        private val FOREIGN_ONLY_LOC_REGEX = Regex(
            "\\b(argentina|brazil|mexico|chile|colombia|peru|uruguay|costa rica|latam|latin america|south america|north america|americas|spain|madrid|barcelona|france|paris|italy|portugal|poland|romania|ukraine|czech|hungary|sweden|norway|denmark|finland|switzerland|zurich|austria|vienna|belgium|netherlands|amsterdam|ireland|dublin|germany|berlin|munich|hamburg|frankfurt|stuttgart|emea|uk|united kingdom|london|usa|united states|u\\.s\\.|san francisco|new york|seattle|austin|boston|chicago|los angeles|canada|toronto|vancouver|new zealand|australia|sydney|japan|korea|singapore)\\b",
            RegexOption.IGNORE_CASE
        )
        private val NOISE_ROLE_TOKENS = setOf("and", "the", "for", "with", "of", "in", "or")
        private val NON_TECH_EXCLUSIONS = listOf(
            "account executive", "sales manager", "customer support", "bookkeeper",
            "nurse", "therapist", "recruiter", "hr manager", "legal counsel", "office manager",
            "talent acquisition", "marketing manager", "content writer"
        )
    }
}
