package com.jobpilot.app.automation

import android.content.Context
import com.jobpilot.app.automation.ai.AiRateLimiter
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.AiProviderType
import com.jobpilot.app.data.model.GeminiEvaluationResult
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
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
import java.net.SocketTimeoutException
import java.util.Locale

/**
 * NVIDIA NIM OpenAI-compatible client (`https://integrate.api.nvidia.com/v1`).
 * Default model: `nvidia/llama-3.3-nemotron-super-49b-v1.5`.
 */
class NvidiaNimClient(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val keyVault: SecureKeyVault,
    private val rateLimiter: AiRateLimiter = AiRateLimiter.shared
) : AiProvider {

    override val type: AiProviderType = AiProviderType.NVIDIA_NIM

    @Volatile
    override var activeModel: String = DEFAULT_MODEL
        private set

    override fun setModel(model: String) {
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
        val key = keyVault.nvidiaApiKey.trim()
        return if (key.isBlank()) {
            Result.failure(
                IllegalStateException(
                    "NVIDIA API key is not configured. Open Profile -> BYO Engine -> NVIDIA API Key to add your key."
                )
            )
        } else {
            Result.success(key)
        }
    }

    override suspend fun fetchAvailableModels(): Result<List<AiModelInfo>> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        rateLimiter.acquireIfNeeded()
        val request = Request.Builder()
            .url("$BASE_URL/models")
            .addHeader("Authorization", "Bearer $apiKey")
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = extractApiError(rawBody)
                    return@withContext Result.failure(
                        IOException("NVIDIA NIM /models failed (HTTP ${response.code}): $msg")
                    )
                }
                Result.success(parseModelsResponse(rawBody))
            }
        } catch (e: IOException) {
            Result.failure(IOException("Network error fetching NVIDIA models: ${e.message ?: "check connection"}", e))
        } catch (e: Exception) {
            Result.failure(IOException("Unexpected NVIDIA models error: ${e.message}", e))
        }
    }

    override suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        generateJsonCompletion(
            systemPrompt = "Respond strictly with JSON.",
            userPrompt = "Return {\"status\":\"ok\"}.",
            temperature = 0.0
        ).map {
            val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            "Connected to $activeModel (${elapsedMs}ms)"
        }
    }

    override suspend fun evaluateAndTailorJob(
        job: JobEntity,
        masterResume: ResumeProfileData,
        benchmarkContext: String,
        masterResumeRawText: String
    ): Result<GeminiEvaluationResult> = withContext(Dispatchers.IO) {
        val realName = EmailDraftBuilder.resolveRealName(masterResume, "", keyVault.gmailAccountEmail)
        val realEmail = masterResume.email.trim().ifBlank { keyVault.gmailAccountEmail.trim() }
        val masterJson = json.encodeToString(masterResume)

        val prompt = buildString {
            appendLine("Evaluate this job against the candidate's Master Resume and return ONE strict JSON object.")
            appendLine("CRITICAL IDENTITY RULE: You MUST write strictly as \"$realName\"${if (realEmail.isNotBlank()) " (\"$realEmail\")" else ""}. NEVER invent, substitute, or hallucinate any other person's name or email.")
            appendLine("CRITICAL EMAIL PROVENANCE RULE: Only set emailTo if a real email address appears verbatim in the job description or known contact email. Otherwise leave emailTo = \"\".")
            appendLine("Follow every guardrail in system_instruction: strict honesty trace, every listed skill must appear in at least one project or experience bullet, 3-part Anti-Slop Audit (no cliches, no em dashes), and preserve ALL relevant technical projects (up to 4) and exact titles/links/companies.")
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
            appendLine(benchmarkContext.ifBlank { "Extract directly from target JD." }.take(MAX_BENCHMARK_CHARS))
            appendLine()
            appendLine("=== CANDIDATE MASTER RESUME (JSON) ===")
            appendLine(masterJson.take(MAX_RESUME_CHARS))
            if (masterResumeRawText.isNotBlank() && (masterResume.projects.isEmpty() || masterResume.skills.isEmpty())) {
                appendLine()
                appendLine("=== MASTER RESUME RAW TEXT (SOURCE OF TRUTH) ===")
                appendLine(masterResumeRawText.take(6000))
            }
            appendLine()
            appendLine("=== REQUIRED JSON OUTPUT SCHEMA ===")
            appendLine(EVALUATION_JSON_SCHEMA)
            appendLine()
            appendLine("Return raw JSON only. No markdown fences or prose outside the JSON object.")
        }

        // Disable extended thinking tokens so structured tailoring JSON returns in ~2-4s (never timing out at 30s).
        val responseText = executeChatCompletion(
            systemPrompt = getSkillInstruction(),
            userPrompt = prompt,
            jsonMode = true,
            temperature = 0.2,
            maxTokens = 4096,
            enableThinking = false
        ).getOrElse { return@withContext Result.failure(it) }

        val decoded = decodeJsonPayload<GeminiEvaluationResult>(responseText)
            .getOrElse { return@withContext Result.failure(it) }

        // Enforce strict email provenance: clear emailTo if not verbatim in JD/job contact
        val emailCandidate = decoded.emailTo.trim()
        val emailVerified = emailCandidate.isNotBlank() && (
            emailCandidate.equals(job.contactEmail.trim(), ignoreCase = true) ||
                job.description.contains(emailCandidate, ignoreCase = true)
            )
        Result.success(
            decoded.copy(
                emailTo = if (emailVerified) emailCandidate else job.contactEmail.trim()
            )
        )
    }

    override suspend fun parseMasterResumeText(rawText: String): Result<ResumeProfileData> =
        withContext(Dispatchers.IO) {
            val prompt = buildString {
                appendLine("Parse the following Master Resume text into a strict JSON object preserving EVERY factual detail verbatim (ZERO hallucination).")
                appendLine()
                appendLine("=== RAW RESUME TEXT ===")
                appendLine(rawText.take(MAX_RESUME_CHARS))
                appendLine()
                appendLine("=== REQUIRED JSON SCHEMA ===")
                appendLine(MASTER_RESUME_JSON_SCHEMA)
                appendLine()
                appendLine("Return raw JSON only.")
            }
            val responseText = generateJsonCompletion(
                systemPrompt = "You are a precise resume parser. Extract structured facts verbatim with zero hallucination.",
                userPrompt = prompt,
                temperature = 0.1
            ).getOrElse { return@withContext Result.failure(it) }

            decodeJsonPayload<ResumeProfileData>(responseText)
        }

    override suspend fun chatWithAssistant(userMessage: String, contextSummary: String): Result<String> =
        withContext(Dispatchers.IO) {
            val prompt = buildString {
                if (contextSummary.isNotBlank()) {
                    appendLine("Current JobPilot workspace context:")
                    appendLine(contextSummary.take(2500))
                    appendLine()
                }
                appendLine("User message:")
                appendLine(userMessage.trim())
            }
            executeChatCompletion(
                systemPrompt = "You are JobPilot, a sharp, data-aware job-hunt copilot inside an Android app. Reference the user's EXACT jobs, companies, match scores, validity badges, saved count, and Master Resume skills/gaps from the provided workspace context. Never invent jobs, stats, or credentials.",
                userPrompt = prompt,
                jsonMode = false,
                temperature = 0.3
            )
        }

    override suspend fun buildAutofillValues(
        fieldsSummary: String,
        masterResume: ResumeProfileData,
        job: JobEntity?
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        val masterJson = json.encodeToString(masterResume)
        val prompt = buildString {
            appendLine("Return a flat JSON object mapping each form field identifier/label EXACTLY as provided to a concise, truthful value derived strictly from the candidate's Master Resume.")
            appendLine("Omit fields asking for unknown sensitive identifiers (SSN, password, CAPTCHA, demographic data).")
            appendLine()
            appendLine("=== FORM FIELDS ===")
            appendLine(fieldsSummary.take(4500))
            if (job != null) {
                appendLine()
                appendLine("=== TARGET JOB ===")
                appendLine("Title: ${job.title} | Company: ${job.company} | Location: ${job.location}")
            }
            appendLine()
            appendLine("=== CANDIDATE MASTER RESUME ===")
            appendLine(masterJson.take(MAX_RESUME_CHARS))
            appendLine()
            appendLine("Return raw JSON object { \"fieldKey\": \"value\" } only.")
        }

        val responseText = generateJsonCompletion(
            systemPrompt = "You are a truthful job application form-fill assistant. Never fabricate facts or credentials.",
            userPrompt = prompt,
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
            throw IOException("Could not parse autofill response from NVIDIA NIM: ${err.message}", err)
        }
    }

    override suspend fun generateJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double
    ): Result<String> = generateJsonCompletion(
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        temperature = temperature,
        maxTokens = null
    )

    /**
     * Generates a JSON completion with an optional per-call [maxTokens] override.
     */
    suspend fun generateJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double,
        maxTokens: Int?
    ): Result<String> = withContext(Dispatchers.IO) {
        executeChatCompletion(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            jsonMode = true,
            temperature = temperature,
            maxTokens = maxTokens
        )
    }

    /**
     * Generates a JSON completion using a task-scoped [AiTaskProfile].
     */
    suspend fun generateJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        profile: AiTaskProfile
    ): Result<String> = withContext(Dispatchers.IO) {
        executeChatCompletion(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            jsonMode = true,
            temperature = profile.temperature,
            maxTokens = profile.maxTokens,
            enableThinking = profile.enableThinking
        )
    }

    private suspend fun executeChatCompletion(
        systemPrompt: String,
        userPrompt: String,
        jsonMode: Boolean,
        temperature: Double,
        maxTokens: Int? = null,
        enableThinking: Boolean = true
    ): Result<String> {
        val apiKey = requireApiKey().getOrElse { return Result.failure(it) }
        val model = activeModel.ifBlank { DEFAULT_MODEL }
        var resolvedMaxTokens = (maxTokens ?: DEFAULT_MAX_TOKENS).coerceIn(MIN_MAX_TOKENS, MAX_MAX_TOKENS)
        var sendThinkingFlag = !enableThinking
        var retriedEmptyContent = false
        var useJsonObjectFormat = jsonMode
        var lastError: Throwable? = null

        for (attempt in 0..2) {
            if (attempt == 0) {
                rateLimiter.acquireIfNeeded()
            }

            val bodyJson = buildChatRequestJson(
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                temperature = temperature,
                maxTokens = resolvedMaxTokens,
                useJsonObjectFormat = useJsonObjectFormat,
                disableThinking = sendThinkingFlag
            )

            val request = Request.Builder()
                .url("$BASE_URL/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiMessage = extractApiError(rawBody)
                        // Strip chat_template_kwargs gracefully if a NIM model rejects it with 400
                        if (response.code == 400 && sendThinkingFlag &&
                            (apiMessage.contains("chat_template_kwargs", ignoreCase = true) ||
                                apiMessage.contains("enable_thinking", ignoreCase = true))
                        ) {
                            sendThinkingFlag = false
                            continue
                        }
                        // Graceful retry without response_format if a specific NIM model rejects it with 400
                        if (response.code == 400 && useJsonObjectFormat &&
                            (apiMessage.contains("response_format", ignoreCase = true) ||
                                apiMessage.contains("json_object", ignoreCase = true))
                        ) {
                            useJsonObjectFormat = false
                            continue
                        }
                        if (response.code in RETRYABLE_HTTP_CODES && attempt < 2) {
                            lastError = IOException("NVIDIA NIM HTTP ${response.code}: $apiMessage")
                            val retryAfterHeader = if (response.code == 429) response.header("Retry-After") else null
                            delay(rateLimiter.computeBackoffMs(attempt, retryAfterHeader))
                            continue
                        }
                        val friendly = when (response.code) {
                            401, 403 -> "NVIDIA API key rejected (${response.code}). Check your key in Profile -> BYO Engine."
                            404 -> "NVIDIA model '$model' not found (404): $apiMessage"
                            429 -> "NVIDIA NIM rate limit exceeded (429) on $model."
                            else -> "NVIDIA NIM HTTP ${response.code}: $apiMessage"
                        }
                        return Result.failure(IOException(friendly))
                    }

                    val finishReason = runCatching {
                        val root = json.parseToJsonElement(rawBody).jsonObject
                        root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("finish_reason")
                            ?.jsonPrimitive?.contentOrNull.orEmpty()
                    }.getOrDefault("")
                    if (finishReason.equals("length", ignoreCase = true) && !retriedEmptyContent) {
                        retriedEmptyContent = true
                        sendThinkingFlag = true
                        resolvedMaxTokens = (resolvedMaxTokens * 2).coerceIn(DEFAULT_MAX_TOKENS, MAX_MAX_TOKENS)
                        continue
                    }

                    val content = extractMessageText(rawBody)
                    if (content.isNotBlank()) {
                        return Result.success(content)
                    }
                    // Nemotron reasoning models may return content=null if thinking exhausted max_tokens.
                    if (!retriedEmptyContent) {
                        retriedEmptyContent = true
                        sendThinkingFlag = true
                        resolvedMaxTokens = maxOf(resolvedMaxTokens, DEFAULT_MAX_TOKENS)
                        continue
                    }
                    return Result.failure(IOException("NVIDIA NIM response did not contain text content."))
                }
            } catch (e: SocketTimeoutException) {
                lastError = IOException("NVIDIA NIM timed out on $model.", e)
                if (attempt < 2) {
                    delay(rateLimiter.computeBackoffMs(attempt))
                    continue
                }
            } catch (e: IOException) {
                return Result.failure(IOException("Network error calling NVIDIA NIM: ${e.message ?: "check connection"}", e))
            } catch (e: Exception) {
                return Result.failure(IOException("Unexpected NVIDIA NIM error: ${e.message}", e))
            }
        }
        return Result.failure(lastError ?: IOException("NVIDIA NIM request failed."))
    }

    private fun extractApiError(rawBody: String): String = runCatching {
        val obj = json.parseToJsonElement(rawBody).jsonObject
        obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
            ?: obj["detail"]?.jsonPrimitive?.contentOrNull
            ?: rawBody.take(240)
    }.getOrElse { rawBody.take(240).ifBlank { "Unknown error" } }

    private inline fun <reified T> decodeJsonPayload(rawText: String): Result<T> {
        val cleaned = stripCodeFences(rawText)
        return runCatching {
            json.decodeFromString<T>(cleaned)
        }.recoverCatching { err ->
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) {
                json.decodeFromString<T>(cleaned.substring(start, end + 1))
            } else {
                throw IOException("Failed to parse NVIDIA NIM JSON output: ${err.message}", err)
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
        const val BASE_URL = "https://integrate.api.nvidia.com/v1"
        const val DEFAULT_MODEL = "nvidia/nemotron-3.5-super-vl-120b-a12b"
        const val BACKUP_MODEL = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning"
        const val FALLBACK_MODEL = "nvidia/nemotron-3.5-lightning-30b-a3b"

        val PINNED_MODELS: List<AiModelInfo> = listOf(
            AiModelInfo(
                id = DEFAULT_MODEL,
                displayName = "nemotron-3.5-super-vl-120b-a12b (Default)",
                description = "Fastest & Best — Pinned",
                provider = AiProviderType.NVIDIA_NIM.label,
                isRecommended = true
            ),
            AiModelInfo(
                id = BACKUP_MODEL,
                displayName = "nemotron-3-nano-omni-30b-a3b-reasoning",
                description = "Fast Backup — Pinned",
                provider = AiProviderType.NVIDIA_NIM.label,
                isRecommended = true
            ),
            AiModelInfo(
                id = FALLBACK_MODEL,
                displayName = "nemotron-3.5-lightning-30b-a3b",
                description = "Fallback — Pinned",
                provider = AiProviderType.NVIDIA_NIM.label,
                isRecommended = true
            )
        )

        private val DEPRIORITIZED_MODELS = setOf(
            "nemotron-3-ultra-550b-a55b",
            "kimi-k3.1-pro"
        )

        /**
         * Pure JVM-testable OpenAI-compatible chat request JSON builder.
         * Sends `chat_template_kwargs: { enable_thinking: false }` when [disableThinking] is true.
         */
        fun buildChatRequestJson(
            model: String,
            systemPrompt: String,
            userPrompt: String,
            temperature: Double,
            maxTokens: Int,
            useJsonObjectFormat: Boolean,
            disableThinking: Boolean
        ): String = buildJsonObject {
            put("model", model)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            if (disableThinking) {
                put("chat_template_kwargs", buildJsonObject {
                    put("enable_thinking", false)
                })
            }
            if (useJsonObjectFormat) {
                put("response_format", buildJsonObject {
                    put("type", "json_object")
                })
            }
        }.toString()

        /**
         * Pure JVM-testable resilient response extractor.
         * Reads `message.content` first; if null/blank (e.g., reasoning models that emitted
         * everything in `message.reasoning_content`), extracts a valid JSON or text payload
         * from `message.reasoning_content` if present.
         */
        fun extractMessageText(rawBody: String): String {
            if (rawBody.isBlank()) return ""
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            val root = runCatching { parser.parseToJsonElement(rawBody).jsonObject }.getOrNull() ?: return ""
            val message = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
                ?: return ""
            val content = message["content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (content.isNotBlank()) return content
            val reasoning = message["reasoning_content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (reasoning.isBlank()) return ""
            // Prefer an embedded JSON object if one exists inside reasoning_content
            val start = reasoning.indexOf('{')
            val end = reasoning.lastIndexOf('}')
            if (start >= 0 && end > start) {
                val slice = reasoning.substring(start, end + 1)
                if (runCatching { parser.parseToJsonElement(slice) }.isSuccess) {
                    return slice
                }
            }
            return ""
        }
        private const val SKILL_ASSET_PATH = "resume-tailor-skill.md"
        private const val MAX_JD_CHARS = 12_000
        private const val MAX_BENCHMARK_CHARS = 5_000
        private const val MAX_RESUME_CHARS = 16_000
        private const val DEFAULT_MAX_TOKENS = 4096
        private const val MIN_MAX_TOKENS = 64
        private const val MAX_MAX_TOKENS = 8192
        private val RETRYABLE_HTTP_CODES = setOf(429, 500, 502, 503, 504)
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val NON_CHAT_MODEL_KEYWORDS = listOf(
            "embed", "rerank", "bge-", "e5-", "guard", "safety", "whisper", "tts",
            "asr", "audio", "speech", "image", "sdxl", "flux", "diffusion", "riva",
            "parse", "ocr", "reward", "clip", "siglip"
        )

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

        /**
         * Pure JVM-testable parser for OpenAI-style `GET /v1/models` responses from NVIDIA NIM.
         * Filters out non-chat models (embedding/rerank/guard/audio/image) and pins `nemotron` models at the top.
         */
        fun parseModelsResponse(rawJson: String): List<AiModelInfo> {
            val parser = Json { ignoreUnknownKeys = true; isLenient = true }
            val root = runCatching { parser.parseToJsonElement(rawJson).jsonObject }.getOrNull()
                ?: return emptyList()
            val data = root["data"]?.jsonArray ?: return emptyList()

            val parsed = data.mapNotNull { el ->
                val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isBlank()) return@mapNotNull null
                val lower = id.lowercase(Locale.US)
                if (NON_CHAT_MODEL_KEYWORDS.any { lower.contains(it) }) return@mapNotNull null
                if (DEPRIORITIZED_MODELS.any { lower.contains(it) }) return@mapNotNull null

                val owner = obj["owned_by"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val shortName = id.substringAfter('/')
                val isNemotron = lower.contains("nemotron")
                AiModelInfo(
                    id = id,
                    displayName = shortName,
                    description = if (owner.isNotBlank()) owner else "NVIDIA NIM",
                    provider = AiProviderType.NVIDIA_NIM.label,
                    isRecommended = isNemotron
                )
            }
            val parsedIds = parsed.map { it.id }.toSet()
            val livePinned = if (parsed.isEmpty()) {
                PINNED_MODELS
            } else {
                PINNED_MODELS.filter { it.id in parsedIds }
            }
            val livePinnedIds = livePinned.map { it.id }.toSet()
            return (livePinned + parsed.filterNot { it.id in livePinnedIds })
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<AiModelInfo> { it.id == DEFAULT_MODEL }
                        .thenByDescending { it.id == BACKUP_MODEL }
                        .thenByDescending { it.id == FALLBACK_MODEL }
                        .thenByDescending { it.isRecommended }
                        .thenBy { it.id.lowercase(Locale.US) }
                )
        }
    }
}
