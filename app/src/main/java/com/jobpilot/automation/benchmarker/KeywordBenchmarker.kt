package com.jobpilot.automation.benchmarker

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jobpilot.data.db.entities.KeywordBenchmarkCacheEntity
import com.jobpilot.data.prefs.EncryptedPrefsVault
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class KeywordBenchmarker(
    private val context: Context,
    private val cacheDao: KeywordBenchmarkCacheDao
) {
    
    private val vault = EncryptedPrefsVault(context)
    private val gson = Gson()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
    
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val serperUrl = "https://google.serper.dev/search"
    
    data class BenchmarkRequest(
        val targetJD: String,
        val roleFamily: String
    )
    
    data class BenchmarkResult(
        val mustHave: List<RankedKeyword>,
        val preferred: List<RankedKeyword>,
        val hiddenVerbPhrases: List<RankedKeyword>,
        val titleDialect: List<RankedKeyword>,
        val allRanked: List<RankedKeyword>
    )
    
    data class RankedKeyword(
        val term: String,
        val layer: String,
        val frequency: Int,
        val importance: Int,
        val matchType: String,
        val sourceTerm: String? = null
    )
    
    data class SynonymMapEntry(
        val canonical: String,
        val synonyms: List<String>
    )
    
    private val developerSynonymMap = mapOf(
        "REST APIs" to listOf("RESTful services", "HTTP APIs"),
        "SQL" to listOf("PostgreSQL", "MySQL", "relational databases"),
        "CI/CD" to listOf("GitHub Actions", "automated deployment pipelines"),
        "Unit testing" to listOf("pytest", "JUnit", "automated test suites"),
        "Version control" to listOf("Git", "GitHub", "PR workflows"),
        "Containerization" to listOf("Docker", "containerized services"),
        "Frontend" to listOf("React.js", "React", "UI components"),
        "Data pipelines" to listOf("ETL", "data ingestion scripts"),
        "Cloud" to listOf("AWS", "GCP", "Azure"),
        "LLM workflows" to listOf("RAG", "retrieval-augmented generation", "prompt pipelines")
    )
    
    suspend fun getBenchmarkedKeywords(request: BenchmarkRequest): BenchmarkResult {
        val targetJdHash = hashString(request.targetJD)
        val cacheKey = KeywordBenchmarkCacheEntity.generateCacheKey(request.roleFamily, targetJdHash)
        
        val cached = cacheDao.getByKey(cacheKey)
        if (cached != null && !cached.isExpired()) {
            return gson.fromJson(cached.benchmarkJson, BenchmarkResult::class.java)
        }
        
        val similarPostings = searchSimilarPostings(request.targetJD, request.roleFamily)
        val extractedLayers = extractFourLayers(request.targetJD, similarPostings)
        val rankedKeywords = rankAndMapKeywords(extractedLayers, request.targetJD)
        
        val result = BenchmarkResult(
            mustHave = rankedKeywords.filter { it.layer == "mustHave" },
            preferred = rankedKeywords.filter { it.layer == "preferred" },
            hiddenVerbPhrases = rankedKeywords.filter { it.layer == "hiddenVerbPhrases" },
            titleDialect = rankedKeywords.filter { it.layer == "titleDialect" },
            allRanked = rankedKeywords
        )
        
        val cacheEntity = KeywordBenchmarkCacheEntity(
            cacheKey = cacheKey,
            roleFamily = request.roleFamily,
            targetJdHash = targetJdHash,
            benchmarkJson = gson.toJson(result)
        )
        cacheDao.insert(cacheEntity)
        
        return result
    }
    
    private fun searchSimilarPostings(targetJD: String, roleFamily: String): List<String> {
        val apiKey = vault.getSerperApiKey() ?: return emptyList()
        
        val query = buildSearchQuery(targetJD, roleFamily)
        val requestBody = JsonObject().apply {
            addProperty("q", query)
            addProperty("num", 10)
            add("gl", JsonParser.parseString("\"us\""))
            add("hl", JsonParser.parseString("\"en\""))
        }.toString().toRequestBody(jsonMediaType)
        
        val httpRequest = Request.Builder()
            .url(serperUrl)
            .post(requestBody)
            .addHeader("X-API-KEY", apiKey)
            .addHeader("Content-Type", "application/json")
            .build()
        
        return try {
            okHttpClient.newCall(httpRequest).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string() ?: return@use emptyList()
                parseSerperResults(body)
            }
        } catch (e: IOException) {
            emptyList()
        }
    }
    
    private fun buildSearchQuery(targetJD: String, roleFamily: String): String {
        val titleKeywords = extractTitleKeywords(targetJD)
        val baseQuery = if (titleKeywords.isNotEmpty()) {
            titleKeywords.joinToString(" ") { "\"$it\"" }
        } else {
            roleFamily
        }
        return "$baseQuery (site:linkedin.com/jobs OR site:indeed.com OR site:glassdoor.com OR site:wellfound.com)"
    }
    
    private fun extractTitleKeywords(jd: String): List<String> {
        val keywords = mutableListOf<String>()
        val titlePatterns = listOf(
            Regex("(?i)\\b(senior|junior|lead|principal|staff)\\s+\\w+\\s+(engineer|developer|scientist|analyst)\\b"),
            Regex("(?i)\\b(software|backend|frontend|full.?stack|mobile|devops|data|ml|ai|machine learning)\\s+(engineer|developer|scientist)\\b"),
            Regex("(?i)\\b(intern|trainee|graduate|entry.?level)\\s+\\w+\\b")
        )
        
        for (pattern in titlePatterns) {
            pattern.findAll(jd).forEach { keywords.add(it.value) }
        }
        return keywords.distinct().take(3)
    }
    
    private fun parseSerperResults(json: String): List<String> {
        return try {
            val parsed = JsonParser.parseString(json).asJsonObject
            val organic = parsed.getAsJsonArray("organic") ?: return emptyList()
            
            organic.asSequence()
                .take(5)
                .mapNotNull { item ->
                    val obj = item.asJsonObject
                    val snippet = obj.get("snippet")?.asString ?: ""
                    val title = obj.get("title")?.asString ?: ""
                    if (snippet.length > 50) "$title: $snippet" else null
                }
                .toList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private data class ExtractedLayers(
        val mustHave: List<String>,
        val preferred: List<String>,
        val hiddenVerbPhrases: List<String>,
        val titleDialect: List<String>
    )
    
    private fun extractFourLayers(targetJD: String, similarPostings: List<String>): ExtractedLayers {
        val allText = buildList { add(targetJD); addAll(similarPostings) }.joinToString("\n\n")
        
        val mustHave = extractLayer(allText, listOf(
            Regex("(?i)(?:must have|required|mandatory|essential)\\s+[^.]*"),
            Regex("(?i)\\b(?:proficient|expert|strong|deep)\\s+(?:in|with)\\s+[^.]*"),
            Regex("(?i)\\b(?:bachelor|master|phd|degree)\\s+[^.]*")
        ))
        
        val preferred = extractLayer(allText, listOf(
            Regex("(?i)(?:preferred|nice to have|bonus|plus|advantage)\\s+[^.]*"),
            Regex("(?i)(?:familiar|exposure|experience with)\\s+[^.]*")
        ))
        
        val hiddenVerbPhrases = extractLayer(allText, listOf(
            Regex("(?i)\\b(?:build|develop|design|implement|create|architect|optimize|automate|deploy|maintain|monitor|debug|test|refactor|scale|integrate|migrate|analyze|visualize|pipeline|dashboard|etl|ci/cd|api|service|microservice|database|model|train|infer|prompt|rag|agent)\\s+\\w+"),
            Regex("(?i)(?:responsible for|accountable for|own|lead|drive)\\s+[^.]*")
        ))
        
        val titleDialect = extractTitleDialect(allText)
        
        return ExtractedLayers(mustHave, preferred, hiddenVerbPhrases, titleDialect)
    }
    
    private fun extractLayer(text: String, patterns: List<Regex>): List<String> {
        val results = mutableSetOf<String>()
        for (pattern in patterns) {
            pattern.findAll(text).forEach { match ->
                val cleaned = match.value
                    .replace(Regex("(?i)^(must have|required|mandatory|essential|preferred|nice to have|bonus|plus|advantage|familiar|exposure|experience with|proficient|expert|strong|deep|responsible for|accountable for|own|lead|drive)\\s+"), "")
                    .trim()
                    .takeIf { it.length > 2 && it.length < 80 }
                cleaned?.let { results.add(it) }
            }
        }
        return results.toList()
    }
    
    private fun extractTitleDialect(text: String): List<String> {
        val results = mutableSetOf<String>()
        val titlePattern = Regex("(?i)\\b(software|backend|frontend|full.?stack|mobile|devops|data|ml|ai|machine learning|cloud|platform|site reliability|security|qa|test)\\s+(engineer|developer|scientist|analyst|architect)\\b")
        titlePattern.findAll(text).forEach { results.add(it.value) }
        
        val acronymPattern = Regex("(?i)\\b(API|REST|GraphQL|SQL|NoSQL|CI/CD|ML|AI|LLM|RAG|NLP|CV|AWS|GCP|GCP|K8s|Docker|React|Vue|Angular|Node|Python|Java|Go|Rust|TypeScript|JavaScript)\\b")
        acronymPattern.findAll(text).forEach { results.add(it.value.uppercase()) }
        
        return results.toList()
    }
    
    private fun rankAndMapKeywords(layers: ExtractedLayers, targetJD: String): List<RankedKeyword> {
        val allTerms = mutableMapOf<String, MutableMap<String, Any>>()
        val layerPriority = mapOf(
            "mustHave" to 3,
            "hiddenVerbPhrases" to 2,
            "preferred" to 1,
            "titleDialect" to 2
        )
        
        fun addTerms(terms: List<String>, layer: String) {
            for (term in terms) {
                val normalized = term.lowercase().trim()
                val entry = allTerms.getOrPut(normalized) { mutableMapOf() }
                entry["frequency"] = (entry["frequency"] as? Int ?: 0) + 1
                entry["importance"] = Math.max(entry["importance"] as? Int ?: 0, layerPriority[layer] ?: 0)
                entry["layer"] = layer
                entry["original"] = term
            }
        }
        
        addTerms(layers.mustHave, "mustHave")
        addTerms(layers.preferred, "preferred")
        addTerms(layers.hiddenVerbPhrases, "hiddenVerbPhrases")
        addTerms(layers.titleDialect, "titleDialect")
        
        val ranked = allTerms.entries
            .map { (normalized, data) ->
                val original = data["original"] as String
                val frequency = data["frequency"] as Int
                val importance = data["importance"] as Int
                val layer = data["layer"] as String
                val score = frequency * 10 + importance * 5
                
                val matchType = determineMatchType(normalized, targetJD.lowercase())
                RankedKeyword(
                    term = original,
                    layer = layer,
                    frequency = frequency,
                    importance = importance,
                    matchType = matchType,
                    sourceTerm = if (matchType == "Rephraseable Match") findCanonical(normalized) else null
                )
            }
            .sortedByDescending { it.frequency * 10 + it.importance * 5 }
            .toList()
        
        return ranked
    }
    
    private fun determineMatchType(normalizedTerm: String, targetJDLower: String): String {
        if (targetJDLower.contains(normalizedTerm)) {
            return "Direct Match"
        }
        
        for ((canonical, synonyms) in developerSynonymMap) {
            val canonicalLower = canonical.lowercase()
            if (synonyms.any { it.lowercase() == normalizedTerm } && targetJDLower.contains(canonicalLower)) {
                return "Rephraseable Match"
            }
            if (normalizedTerm == canonicalLower && synonyms.any { targetJDLower.contains(it.lowercase()) }) {
                return "Rephraseable Match"
            }
        }
        
        return "Genuine Gap"
    }
    
    private fun findCanonical(normalizedTerm: String): String? {
        for ((canonical, synonyms) in developerSynonymMap) {
            if (canonical.lowercase() == normalizedTerm || synonyms.any { it.lowercase() == normalizedTerm }) {
                return canonical
            }
        }
        return null
    }
    
    private fun hashString(input: String): String {
        return try {
            MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
                .joinToString("") { "%02x".format(it) }
                .take(16)
        } catch (e: Exception) {
            input.hashCode().toString()
        }
    }
}

interface KeywordBenchmarkCacheDao {
    fun getByKey(key: String): KeywordBenchmarkCacheEntity?
    fun insert(entity: KeywordBenchmarkCacheEntity)
}