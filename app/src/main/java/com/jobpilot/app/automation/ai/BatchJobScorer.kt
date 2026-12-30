package com.jobpilot.app.automation.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.security.MessageDigest
import java.util.Locale

/**
 * Compact representation of a pre-filtered job queued for batch LLM scoring.
 */
data class BatchJobCandidate(
    val id: Long,
    val title: String,
    val company: String,
    val location: String = "",
    val url: String = "",
    val description: String = ""
)

/**
 * Thread-safe LRU cache keyed by `url + SHA-256(description)` so no job is ever scored twice.
 */
class LruScoreCache(val maxEntries: Int = DEFAULT_MAX_ENTRIES) {
    init {
        require(maxEntries >= 1) { "maxEntries must be >= 1, got $maxEntries" }
    }

    private val lock = Any()
    private val map = object : LinkedHashMap<String, Pair<Int, String>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Int, String>>?): Boolean {
            return size > maxEntries
        }
    }

    fun get(key: String): Pair<Int, String>? = synchronized(lock) { map[key] }

    fun put(key: String, score: Int, reason: String) {
        synchronized(lock) {
            map[key] = score.coerceIn(0, 100) to reason.trim()
        }
    }

    fun getForJob(url: String, description: String): Pair<Int, String>? =
        get(BatchJobScorer.cacheKey(url, description))

    fun putForJob(url: String, description: String, score: Int, reason: String) {
        put(BatchJobScorer.cacheKey(url, description), score, reason)
    }

    fun contains(key: String): Boolean = synchronized(lock) { map.containsKey(key) }

    fun size(): Int = synchronized(lock) { map.size }

    fun clear() = synchronized(lock) { map.clear() }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 500
    }
}

/**
 * Batch LLM job scorer: groups 5–8 pre-filtered jobs into a single compact prompt
 * returning `[{"id":1,"score":82,"reason":"short"}]` and caches every scored result
 * by normalized `url` + SHA-256 hash of description.
 *
 * Pure Kotlin / zero Android framework imports for fast JVM unit testing.
 */
class BatchJobScorer(
    val cache: LruScoreCache = LruScoreCache(),
    val batchSize: Int = DEFAULT_BATCH_SIZE
) {
    init {
        require(batchSize in 1..MAX_BATCH_SIZE) { "batchSize must be in 1..$MAX_BATCH_SIZE, got $batchSize" }
    }

    /**
     * Scores [jobs] using [cache] first, then sends only uncached jobs in chunks of [batchSize]
     * (default 6, target 5–8) to [invokeLlm]. Returns a map of `jobId -> (score, reason)`.
     */
    suspend fun scoreJobs(
        jobs: List<BatchJobCandidate>,
        candidateSummary: String,
        invokeLlm: suspend (systemPrompt: String, userPrompt: String) -> Result<String>
    ): Map<Long, Pair<Int, String>> {
        if (jobs.isEmpty()) return emptyMap()

        val results = LinkedHashMap<Long, Pair<Int, String>>(jobs.size)
        val uncached = mutableListOf<BatchJobCandidate>()

        for (job in jobs) {
            val cached = cache.getForJob(job.url, job.description)
            if (cached != null) {
                results[job.id] = cached
            } else {
                uncached += job
            }
        }

        if (uncached.isEmpty()) return results

        for (chunk in chunkJobs(uncached, batchSize)) {
            val prompt = buildBatchPrompt(chunk, candidateSummary)
            val rawResponse = invokeLlm(SYSTEM_PROMPT, prompt).getOrNull() ?: continue
            val parsed = parseBatchScoresJson(rawResponse)
            for (job in chunk) {
                val entry = parsed[job.id] ?: continue
                results[job.id] = entry
                cache.putForJob(job.url, job.description, entry.first, entry.second)
            }
        }

        return results
    }

    companion object {
        const val MIN_BATCH_SIZE = 5
        const val DEFAULT_BATCH_SIZE = 6
        const val MAX_BATCH_SIZE = 8
        private const val MAX_REASON_CHARS = 160
        private const val MAX_DESC_CHARS_PER_JOB = 520

        const val SYSTEM_PROMPT =
            "You are a fast, strict job-fit scorer. Score each job 0-100 against the candidate summary. " +
                "Respond ONLY with a raw JSON array of objects: [{\"id\":1,\"score\":82,\"reason\":\"short\"}]. " +
                "Keep each reason under 12 words. No markdown fences or prose."

        private val lenientJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        /**
         * Splits [jobs] into batches capped at [batchSize] (clamped to 1..[MAX_BATCH_SIZE]).
         */
        fun chunkJobs(
            jobs: List<BatchJobCandidate>,
            batchSize: Int = DEFAULT_BATCH_SIZE
        ): List<List<BatchJobCandidate>> {
            if (jobs.isEmpty()) return emptyList()
            val size = batchSize.coerceIn(1, MAX_BATCH_SIZE)
            return jobs.chunked(size)
        }

        /**
         * Builds a compact prompt scoring 5–8 pre-filtered jobs in a single LLM call.
         */
        fun buildBatchPrompt(
            jobs: List<BatchJobCandidate>,
            candidateSummary: String,
            maxDescCharsPerJob: Int = MAX_DESC_CHARS_PER_JOB
        ): String = buildString {
            appendLine("Candidate:")
            appendLine(candidateSummary.trim().replace(WHITESPACE_REGEX, " ").take(600))
            appendLine()
            appendLine("Jobs (score each 0-100):")
            jobs.forEach { job ->
                val title = job.title.trim().replace(WHITESPACE_REGEX, " ").take(90)
                val company = job.company.trim().replace(WHITESPACE_REGEX, " ").take(60)
                val loc = job.location.trim().replace(WHITESPACE_REGEX, " ").take(45)
                val snippet = job.description.trim().replace(WHITESPACE_REGEX, " ").take(maxDescCharsPerJob)
                append("{\"id\":").append(job.id)
                append(",\"t\":\"").append(escapeJsonString(title)).append("\"")
                append(",\"c\":\"").append(escapeJsonString(company)).append("\"")
                if (loc.isNotBlank()) {
                    append(",\"l\":\"").append(escapeJsonString(loc)).append("\"")
                }
                if (snippet.isNotBlank()) {
                    append(",\"d\":\"").append(escapeJsonString(snippet)).append("\"")
                }
                appendLine("}")
            }
            appendLine()
            append("Return ONLY JSON array: [{\"id\":<id>,\"score\":<0-100>,\"reason\":\"<short>\"}]")
        }

        /**
         * Pure JVM-testable parser for compact batch score JSON output.
         * Supports:
         * - Raw JSON arrays: `[{"id":1,"score":82,"reason":"strong Kotlin match"}]`
         * - Markdown-fenced JSON arrays
         * - Wrapper objects (e.g. `{"scores":[...]}` or `{"results":[...]}`) from `json_object` mode
         * - Surrounding prose around the JSON array
         *
         * Clamps scores to `0..100` and never throws on malformed input.
         */
        fun parseBatchScoresJson(rawJson: String): Map<Long, Pair<Int, String>> {
            if (rawJson.isBlank()) return emptyMap()
            val cleaned = stripCodeFences(rawJson)

            val arrayElement: JsonArray = extractJsonArray(cleaned) ?: return emptyMap()
            val result = LinkedHashMap<Long, Pair<Int, String>>(arrayElement.size)

            for (item in arrayElement) {
                val obj = runCatching { item.jsonObject }.getOrNull() ?: continue
                val idPrim = obj["id"]?.jsonPrimitive ?: continue
                val id = idPrim.longOrNull ?: idPrim.contentOrNull?.trim()?.toLongOrNull() ?: continue

                val scorePrim = obj["score"]?.jsonPrimitive ?: continue
                val rawScore = scorePrim.intOrNull
                    ?: scorePrim.contentOrNull?.trim()?.toDoubleOrNull()?.toInt()
                    ?: continue
                val score = rawScore.coerceIn(0, 100)

                val reason = obj["reason"]?.jsonPrimitive?.contentOrNull
                    ?.trim()
                    ?.take(MAX_REASON_CHARS)
                    .orEmpty()

                result[id] = score to reason
            }

            return result
        }

        /**
         * Deterministic cache key combining normalized URL + SHA-256 hash of normalized description.
         */
        fun cacheKey(url: String, description: String): String {
            val normalizedUrl = url
                .trim()
                .substringBefore('#')
                .trimEnd('/')
                .lowercase(Locale.US)
            val normalizedDesc = description
                .trim()
                .replace(WHITESPACE_REGEX, " ")
            return "$normalizedUrl|${sha256Hex(normalizedDesc)}"
        }

        /**
         * Lowercase hex SHA-256 digest of [input].
         */
        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            val hex = CharArray(digest.size * 2)
            for (i in digest.indices) {
                val v = digest[i].toInt() and 0xFF
                hex[i * 2] = HEX_CHARS[v ushr 4]
                hex[i * 2 + 1] = HEX_CHARS[v and 0x0F]
            }
            return String(hex)
        }

        private fun extractJsonArray(cleaned: String): JsonArray? {
            // 1. Direct parse attempt
            runCatching { lenientJson.parseToJsonElement(cleaned) }.getOrNull()?.let { el ->
                when (el) {
                    is JsonArray -> return el
                    is JsonObject -> {
                        for (key in WRAPPER_ARRAY_KEYS) {
                            el[key]?.let { candidate ->
                                if (candidate is JsonArray) return candidate
                            }
                        }
                        el.values.firstOrNull { it is JsonArray }?.let { return it.jsonArray }
                    }
                    else -> Unit
                }
            }

            // 2. Slice out outermost [...] substring when wrapped in prose
            val start = cleaned.indexOf('[')
            val end = cleaned.lastIndexOf(']')
            if (start >= 0 && end > start) {
                runCatching {
                    lenientJson.parseToJsonElement(cleaned.substring(start, end + 1)).jsonArray
                }.getOrNull()?.let { return it }
            }

            return null
        }

        private fun stripCodeFences(raw: String): String {
            var s = raw.trim()
            if (s.startsWith("```json", ignoreCase = true)) {
                s = s.substring(7)
            } else if (s.startsWith("```")) {
                s = s.substring(3)
            }
            if (s.endsWith("```")) {
                s = s.substring(0, s.length - 3)
            }
            return s.trim()
        }

        private fun escapeJsonString(value: String): String = buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n', '\r', '\t' -> append(' ')
                    else -> if (ch.code >= 0x20) append(ch)
                }
            }
        }

        private val WHITESPACE_REGEX = Regex("\\s+")
        private val WRAPPER_ARRAY_KEYS = listOf("scores", "results", "jobs", "items", "data")
        private val HEX_CHARS = "0123456789abcdef".toCharArray()
    }
}
