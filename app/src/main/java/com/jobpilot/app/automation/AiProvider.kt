package com.jobpilot.app.automation

import com.jobpilot.app.automation.ai.AiRateLimiter
import com.jobpilot.app.automation.ai.RateLimitPermit
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.AiProviderType
import com.jobpilot.app.data.model.GeminiEvaluationResult
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import java.io.IOException

/**
 * Token/determinism profiles for task-scoped LLM calls.
 * - [STRUCTURED_FAST]: deterministic extraction, batch scoring, DOM action JSON (temp 0.0, maxTokens 1536, thinking off).
 * - [REASONING]: multi-step analysis, resume tailoring, nuanced matching (temp 0.25, maxTokens 4096, thinking on).
 */
enum class AiTaskProfile(
    val temperature: Double,
    val maxTokens: Int,
    val enableThinking: Boolean
) {
    STRUCTURED_FAST(temperature = 0.0, maxTokens = 1536, enableThinking = false),
    REASONING(temperature = 0.25, maxTokens = 4096, enableThinking = true)
}

/**
 * Unified model metadata shared across NVIDIA NIM and Google Gemini pickers.
 */
@Serializable
data class AiModelInfo(
    val id: String,
    val displayName: String,
    val description: String = "",
    val provider: String = "",
    val isRecommended: Boolean = false
)

/**
 * Provider-agnostic AI engine interface implemented by [NvidiaNimClient], [GeminiClient], and [AiRouter].
 */
interface AiProvider {
    val type: AiProviderType
    val activeModel: String
    fun setModel(model: String)
    suspend fun fetchAvailableModels(): Result<List<AiModelInfo>>
    suspend fun testConnection(): Result<String>
    suspend fun evaluateAndTailorJob(
        job: JobEntity,
        masterResume: ResumeProfileData,
        benchmarkContext: String,
        masterResumeRawText: String = ""
    ): Result<GeminiEvaluationResult>
    suspend fun parseMasterResumeText(rawText: String): Result<ResumeProfileData>
    suspend fun chatWithAssistant(userMessage: String, contextSummary: String): Result<String>
    suspend fun buildAutofillValues(
        fieldsSummary: String,
        masterResume: ResumeProfileData,
        job: JobEntity?
    ): Result<Map<String, String>>
    suspend fun generateJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double = 0.2
    ): Result<String>
}

/**
 * Smart router between [NvidiaNimClient] and [GeminiClient].
 * - Uses [primaryProvider] when its API key is configured.
 * - If [primaryProvider] has no key configured and the secondary DOES, transparently routes to the configured one.
 * - When [autoFallback] is true and primary fails with HTTP/rate-limit/timeout, retries once on the secondary provider.
 * - Enforces shared token-bucket pacing via [rateLimiter] without double-charging downstream clients.
 * - Performs 1 cheap JSON auto-repair retry on malformed JSON output.
 */
class AiRouter(
    private val geminiClient: GeminiClient,
    private val nvidiaClient: NvidiaNimClient,
    private val keyVault: SecureKeyVault,
    private val rateLimiter: AiRateLimiter = AiRateLimiter.shared
) : AiProvider {

    @Volatile
    var primaryProvider: AiProviderType = AiProviderType.NVIDIA_NIM

    @Volatile
    var autoFallback: Boolean = true

    override val type: AiProviderType
        get() = resolvePrimary().type

    override val activeModel: String
        get() = resolvePrimary().activeModel

    override fun setModel(model: String) {
        resolvePrimary().setModel(model)
    }

    fun getProvider(providerType: AiProviderType): AiProvider = when (providerType) {
        AiProviderType.NVIDIA_NIM -> nvidiaClient
        AiProviderType.GEMINI -> geminiClient
    }

    private fun hasKey(providerType: AiProviderType): Boolean = when (providerType) {
        AiProviderType.NVIDIA_NIM -> keyVault.hasNvidiaKey()
        AiProviderType.GEMINI -> keyVault.hasGeminiKey()
    }

    private fun resolvePrimary(): AiProvider {
        val secondaryType = otherOf(primaryProvider)
        return when {
            hasKey(primaryProvider) -> getProvider(primaryProvider)
            hasKey(secondaryType) -> getProvider(secondaryType)
            else -> getProvider(primaryProvider)
        }
    }

    private fun resolveFallback(attempted: AiProviderType): AiProvider? {
        if (!autoFallback) return null
        val other = otherOf(attempted)
        return if (hasKey(other)) getProvider(other) else null
    }

    private fun otherOf(providerType: AiProviderType): AiProviderType = when (providerType) {
        AiProviderType.NVIDIA_NIM -> AiProviderType.GEMINI
        AiProviderType.GEMINI -> AiProviderType.NVIDIA_NIM
    }

    private suspend fun <T> executeWithFallback(
        block: suspend (AiProvider) -> Result<T>
    ): Result<T> {
        val first = resolvePrimary()
        rateLimiter.acquireIfNeeded()
        val firstResult = withContext(RateLimitPermit) { block(first) }
        if (firstResult.isSuccess) return firstResult

        val fallback = resolveFallback(first.type) ?: return firstResult
        rateLimiter.acquire()
        val secondResult = withContext(RateLimitPermit) { block(fallback) }
        return if (secondResult.isSuccess) {
            secondResult
        } else {
            val firstMsg = firstResult.exceptionOrNull()?.message ?: "primary failed"
            val secondMsg = secondResult.exceptionOrNull()?.message ?: "fallback failed"
            Result.failure(
                IOException("${first.type.label}: $firstMsg | Fallback ${fallback.type.label}: $secondMsg")
            )
        }
    }

    override suspend fun fetchAvailableModels(): Result<List<AiModelInfo>> =
        resolvePrimary().fetchAvailableModels()

    override suspend fun testConnection(): Result<String> =
        resolvePrimary().testConnection()

    override suspend fun evaluateAndTailorJob(
        job: JobEntity,
        masterResume: ResumeProfileData,
        benchmarkContext: String,
        masterResumeRawText: String
    ): Result<GeminiEvaluationResult> = executeWithFallback { provider ->
        provider.evaluateAndTailorJob(job, masterResume, benchmarkContext, masterResumeRawText)
    }

    override suspend fun parseMasterResumeText(rawText: String): Result<ResumeProfileData> =
        executeWithFallback { it.parseMasterResumeText(rawText) }

    override suspend fun chatWithAssistant(userMessage: String, contextSummary: String): Result<String> =
        executeWithFallback { it.chatWithAssistant(userMessage, contextSummary) }

    override suspend fun buildAutofillValues(
        fieldsSummary: String,
        masterResume: ResumeProfileData,
        job: JobEntity?
    ): Result<Map<String, String>> = executeWithFallback {
        it.buildAutofillValues(fieldsSummary, masterResume, job)
    }

    override suspend fun generateJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double
    ): Result<String> = generateJsonWithRepair(
        primaryCall = {
            executeWithFallback { it.generateJsonCompletion(systemPrompt, userPrompt, temperature) }
        },
        repairCall = { repairPrompt ->
            executeWithFallback { provider ->
                invokeWithProfile(provider, JSON_REPAIR_SYSTEM_PROMPT, repairPrompt, AiTaskProfile.STRUCTURED_FAST)
            }
        },
        originalUserPrompt = userPrompt
    )

    /**
     * Generates a JSON completion tuned to [profile] ([AiTaskProfile.STRUCTURED_FAST] or
     * [AiTaskProfile.REASONING]), with rate limiting, automatic fallback, and 1 cheap JSON
     * auto-repair retry on malformed JSON output.
     */
    suspend fun generateJsonCompletion(
        systemPrompt: String,
        userPrompt: String,
        profile: AiTaskProfile
    ): Result<String> = generateJsonWithRepair(
        primaryCall = {
            executeWithFallback { provider ->
                invokeWithProfile(provider, systemPrompt, userPrompt, profile)
            }
        },
        repairCall = { repairPrompt ->
            executeWithFallback { provider ->
                invokeWithProfile(provider, JSON_REPAIR_SYSTEM_PROMPT, repairPrompt, AiTaskProfile.STRUCTURED_FAST)
            }
        },
        originalUserPrompt = userPrompt
    )

    private suspend fun invokeWithProfile(
        provider: AiProvider,
        systemPrompt: String,
        userPrompt: String,
        profile: AiTaskProfile
    ): Result<String> = when (provider) {
        is NvidiaNimClient -> provider.generateJsonCompletion(systemPrompt, userPrompt, profile)
        else -> provider.generateJsonCompletion(systemPrompt, userPrompt, profile.temperature)
    }

    companion object {
        internal const val JSON_REPAIR_SYSTEM_PROMPT =
            "You are a JSON syntax repair utility. Output ONLY valid JSON matching the requested schema with no markdown fences, comments, or extra prose."

        private val strictJsonParser = Json {
            ignoreUnknownKeys = true
            isLenient = false
        }

        /**
         * Strips outer markdown code fences (````json ... ````) if present.
         */
        fun stripMarkdownFences(raw: String): String {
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

        /**
         * Returns true when [raw] (after stripping optional code fences) parses strictly
         * as a valid JSON object or JSON array.
         */
        fun isValidJsonPayload(raw: String): Boolean {
            val cleaned = stripMarkdownFences(raw)
            if (cleaned.isEmpty()) return false
            val element = runCatching { strictJsonParser.parseToJsonElement(cleaned) }.getOrNull()
                ?: return false
            return element is JsonObject || element is JsonArray
        }

        /**
         * Builds a compact prompt asking the LLM to fix malformed JSON output.
         */
        fun buildJsonRepairPrompt(originalUserPrompt: String, malformedOutput: String): String = buildString {
            appendLine("The previous response was malformed JSON. Fix its syntax and return ONLY valid JSON.")
            appendLine()
            appendLine("Original task hint:")
            appendLine(originalUserPrompt.trim().take(600))
            appendLine()
            appendLine("Malformed output to repair:")
            append(malformedOutput.trim().take(2400))
        }

        /**
         * Executes [primaryCall] and, if it succeeds with malformed JSON, triggers exactly
         * 1 cheap [repairCall]. Pure Kotlin helper for fast JVM unit tests.
         */
        suspend fun generateJsonWithRepair(
            primaryCall: suspend () -> Result<String>,
            repairCall: suspend (repairPrompt: String) -> Result<String>,
            originalUserPrompt: String
        ): Result<String> {
            val first = primaryCall()
            val firstText = first.getOrElse { return first }
            if (isValidJsonPayload(firstText)) {
                return Result.success(firstText)
            }

            val repairPrompt = buildJsonRepairPrompt(originalUserPrompt, firstText)
            val repaired = repairCall(repairPrompt)
            val repairedText = repaired.getOrNull()
            return if (repairedText != null && isValidJsonPayload(repairedText)) {
                Result.success(repairedText)
            } else {
                first
            }
        }
    }
}
