package com.jobpilot.app.automation

import com.jobpilot.app.data.db.KeywordBenchmarkCacheEntity
import com.jobpilot.app.data.network.SerperClient
import com.jobpilot.app.data.repo.JobPilotRepository
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * Result returned by [KeywordBenchmarker.benchmarkForRole].
 */
data class BenchmarkResult(
    val contextText: String,
    val sourceUrls: List<String>,
    val fromCache: Boolean
)

/**
 * Benchmarks role keywords across 2-3 similar live postings via Serper (if configured),
 * caching results in Room for a 7-day TTL to avoid burning search quota or Gemini tokens.
 */
class KeywordBenchmarker(
    private val repository: JobPilotRepository,
    private val serperClient: SerperClient,
    private val keyVault: SecureKeyVault
) {
    /**
     * Normalizes a job title into a deterministic snake_case cache key
     * (e.g. "Android Developer Intern" -> "android_developer_intern").
     */
    fun normalizeRoleKey(title: String): String {
        val cleaned = title
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return cleaned.take(64).ifBlank { "general_role" }
    }

    suspend fun benchmarkForRole(
        roleTitle: String,
        targetJd: String
    ): BenchmarkResult = withContext(Dispatchers.IO) {
        val roleKey = normalizeRoleKey(roleTitle)

        // 1. Check 7-day Room cache first
        val cached = runCatching { repository.getValidBenchmark(roleKey) }.getOrNull()
        if (cached != null) {
            val context = buildString {
                appendLine("Cached benchmark for \"$roleTitle\" (7-day cache):")
                if (cached.mustHaveJson.isNotBlank() && cached.mustHaveJson != "[]") {
                    appendLine("Must-have skills: ${cached.mustHaveJson}")
                }
                if (cached.preferredJson.isNotBlank() && cached.preferredJson != "[]") {
                    appendLine("Preferred skills: ${cached.preferredJson}")
                }
                if (cached.verbPhrasesJson.isNotBlank() && cached.verbPhrasesJson != "[]") {
                    appendLine("Verb+skill phrases: ${cached.verbPhrasesJson}")
                }
            }.trim()

            return@withContext BenchmarkResult(
                contextText = context,
                sourceUrls = parseSimpleJsonList(cached.sourceUrlsJson),
                fromCache = true
            )
        }

        // 2. If Serper key is configured, fetch 2-3 similar live postings
        val serperKey = keyVault.serperApiKey.trim()
        if (serperKey.isNotBlank()) {
            val postings = runCatching {
                serperClient.searchBenchmarkPostings(serperKey, roleTitle, num = 3)
            }.getOrDefault(emptyList())

            if (postings.isNotEmpty()) {
                val combinedText = (postings + targetJd).joinToString("\n")
                val mustHave = extractMatchingTerms(combinedText, CORE_TECH_TERMS)
                val preferred = extractMatchingTerms(combinedText, PREFERRED_TECH_TERMS)
                val verbPhrases = extractVerbPhrases(combinedText)
                val sourceUrls = postings.mapNotNull { extractFirstUrl(it) }.distinct().take(3)

                runCatching {
                    repository.saveBenchmark(
                        KeywordBenchmarkCacheEntity(
                            roleKey = roleKey,
                            roleTitle = roleTitle,
                            mustHaveJson = JSONArray(mustHave).toString(),
                            preferredJson = JSONArray(preferred).toString(),
                            verbPhrasesJson = JSONArray(verbPhrases).toString(),
                            sourceUrlsJson = JSONArray(sourceUrls).toString(),
                            cachedAt = System.currentTimeMillis()
                        )
                    )
                }

                val context = buildString {
                    appendLine("Live benchmark from ${postings.size} similar postings for \"$roleTitle\":")
                    postings.forEachIndexed { idx, line ->
                        appendLine("${idx + 1}. ${line.take(400)}")
                    }
                    if (mustHave.isNotEmpty()) appendLine("Frequent core skills: ${mustHave.joinToString(", ")}")
                    if (preferred.isNotEmpty()) appendLine("Preferred skills: ${preferred.joinToString(", ")}")
                    if (verbPhrases.isNotEmpty()) appendLine("Responsibility phrases: ${verbPhrases.joinToString(", ")}")
                }.trim()

                return@withContext BenchmarkResult(
                    contextText = context,
                    sourceUrls = sourceUrls,
                    fromCache = false
                )
            }
        }

        // 3. Clean fallback: extract strictly from target JD without crashing
        val mustHave = extractMatchingTerms(targetJd, CORE_TECH_TERMS)
        val preferred = extractMatchingTerms(targetJd, PREFERRED_TECH_TERMS)
        val verbPhrases = extractVerbPhrases(targetJd)
        val fallbackContext = buildString {
            appendLine("Fallback benchmark extracted strictly from target JD (no live Serper search):")
            if (mustHave.isNotEmpty()) appendLine("Detected core skills: ${mustHave.joinToString(", ")}")
            if (preferred.isNotEmpty()) appendLine("Detected preferred skills: ${preferred.joinToString(", ")}")
            if (verbPhrases.isNotEmpty()) appendLine("Detected responsibility phrases: ${verbPhrases.joinToString(", ")}")
        }.trim()

        BenchmarkResult(
            contextText = fallbackContext,
            sourceUrls = emptyList(),
            fromCache = false
        )
    }

    private fun extractMatchingTerms(text: String, dictionary: List<String>): List<String> {
        val lower = text.lowercase()
        return dictionary.filter { term ->
            val escaped = Regex.escape(term.lowercase())
            Regex("(?<![a-z0-9])$escaped(?![a-z0-9])").containsMatchIn(lower)
        }.distinct().take(18)
    }

    private fun extractVerbPhrases(text: String): List<String> {
        val matches = VERB_PHRASE_REGEX.findAll(text)
            .map { it.value.trim().replace(Regex("\\s+"), " ") }
            .distinct()
            .take(12)
            .toList()
        return matches
    }

    private fun extractFirstUrl(text: String): String? =
        URL_REGEX.find(text)?.value?.trimEnd('.', ',', ')', ';')

    private fun parseSimpleJsonList(raw: String): List<String> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return Regex("\"([^\"]+)\"")
            .findAll(raw)
            .map { it.groupValues[1] }
            .toList()
    }

    companion object {
        private val URL_REGEX = Regex("https?://\\S+")
        private val VERB_PHRASE_REGEX = Regex(
            "\\b(build|design|develop|implement|optimize|deploy|maintain|automate|integrate|evaluate|train|fine-tune|debug|test|ship)\\s+[a-zA-Z0-9/+\\-.]+(?:\\s+[a-zA-Z0-9/+\\-.]+){0,2}",
            RegexOption.IGNORE_CASE
        )

        private val CORE_TECH_TERMS = listOf(
            "Kotlin", "Java", "Python", "TypeScript", "JavaScript", "C++", "Go", "Rust", "SQL",
            "Android", "Jetpack Compose", "Coroutines", "Room", "Retrofit", "OkHttp", "MVVM", "Clean Architecture",
            "React", "Next.js", "Node.js", "Express", "FastAPI", "Django", "Flask", "Spring Boot",
            "PostgreSQL", "MySQL", "MongoDB", "Redis", "Firebase", "REST APIs", "GraphQL",
            "PyTorch", "TensorFlow", "scikit-learn", "LLM", "RAG", "LangChain", "NLP", "Computer Vision",
            "Git", "GitHub", "Docker", "Kubernetes", "CI/CD", "GitHub Actions", "Linux", "Unit Testing", "JUnit", "pytest"
        )

        private val PREFERRED_TECH_TERMS = listOf(
            "AWS", "GCP", "Azure", "Terraform", "Kafka", "Spark", "Airflow", "ETL",
            "gRPC", "WebSockets", "Play Store", "Material 3", "Hilt", "Dagger", "Ktor",
            "OpenTelemetry", "Prometheus", "Grafana", "MLflow", "Weights & Biases", "ONNX", "vLLM"
        )
    }
}
