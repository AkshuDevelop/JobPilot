package com.jobpilot.app.automation

import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.AiProviderType
import com.jobpilot.app.data.model.GeminiEvaluationResult
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.serialization.Serializable
import java.io.IOException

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
 */
class AiRouter(
    private val geminiClient: GeminiClient,
    private val nvidiaClient: NvidiaNimClient,
    private val keyVault: SecureKeyVault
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
        val firstResult = block(first)
        if (firstResult.isSuccess) return firstResult

        val fallback = resolveFallback(first.type) ?: return firstResult
        val secondResult = block(fallback)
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
    ): Result<String> = executeWithFallback {
        it.generateJsonCompletion(systemPrompt, userPrompt, temperature)
    }
}
