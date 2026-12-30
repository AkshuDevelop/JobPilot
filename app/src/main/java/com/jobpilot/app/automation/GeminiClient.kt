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

/**
 * Source-compatibility alias: Gemini model discovery now returns the unified [AiModelInfo].
 */
typealias GeminiModelInfo = AiModelInfo

/**
 * Single-call Gemini client implementing [AiProvider] using BYO API key from [SecureKeyVault].
 * Default model: `gemini-3.5-flash-lite` (switchable via [activeModel] / [setModel]).
 * Includes automatic retry + backoff on HTTP 503/429/5xx/timeouts and single fallback
 * to healthy sibling flash models, plus strict candidate identity guardrails.
 */
class GeminiClient(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val keyVault: SecureKeyVault,
    private val rateLimiter: AiRateLimiter = AiRateLimiter.shared
) : AiProvider {

    override val type: AiProviderType = AiProviderType.GEMINI

    @Volatile
    override var activeModel: String = DEFAULT_MODEL
        private set

    override fun setModel(model: String) {
        val cleaned = model.trim()
        if (cleaned.isNotBlank()) {
            // Silently migrate legacy Gemini 2.0/2.5 model IDs so old saved prefs never 404 or stall
            activeModel = if (isLegacyModel(cleaned)) {
                DEFAULT_MODEL
            } else {
                cleaned
            }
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
     * Discovers all live `generateContent`-capable models available to the user's API key.
     */
    override suspend fun fetchAvailableModels(): Result<List<AiModelInfo>> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        val url = "$GEMINI_BASE_URL/models?key=$apiKey"
        val request = Request.Builder().url(url).get().build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMessage = extractApiError(rawBody)
                    return@withContext Result.failure(
                        IOException("Could not fetch models (HTTP ${response.code}): $apiMessage")
                    )
                }

                val root = json.parseToJsonElement(rawBody).jsonObject
                val modelsArray = root["models"]?.jsonArray ?: return@withContext Result.success(emptyList())
                val parsed = modelsArray.mapNotNull { el ->
                    val obj = el.jsonObject
                    val methods = obj["supportedGenerationMethods"]?.jsonArray
                        ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                        .orEmpty()
                    if ("generateContent" !in methods) return@mapNotNull null

                    val rawName = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val id = rawName.removePrefix("models/").trim()
                    if (id.isBlank()) return@mapNotNull null

                    val displayName = obj["displayName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { id }
                    val description = obj["description"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().take(120)
                    AiModelInfo(
                        id = id,
                        displayName = displayName,
                        description = description,
                        provider = AiProviderType.GEMINI.label,
                        isRecommended = id == DEFAULT_MODEL
                    )
                }.distinctBy { it.id }

                val sorted = parsed.sortedWith(
                    compareBy<AiModelInfo> { modelPriority(it.id) }
                        .thenByDescending { it.id }
                )
                Result.success(sorted)
            }
        } catch (e: IOException) {
            Result.failure(IOException("Network error fetching Gemini models: ${e.message ?: "check connection"}", e))
        } catch (e: Exception) {
            Result.failure(IOException("Unexpected error fetching models: ${e.message}", e))
        }
    }

    private fun modelPriority(id: String): Int {
        val lower = id.lowercase()
        return when {
            lower == "gemini-3.5-flash-lite" -> 0
            lower.contains("3.5") && lower.contains("flash") -> 1
            lower.contains("flash-lite") -> 2
            lower.contains("flash") -> 3
            lower.contains("pro") -> 4
            lower.contains("helium") || lower.contains("hydrogen") || lower.contains("exp") -> 5
            else -> 6
        }
    }

    /**
     * Combines JD scoring, Role-Mode selection, Red Flag detection, keyword benchmarking,
     * tailored 1-page Resume JSON, anti-slop change log, and human-sounding email/referral drafts
     * into ONE single structured Gemini call per qualifying job.
     *
     * Enforces a HARD IDENTITY GUARD so Gemini never hallucinates another person's name/email.
     */
    override suspend fun evaluateAndTailorJob(
        job: JobEntity,
        masterResume: ResumeProfileData,
        benchmarkContext: String,
        masterResumeRawText: String
    ): Result<GeminiEvaluationResult> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        val realName = EmailDraftBuilder.resolveRealName(masterResume, "", keyVault.gmailAccountEmail)
        val realEmail = masterResume.email.trim().ifBlank { keyVault.gmailAccountEmail.trim() }
        val hasConcreteName = realName != "Your Name"
        val masterJson = json.encodeToString(masterResume)

        val prompt = buildString {
            appendLine("Evaluate this job against the candidate's Master Resume and return ONE strict JSON object.")
            appendLine("CRITICAL IDENTITY RULE: You MUST write strictly as \"$realName\"${if (realEmail.isNotBlank()) " (\"$realEmail\")" else ""}. NEVER invent, substitute, or hallucinate any other person's name or email (never write \"Ankush\" or any placeholder name!).")
            appendLine("CRITICAL EMAIL PROVENANCE RULE: NEVER guess, invent, or fabricate any recruiter email address (e.g. careers@company.com, hr@company.com, recruiting@company.com). Leave emailTo as \"\" unless the EXACT email address appears verbatim in the TARGET JOB description above!")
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
            if (masterResumeRawText.isNotBlank() && (masterResume.projects.isEmpty() || masterResume.skills.isEmpty())) {
                appendLine()
                appendLine("=== CANDIDATE MASTER RESUME (FULL RAW TEXT — AUTHORITATIVE SOURCE OF PROJECTS, EXPERIENCE, SKILLS & EDUCATION) ===")
                appendLine(masterResumeRawText.take(MAX_RESUME_CHARS))
                appendLine("IMPORTANT: The JSON above may be partially populated when imported locally without AI. ALWAYS extract and tailor the candidate's REAL projects, experiences, categorized skills, summary, and education directly from BOTH the JSON and FULL RAW TEXT above. NEVER leave projects, skillLines, or experiences empty when real ones exist in the raw text!")
            }
            appendLine()
            appendLine("=== REQUIRED JSON OUTPUT SCHEMA ===")
            appendLine(EVALUATION_JSON_SCHEMA)
            appendLine()
            appendLine("Rules:")
            appendLine("- matchScore: integer 0..100 honest fit score.")
            appendLine("- roleMode: exactly one of \"INTERN_FRESHER\", \"FULL_TIME\", \"AI_ML\".")
            appendLine("- redFlags: list any unpaid work, training bond, fee/deposit, commission-only, or suspicious terms found in the JD (empty array if none).")
            appendLine("- tailoredResume.skillLines: categorized plain-text lines (\"Languages\", \"Frameworks & Libraries\", \"Tools & Infrastructure\", \"AI & Data\"). Preserve all relevant real core skills from Master Resume (evidenced in projects/experiences). Omit empty categories.")
            appendLine("- tailoredResume.projects: PRESERVE ALL relevant technical projects (up to 4) from Master Resume with 2-3 detailed, verifiable bullets each. Do NOT aggressively strip real technical work down to 1-2 sparse bullets.")
            appendLine("- tailoredResume.experiences: PRESERVE all relevant internships/experience entries with 2-3 concrete bullets each.")
            appendLine("- emailSubject/emailBody: genuinely human-written, first-person developer cold email (100-170 words) directly elaborating on the candidate's real matching projects, stack, and implementation details from Master Resume. Sound like a real engineer reaching out, NOT a bot. Sign off strictly as \"$realName\". ZERO AI cliches (never write \"I am thrilled\", \"I am excited to apply\", \"leverage my skills\", \"dynamic environment\", \"delve\", \"passionate\", \"synergy\", \"fast-paced\", or em dashes).")
            appendLine("- referralDraftSubject/referralDraftBody: short, conversational, genuinely human first-person referral note referencing 1-2 real matching projects from Master Resume (never auto-sent; user must approve). Sign off strictly as \"$realName\". ZERO AI cliches or em dashes.")
            appendLine("- Return raw JSON only. No markdown fences or prose outside the JSON object.")
        }

        val (responseText, _) = executeGenerateContentWithResilience(
            apiKey = apiKey,
            systemInstruction = getSkillInstruction(),
            userPrompt = prompt,
            jsonMode = true,
            temperature = 0.2
        ).getOrElse { return@withContext Result.failure(it) }

        val decoded = decodeJsonPayload<GeminiEvaluationResult>(responseText)
            .getOrElse { return@withContext Result.failure(it) }

        // Post-process HARD IDENTITY GUARD: force-override name, email, contactLine, and sign-offs
        val guarded = enforceIdentityGuard(
            result = decoded,
            masterResume = masterResume,
            realName = if (hasConcreteName) realName else decoded.tailoredResume.fullName.ifBlank { realName },
            realEmail = realEmail,
            job = job
        )
        Result.success(guarded)
    }

    private fun enforceIdentityGuard(
        result: GeminiEvaluationResult,
        masterResume: ResumeProfileData,
        realName: String,
        realEmail: String,
        job: JobEntity
    ): GeminiEvaluationResult {
        val safeName = realName.trim()
        val safeEmail = realEmail.trim()
        val baseResume = result.tailoredResume
        val finalLocation = baseResume.location.ifBlank { masterResume.location }
        val finalPhone = baseResume.phone.ifBlank { masterResume.phone }
        val finalLinkedIn = baseResume.linkedIn.ifBlank { masterResume.linkedIn }
        val finalGithub = baseResume.github.ifBlank { masterResume.github }
        val finalPortfolio = baseResume.portfolio.ifBlank { masterResume.portfolio }

        val contactLine = listOf(finalLocation, safeEmail, finalPhone, finalLinkedIn, finalGithub, finalPortfolio)
            .filter { it.isNotBlank() }
            .joinToString(" | ")

        val guardedResume = baseResume.copy(
            fullName = safeName,
            email = safeEmail,
            phone = finalPhone,
            location = finalLocation,
            linkedIn = finalLinkedIn,
            github = finalGithub,
            portfolio = finalPortfolio,
            contactLine = contactLine
        )

        val fixedEmailBody = sanitizeSignOff(
            body = result.emailBody,
            realName = safeName,
            fallback = {
                EmailDraftBuilder.buildColdApplicationEmail(job, masterResume, safeName, safeEmail).second
            }
        )
        val fixedEmailSubject = result.emailSubject.replace(Regex("\\bAnkush\\b", RegexOption.IGNORE_CASE), safeName)
            .ifBlank { EmailDraftBuilder.buildColdApplicationEmail(job, masterResume, safeName, safeEmail).first }

        val fixedRefBody = sanitizeSignOff(
            body = result.referralDraftBody,
            realName = safeName,
            fallback = {
                EmailDraftBuilder.buildReferralEmail(job.company, job.title, result.contactName, masterResume, safeName).second
            }
        )
        val fixedRefSubject = result.referralDraftSubject.replace(Regex("\\bAnkush\\b", RegexOption.IGNORE_CASE), safeName)
            .ifBlank { EmailDraftBuilder.buildReferralEmail(job.company, job.title, result.contactName, masterResume, safeName).first }

        return result.copy(
            tailoredResume = guardedResume,
            emailSubject = fixedEmailSubject,
            emailBody = fixedEmailBody,
            referralDraftSubject = fixedRefSubject,
            referralDraftBody = fixedRefBody
        )
    }

    private fun sanitizeSignOff(
        body: String,
        realName: String,
        fallback: () -> String
    ): String {
        val trimmed = body.trim()
        if (trimmed.isBlank()) return fallback()
        // Never allow hallucinated "Ankush" unless the user's real name actually contains it
        val cleaned = if (!realName.contains("Ankush", ignoreCase = true)) {
            trimmed.replace(Regex("\\bAnkush\\b", RegexOption.IGNORE_CASE), realName)
        } else {
            trimmed
        }
        return if (realName.isNotBlank() && realName != "Your Name" && !cleaned.contains(realName, ignoreCase = true)) {
            "$cleaned\n\nBest,\n$realName"
        } else {
            cleaned
        }
    }

    /**
     * Parses raw text extracted from the user's Master Resume PDF ONCE into structured JSON.
     * Result is cached in Room DB (`resume_profile`) to avoid repeated LLM token spend.
     */
    override suspend fun parseMasterResumeText(rawText: String): Result<ResumeProfileData> = withContext(Dispatchers.IO) {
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

        val (responseText, _) = executeGenerateContentWithResilience(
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
    override suspend fun chatWithAssistant(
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

        executeGenerateContentWithResilience(
            apiKey = apiKey,
            systemInstruction = "You are JobPilot, a sharp, data-aware job-hunt copilot inside an Android app. Reference the user's EXACT jobs, companies, match scores, validity badges, saved count, and Master Resume skills/gaps from the provided workspace context. Give concrete, structured, scannable answers with zero fluff or vague generic advice. Never invent jobs, stats, or credentials.",
            userPrompt = prompt,
            jsonMode = false,
            temperature = 0.3
        ).map { it.first }
    }

    /**
     * Optional AI boost for filling unknown Smart Apply WebView form fields truthfully.
     */
    override suspend fun buildAutofillValues(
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

        val (responseText, _) = executeGenerateContentWithResilience(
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

    override suspend fun generateJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        executeGenerateContentWithResilience(
            apiKey = apiKey,
            systemInstruction = systemPrompt,
            userPrompt = userPrompt,
            jsonMode = true,
            temperature = temperature
        ).map { it.first }
    }

    /**
     * Sends a tiny JSON ping to the selected model (with automatic fallback reporting)
     * and reports which model answered + latency.
     */
    override suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey().getOrElse { return@withContext Result.failure(it) }
        val primary = activeModel.ifBlank { DEFAULT_MODEL }
        val startMs = System.currentTimeMillis()
        executeGenerateContentWithResilience(
            apiKey = apiKey,
            systemInstruction = "Respond strictly with JSON.",
            userPrompt = "Return {\"status\":\"ok\"}.",
            jsonMode = true,
            temperature = 0.0
        ).map { (_, usedModel) ->
            val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (usedModel == primary) {
                "Connected to $usedModel (${elapsedMs}ms)"
            } else {
                "Connected via fallback $usedModel (${elapsedMs}ms; $primary unavailable)"
            }
        }
    }

    /**
     * Retries transient errors (503, 429, 500, 502, 504, SocketTimeoutException) up to 2 times
     * with backoff (900ms, 1800ms), then falls back to healthy sibling flash models.
     * Returns `Pair(responseText, modelIdUsed)`.
     */
    private suspend fun executeGenerateContentWithResilience(
        apiKey: String,
        systemInstruction: String,
        userPrompt: String,
        jsonMode: Boolean,
        temperature: Double
    ): Result<Pair<String, String>> {
        rateLimiter.acquireIfNeeded()
        val rawPrimary = activeModel.ifBlank { DEFAULT_MODEL }
        val primary = if (rawPrimary.equals(LEGACY_DEPRECATED_MODEL, ignoreCase = true)) {
            DEFAULT_MODEL
        } else {
            rawPrimary
        }
        val candidateModels = buildList {
            add(primary)
            FALLBACK_CHAIN.forEach { if (it != primary) add(it) }
        }

        val triedModels = mutableListOf<String>()
        var lastError: Throwable? = null
        var authFailed = false

        for (model in candidateModels) {
            triedModels += model
            val maxRetries = if (model == primary) 2 else 1
            for (attempt in 0..maxRetries) {
                val (result, httpCode, isTimeout) = executeSingleCall(
                    apiKey = apiKey,
                    model = model,
                    systemInstruction = systemInstruction,
                    userPrompt = userPrompt,
                    jsonMode = jsonMode,
                    temperature = temperature
                )
                if (result.isSuccess) {
                    return Result.success(result.getOrThrow() to model)
                }

                lastError = result.exceptionOrNull()
                if (httpCode == 401 || httpCode == 403) {
                    authFailed = true
                    break
                }

                val isRetryable = httpCode in RETRYABLE_HTTP_CODES || isTimeout
                if (isRetryable && attempt < maxRetries) {
                    delay(if (attempt == 0) 900L else 1800L)
                    continue
                }
                break
            }

            if (authFailed) {
                return Result.failure(lastError ?: IOException("Gemini API key rejected."))
            }

            val errMsg = lastError?.message.orEmpty()
            val shouldFallback = errMsg.contains("503") ||
                errMsg.contains("404") ||
                errMsg.contains("429") ||
                errMsg.contains("500") ||
                errMsg.contains("502") ||
                errMsg.contains("504") ||
                errMsg.contains("timed out", ignoreCase = true)
            if (!shouldFallback) break
        }

        // Smart dynamic fallback: query live available models ONCE and try the first live flash-lite/flash not yet tried
        val lastErrMsg = lastError?.message.orEmpty()
        val worthDynamicLookup = lastErrMsg.contains("404") ||
            lastErrMsg.contains("503") ||
            lastErrMsg.contains("429")
        if (worthDynamicLookup) {
            val liveModels = fetchAvailableModels().getOrNull().orEmpty()
            val untriedLive = liveModels.firstOrNull { info ->
                info.id !in triedModels &&
                    !info.id.equals(LEGACY_DEPRECATED_MODEL, ignoreCase = true) &&
                    (info.id.contains("flash-lite", ignoreCase = true) || info.id.contains("flash", ignoreCase = true))
            }
            if (untriedLive != null) {
                triedModels += untriedLive.id
                val (dynamicResult, _, _) = executeSingleCall(
                    apiKey = apiKey,
                    model = untriedLive.id,
                    systemInstruction = systemInstruction,
                    userPrompt = userPrompt,
                    jsonMode = jsonMode,
                    temperature = temperature
                )
                if (dynamicResult.isSuccess) {
                    return Result.success(dynamicResult.getOrThrow() to untriedLive.id)
                }
                lastError = dynamicResult.exceptionOrNull()
            }
        }

        val finalMsg = buildString {
            append(lastError?.message ?: "Gemini request failed.")
            if (triedModels.size > 1) {
                append(" (Tried: ${triedModels.joinToString(" -> ")})")
            }
        }
        return Result.failure(IOException(finalMsg, lastError))
    }

    private data class SingleCallOutcome(
        val result: Result<String>,
        val httpCode: Int = 0,
        val isTimeout: Boolean = false
    )

    private fun executeSingleCall(
        apiKey: String,
        model: String,
        systemInstruction: String,
        userPrompt: String,
        jsonMode: Boolean,
        temperature: Double
    ): SingleCallOutcome {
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
                        404 -> "Model '$model' not found (404): $apiMessage"
                        429 -> "Gemini API quota exceeded (429) on $model."
                        503 -> "Gemini model $model overloaded (503)."
                        in 500..599 -> "Gemini service unavailable (${response.code}) on $model."
                        else -> "Gemini HTTP ${response.code}: $apiMessage"
                    }
                    return SingleCallOutcome(Result.failure(IOException(friendly)), httpCode = response.code)
                }

                val root = json.parseToJsonElement(rawBody).jsonObject
                val candidates = root["candidates"]?.jsonArray
                if (candidates.isNullOrEmpty()) {
                    val blockReason = root["promptFeedback"]?.jsonObject
                        ?.get("blockReason")?.jsonPrimitive?.contentOrNull
                    return SingleCallOutcome(
                        Result.failure(
                            IOException(
                                if (!blockReason.isNullOrBlank()) {
                                    "Gemini returned no response (blocked: $blockReason)."
                                } else {
                                    "Gemini returned an empty response."
                                }
                            )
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
                    SingleCallOutcome(Result.failure(IOException("Gemini response did not contain text output.")))
                } else {
                    SingleCallOutcome(Result.success(text), httpCode = response.code)
                }
            }
        } catch (e: SocketTimeoutException) {
            SingleCallOutcome(
                Result.failure(IOException("Gemini request timed out on $model.", e)),
                isTimeout = true
            )
        } catch (e: IOException) {
            SingleCallOutcome(
                Result.failure(IOException("Network error calling Gemini: ${e.message ?: "check connection"}", e))
            )
        } catch (e: Exception) {
            SingleCallOutcome(
                Result.failure(IOException("Unexpected Gemini error: ${e.message ?: e::class.java.simpleName}", e))
            )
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
        private const val LEGACY_DEPRECATED_MODEL = "gemini-2.5-flash"
        val SUPPORTED_MODELS: List<String> = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-3.6-flash",
            "gemini-3.8-flash",
            "gemini-3-pro-preview",
            "gemini-3.1-pro-preview",
            "gemini-flash-latest"
        )
        private val FALLBACK_CHAIN = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-3.6-flash",
            "gemini-3.8-flash",
            "gemini-flash-latest"
        )
        private fun isLegacyModel(id: String): Boolean {
            val lower = id.lowercase()
            return lower.startsWith("gemini-2.0") || lower == LEGACY_DEPRECATED_MODEL || lower == "gemini-2.5-flash-lite"
        }
        private val RETRYABLE_HTTP_CODES = setOf(429, 500, 502, 503, 504)
        private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val SKILL_ASSET_PATH = "resume-tailor-skill.md"
        private const val MAX_JD_CHARS = 5_000
        private const val MAX_BENCHMARK_CHARS = 2_500
        private const val MAX_RESUME_CHARS = 10_000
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
