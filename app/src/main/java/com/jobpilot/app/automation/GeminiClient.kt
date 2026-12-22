package com.jobpilot.app.automation

import android.content.Context
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.GeminiEvaluationResult
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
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

/**
 * Single-call Gemini client using BYO API key from [SecureKeyVault].
 * Default model: `gemini-3.5-flash-lite` (switchable via [activeModel] / [setModel]).
 * Loads `assets/resume-tailor-skill.md` lazily and caches it as `system_instruction`.
 */
class GeminiClient(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val keyVault: SecureKeyVault
) {
    @Volatile
    var activeModel: String = DEFAULT_MODEL
        private set

    fun setModel(model: String) {
        val cleaned = model.trim()
        if (cleaned.isNotBlank()) {
            activeModel = cleaned
        }
    }

    @Volatile
    private var cachedSkillInstruction: String? = null

    private fun getSkillInstruction(): String {
        cachedSkillInstruction?.let { return it }
        return synchronized(this) {
            cachedSkillInstruction ?: runCatching {
                context.assets.open(SKILL_ASSET_PATH).bufferedReader().use { it.readText() }
            }.getOrDefault(FALLBACK_SYSTEM_INSTRUCTION).also {
                cachedSkillInstruction = it
            }
        }
    }

    private fun requireApiKey(): Result<String> {
        val key = keyVault.geminiApiKey.trim()
        return if (key.isBlank()) {
            Result.failure(
                IllegalStateException(
                    "Gemini API key is not configured. Open Profile -> BYO Engine -> Gemini API Key to add your key."
                )
            )
        } else {
            Result.success(key)
        }
    }

    /**
     * Combines JD scoring, Role-Mode selection, Red Flag detection, keyword benchmarking,
     * tailored 1-page Resume JSON, anti-slop change log, and cold email / referral draft
     * into ONE single structured Gemini call per qualifying job.
     */
    suspend fun evaluateAndTailorJob(
        job: JobEntity,
        masterResume: ResumeProfileData,
        benchmarkContext: String
    ): Result<GeminiEvaluationResult> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        val masterJson = json.encodeToString(masterResume)

        val prompt = buildString {
            appendLine("Evaluate this job against the candidate's Master Resume and return ONE strict JSON object.")
            appendLine("Follow every guardrail in system_instruction: strict honesty trace (ZERO invented numbers/skills/titles), every listed skill must appear in at least one project or experience bullet, 3-part Anti-Slop Audit (no cliches, no repeated leading verbs, no participial tails, no em dashes), and Indian resume format conventions.")
            appendLine()
            appendLine("=== TARGET JOB ===")
            appendLine("Title: ${job.title}")
            appendLine("Company: ${job.company}")
            appendLine("Location: ${job.location}")
            appendLine("Source: ${job.source}")
            appendLine("URL: ${job.url}")
            if (job.contactEmail.isNotBlank()) appendLine("Known Contact Email: ${job.contactEmail}")
            if (job.contactName.isNotBlank()) appendLine("Known Contact Name: ${job.contactName}")
            appendLine("Description:")
            appendLine(job.description.take(MAX_JD_CHARS))
            appendLine()
            appendLine("=== BENCHMARK KEYWORD CONTEXT ===")
            appendLine(benchmarkContext.ifBlank { "No external benchmark available; extract directly from target JD." }.take(MAX_BENCHMARK_CHARS))
            appendLine()
            appendLine("=== CANDIDATE MASTER RESUME (JSON) ===")
            appendLine(masterJson.take(MAX_RESUME_CHARS))
            appendLine()
            appendLine("=== REQUIRED JSON OUTPUT SCHEMA ===")
            appendLine(EVALUATION_JSON_SCHEMA)
            appendLine()
            appendLine("Rules:")
            appendLine("- matchScore: integer 0..100 honest fit score.")
            appendLine("- roleMode: exactly one of \"INTERN_FRESHER\", \"FULL_TIME\", \"AI_ML\".")
            appendLine("- redFlags: list any unpaid work, training bond, fee/deposit, commission-only, or suspicious terms found in the JD (empty array if none).")
            appendLine("- tailoredResume.skillLines: categorized plain-text lines (\"Languages\", \"Frameworks & Libraries\", \"Tools & Infrastructure\", \"AI & Data\"). Omit empty categories. Every skill MUST be evidenced in tailoredResume.projects or tailoredResume.experiences.")
            appendLine("- tailoredResume.projects: 2-3 highest-scoring projects, each with 2-3 verifiable bullets.")
            appendLine("- emailSubject/emailBody: genuinely human-written, first-person developer cold email (100-170 words) directly elaborating on the candidate's real matching projects, stack, and implementation details from Master Resume. Sound like a real engineer reaching out, NOT a bot. ZERO AI cliches (never write \"I am thrilled\", \"I am excited to apply\", \"leverage my skills\", \"dynamic environment\", \"delve\", \"passionate\", \"synergy\", \"fast-paced\", or em dashes).")
            appendLine("- referralDraftSubject/referralDraftBody: short, conversational, genuinely human first-person referral note referencing 1-2 real matching projects from Master Resume (never auto-sent; user must approve). ZERO AI cliches or em dashes.")
            appendLine("- Return raw JSON only. No markdown fences or prose outside the JSON object.")
        }

        val responseText = executeGenerateContent(
            apiKey = apiKey,
            systemInstruction = getSkillInstruction(),
            userPrompt = prompt,
            jsonMode = true,
            temperature = 0.2
        ).getOrElse { return@withContext Result.failure(it) }

        decodeJsonPayload<GeminiEvaluationResult>(responseText)
    }

    /**
     * Parses raw text extracted from the user's Master Resume PDF ONCE into structured JSON.
     * Result is cached in Room DB (`resume_profile`) to avoid repeated LLM token spend.
     */
    suspend fun parseMasterResumeText(rawText: String): Result<ResumeProfileData> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }

        val prompt = buildString {
            appendLine("Parse the following Master Resume text into a strict JSON object preserving EVERY factual detail verbatim (do NOT invent or inflate metrics, dates, skills, or links).")
            appendLine()
            appendLine("=== RAW RESUME TEXT ===")
            appendLine(rawText.take(MAX_RESUME_CHARS))
            appendLine()
            appendLine("=== REQUIRED JSON SCHEMA ===")
            appendLine(MASTER_RESUME_JSON_SCHEMA)
            appendLine()
            appendLine("Return raw JSON only. Omit nothing factual; use empty strings/arrays when absent.")
        }

        val responseText = executeGenerateContent(
            apiKey = apiKey,
            systemInstruction = "You are a precise resume parser. Extract structured facts verbatim with zero hallucination.",
            userPrompt = prompt,
            jsonMode = true,
            temperature = 0.1
        ).getOrElse { return@withContext Result.failure(it) }

        decodeJsonPayload<ResumeProfileData>(responseText)
    }

    /**
     * Lightweight assistant reply for the Home chat composer using BYO Gemini key.
     */
    suspend fun chatWithAssistant(
        userMessage: String,
        contextSummary: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }

        val prompt = buildString {
            if (contextSummary.isNotBlank()) {
                appendLine("Current JobPilot workspace context:")
                appendLine(contextSummary.take(2000))
                appendLine()
            }
            appendLine("User message:")
            appendLine(userMessage.trim())
        }

        executeGenerateContent(
            apiKey = apiKey,
            systemInstruction = "You are JobPilot, a concise, practical, anti-slop job-search assistant inside an Android app. Give direct, actionable advice grounded in the user's real workspace context. Never invent jobs, stats, or credentials.",
            userPrompt = prompt,
            jsonMode = false,
            temperature = 0.35
        )
    }

    /**
     * Optional AI boost for filling unknown Smart Apply WebView form fields truthfully.
     */
    suspend fun buildAutofillValues(
        fieldsSummary: String,
        masterResume: ResumeProfileData,
        job: JobEntity?
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        val masterJson = json.encodeToString(masterResume)

        val prompt = buildString {
            appendLine("Return a JSON object mapping each form field identifier/label EXACTLY as provided to a concise, truthful value derived strictly from the candidate's Master Resume.")
            appendLine("If a field asks for unknown personal info (e.g. DOB, salary expectation, SSN, password, CAPTCHA, demographic data), OMIT that key rather than guessing.")
            appendLine()
            appendLine("=== FORM FIELDS ===")
            appendLine(fieldsSummary.take(4000))
            if (job != null) {
                appendLine()
                appendLine("=== TARGET JOB ===")
                appendLine("Title: ${job.title} | Company: ${job.company} | Location: ${job.location}")
            }
            appendLine()
            appendLine("=== CANDIDATE MASTER RESUME ===")
            appendLine(masterJson.take(MAX_RESUME_CHARS))
            appendLine()
            appendLine("Return a flat JSON object of { \"fieldKey\": \"value\" } only.")
        }

        val responseText = executeGenerateContent(
            apiKey = apiKey,
            systemInstruction = "You are a truthful job application form-fill assistant. Never fabricate facts, legal declarations, or sensitive personal identifiers.",
            userPrompt = prompt,
            jsonMode = true,
            temperature = 0.1
        ).getOrElse { return@withContext Result.failure(it) }

        runCatching {
            val cleaned = stripCodeFences(responseText)
            val obj = json.parseToJsonElement(cleaned).jsonObject
            obj.entries.mapNotNull { (k, v) ->
                val str = v.jsonPrimitive.contentOrNull?.trim()
                if (!str.isNullOrBlank()) k to str else null
            }.toMap()
        }.recoverCatching { err ->
            throw IOException("Could not parse autofill response from Gemini: ${err.message}", err)
        }
    }

    /**
     * Sends a tiny JSON ping to the currently selected [activeModel] and reports latency or error.
     */
    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        val model = activeModel
        val startMs = System.currentTimeMillis()
        executeGenerateContent(
            apiKey = apiKey,
            systemInstruction = "Respond strictly with JSON.",
            userPrompt = "Return {\"status\":\"ok\"}.",
            jsonMode = true,
            temperature = 0.0
        ).map {
            val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            "Connected to $model (${elapsedMs}ms)"
        }
    }

    private fun executeGenerateContent(
        apiKey: String,
        systemInstruction: String,
        userPrompt: String,
        jsonMode: Boolean,
        temperature: Double
    ): Result<String> {
        val model = activeModel.ifBlank { DEFAULT_MODEL }
        val url = "$GEMINI_BASE_URL/models/$model:generateContent?key=$apiKey"
        val requestBodyJson = buildJsonObject {
            put("system_instruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemInstruction) })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", userPrompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", temperature)
                if (jsonMode) {
                    put("responseMimeType", "application/json")
                }
            })
        }

        val request = Request.Builder()
            .url(url)
            .post(requestBodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMessage = extractApiError(rawBody)
                    val friendly = when (response.code) {
                        400 -> "Gemini request error (400): $apiMessage"
                        401, 403 -> "Gemini API key rejected (${response.code}). Check your key in Profile -> BYO Engine."
                        429 -> "Gemini API quota exceeded (429). Please wait or check your billing/quota."
                        in 500..599 -> "Gemini service temporarily unavailable (${response.code}). Try again shortly."
                        else -> "Gemini HTTP ${response.code}: $apiMessage"
                    }
                    return Result.failure(IOException(friendly))
                }

                val root = json.parseToJsonElement(rawBody).jsonObject
                val candidates = root["candidates"]?.jsonArray
                if (candidates.isNullOrEmpty()) {
                    val blockReason = root["promptFeedback"]?.jsonObject
                        ?.get("blockReason")?.jsonPrimitive?.contentOrNull
                    return Result.failure(
                        IOException(
                            if (!blockReason.isNullOrBlank()) {
                                "Gemini returned no response (blocked: $blockReason)."
                            } else {
                                "Gemini returned an empty response."
                            }
                        )
                    )
                }

                val parts = candidates.first().jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray
                val text = parts
                    ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                    ?.joinToString("\n")
                    ?.trim()
                    .orEmpty()

                if (text.isBlank()) {
                    Result.failure(IOException("Gemini response did not contain text output."))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: IOException) {
            Result.failure(IOException("Network error calling Gemini: ${e.message ?: "check connection"}", e))
        } catch (e: Exception) {
            Result.failure(IOException("Unexpected Gemini error: ${e.message ?: e::class.java.simpleName}", e))
        }
    }

    private fun extractApiError(rawBody: String): String {
        return runCatching {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: rawBody.take(240)
        }.getOrElse { rawBody.take(240).ifBlank { "Unknown error" } }
    }

    private inline fun <reified T> decodeJsonPayload(rawText: String): Result<T> {
        val cleaned = stripCodeFences(rawText)
        return runCatching {
            json.decodeFromString<T>(cleaned)
        }.recoverCatching { err ->
            // Attempt to extract first {...} block in case the model wrapped output in text
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) {
                json.decodeFromString<T>(cleaned.substring(start, end + 1))
            } else {
                throw IOException("Failed to parse Gemini JSON output: ${err.message}", err)
            }
        }
    }

    private fun stripCodeFences(text: String): String {
        var result = text.trim()
        if (result.startsWith("```json", ignoreCase = true)) {
            result = result.removePrefix("```json").removePrefix("```JSON")
        } else if (result.startsWith("```")) {
            result = result.removePrefix("```")
        }
        if (result.endsWith("```")) {
            result = result.removeSuffix("```")
        }
        return result.trim()
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        val SUPPORTED_MODELS: List<String> = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash"
        )
        private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val SKILL_ASSET_PATH = "resume-tailor-skill.md"
        private const val MAX_JD_CHARS = 12_000
        private const val MAX_BENCHMARK_CHARS = 5_000
        private const val MAX_RESUME_CHARS = 16_000
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private const val FALLBACK_SYSTEM_INSTRUCTION =
            "You are Resume Tailor. Produce ATS-safe, strictly honest, anti-slop 1-page tailored resume JSON. Never invent metrics, skills, or experience."

        private const val EVALUATION_JSON_SCHEMA = """
{
  "matchScore": 0,
  "matchRationale": "concise honest explanation",
  "roleMode": "INTERN_FRESHER",
  "isRemote": false,
  "isNcr": false,
  "redFlags": ["..."],
  "keywordAnalysis": {
    "mustHaveMatched": ["..."],
    "preferredMatched": ["..."],
    "verbPhrasesMatched": ["..."],
    "genuineGaps": ["..."],
    "benchmarkSources": ["..."]
  },
  "tailoredResume": {
    "fullName": "",
    "contactLine": "Location | Email | Phone | LinkedIn | GitHub",
    "email": "",
    "phone": "",
    "location": "",
    "linkedIn": "",
    "github": "",
    "portfolio": "",
    "roleMode": "INTERN_FRESHER",
    "summary": "",
    "education": [{ "institution": "", "degree": "", "location": "", "dateRange": "", "gpa": "", "highlights": ["..."] }],
    "experiences": [{ "role": "", "company": "", "location": "", "dateRange": "", "bullets": ["..."] }],
    "projects": [{ "title": "", "techStack": "", "link": "", "bullets": ["..."] }],
    "skillLines": [{ "category": "Languages", "skills": "Kotlin, Python, SQL" }],
    "certifications": [{ "name": "", "issuer": "", "date": "", "credentialUrl": "" }],
    "antiSlopNotes": ["..."]
  },
  "changeLog": ["..."],
  "emailSubject": "",
  "emailBody": "",
  "emailTo": "",
  "contactName": "",
  "referralDraftSubject": "",
  "referralDraftBody": ""
}"""

        private const val MASTER_RESUME_JSON_SCHEMA = """
{
  "fullName": "",
  "email": "",
  "phone": "",
  "location": "",
  "linkedIn": "",
  "github": "",
  "portfolio": "",
  "summary": "",
  "education": [{ "institution": "", "degree": "", "location": "", "dateRange": "", "gpa": "", "highlights": ["..."] }],
  "experiences": [{ "role": "", "company": "", "location": "", "dateRange": "", "bullets": ["..."] }],
  "projects": [{ "title": "", "techStack": "", "link": "", "dateRange": "", "bullets": ["..."] }],
  "skills": [{ "category": "Languages", "skills": "Kotlin, Python, SQL" }],
  "certifications": [{ "name": "", "issuer": "", "date": "", "credentialUrl": "" }]
}"""
    }
}
