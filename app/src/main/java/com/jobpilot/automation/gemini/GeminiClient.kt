package com.jobpilot.automation.gemini

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jobpilot.data.prefs.EncryptedPrefsVault
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiClient(private val context: Context) {
    
    private val vault = EncryptedPrefsVault(context)
    private val gson = Gson()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val baseUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"
    
    private val systemPrompt: String by lazy {
        readSystemPrompt()
    }
    
    private fun readSystemPrompt(): String {
        return try {
            val inputStream = context.assets.open("resume-tailor-skill.md")
            inputStream.bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            throw RuntimeException("Failed to load resume-tailor-skill.md from assets", e)
        }
    }
    
    data class RequestPayload(
        val masterResumeJson: String,
        val targetJD: String,
        val benchmarkKeywordsJson: String,
        val roleMode: String
    )
    
    data class ResponsePayload(
        val tailoredResumeJson: String,
        val coldEmailJson: String,
        val referralDraftJson: String,
        val keywordsMatched: List<String>,
        val gaps: List<String>,
        val changeLog: List<String>,
        val jdRedFlags: List<String>
    )
    
    private data class GeminiRequest(
        val systemInstruction: SystemInstruction,
        val contents: List<Content>,
        val generationConfig: GenerationConfig
    )
    
    private data class SystemInstruction(val parts: List<Part>)
    private data class Content(val parts: List<Part>)
    private data class Part(val text: String)
    
    private data class GenerationConfig(
        val responseMimeType: String = "application/json",
        val responseSchema: JsonObject,
        val temperature: Float = 0.1f,
        val maxOutputTokens: Int = 8192
    )
    
    private data class GeminiResponse(
        val candidates: List<Candidate>?,
        val error: GeminiError?
    )
    
    private data class Candidate(
        val content: Content,
        val finishReason: String?
    )
    
    private data class GeminiError(
        val code: Int,
        val message: String,
        val status: String
    )
    
    private val responseSchema = JsonObject().apply {
        addProperty("type", "object")
        val properties = JsonObject()
        
        properties.add("tailoredResumeJson", JsonObject().apply { addProperty("type", "string") })
        properties.add("coldEmailJson", JsonObject().apply { addProperty("type", "string") })
        properties.add("referralDraftJson", JsonObject().apply { addProperty("type", "string") })
        
        properties.add("keywordsMatched", JsonObject().apply {
            addProperty("type", "array")
            add("items", JsonObject().apply { addProperty("type", "string") })
        })
        properties.add("gaps", JsonObject().apply {
            addProperty("type", "array")
            add("items", JsonObject().apply { addProperty("type", "string") })
        })
        properties.add("changeLog", JsonObject().apply {
            addProperty("type", "array")
            add("items", JsonObject().apply { addProperty("type", "string") })
        })
        properties.add("jdRedFlags", JsonObject().apply {
            addProperty("type", "array")
            add("items", JsonObject().apply { addProperty("type", "string") })
        })
        
        add("properties", properties)
        add("required", gson.toJsonTree(listOf(
            "tailoredResumeJson", "coldEmailJson", "referralDraftJson",
            "keywordsMatched", "gaps", "changeLog", "jdRedFlags"
        )))
    }
    
    @Throws(IOException::class, GeminiException::class)
    suspend fun generateTailoredResume(payload: RequestPayload): ResponsePayload {
        val apiKey = vault.getGeminiApiKey() 
            ?: throw GeminiException("Gemini API key not configured in EncryptedPrefsVault")
        
        val userPrompt = gson.toJson(payload)
        
        val request = GeminiRequest(
            systemInstruction = SystemInstruction(listOf(Part(systemPrompt))),
            contents = listOf(Content(listOf(Part(userPrompt)))),
            generationConfig = GenerationConfig(responseSchema = responseSchema)
        )
        
        val requestBody = gson.toJson(request).toRequestBody(jsonMediaType)
        val url = "$baseUrl?key=$apiKey"
        
        val httpRequest = Request.Builder()
            .url(url)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .build()
        
        return withRetry(maxRetries = 3) { attempt ->
            okHttpClient.newCall(httpRequest).execute().use { response ->
                val responseBody = response.body?.string() 
                    ?: throw GeminiException("Empty response from Gemini API")
                
                if (!response.isSuccessful) {
                    val error = gson.fromJson(responseBody, GeminiError::class.java)
                    val isRateLimit = response.code == 429 || (error?.status == "RESOURCE_EXHAUSTED")
                    val isRetryable = response.code >= 500 || isRateLimit
                    
                    if (isRetryable && attempt < 3) {
                        throw GeminiException("Retryable error: ${error?.message ?: response.message}", isRetryable = true)
                    }
                    throw GeminiException("Gemini API error (${response.code}): ${error?.message ?: response.message}")
                }
                
                val geminiResponse = gson.fromJson(responseBody, GeminiResponse::class.java)
                val candidate = geminiResponse.candidates?.firstOrNull()
                    ?: throw GeminiException("No candidates in Gemini response")
                
                val responseText = candidate.content.parts.firstOrNull()?.text
                    ?: throw GeminiException("Empty response content from Gemini")
                
                val parsed = JsonParser.parseString(responseText).asJsonObject
                return@use ResponsePayload(
                    tailoredResumeJson = parsed.get("tailoredResumeJson").asString,
                    coldEmailJson = parsed.get("coldEmailJson").asString,
                    referralDraftJson = parsed.get("referralDraftJson").asString,
                    keywordsMatched = gson.fromJson(parsed.get("keywordsMatched"), List::class.java),
                    gaps = gson.fromJson(parsed.get("gaps"), List::class.java),
                    changeLog = gson.fromJson(parsed.get("changeLog"), List::class.java),
                    jdRedFlags = gson.fromJson(parsed.get("jdRedFlags"), List::class.java)
                )
            }
        }
    }
    
    private suspend fun <T> withRetry(maxRetries: Int, block: (Int) -> T): T {
        var lastException: Exception? = null
        
        for (attempt in 1..maxRetries) {
            try {
                return block(attempt)
            } catch (e: GeminiException) {
                lastException = e
                if (!e.isRetryable || attempt == maxRetries) {
                    throw e
                }
                val delay = (Math.pow(2.0, (attempt - 1).toDouble()) * 1000).toLong()
                try {
                    Thread.sleep(delay)
                } catch (ie: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw GeminiException("Retry interrupted", ie)
                }
            } catch (e: IOException) {
                lastException = e
                if (attempt == maxRetries) {
                    throw GeminiException("Network error after $maxRetries attempts", e)
                }
                val delay = (Math.pow(2.0, (attempt - 1).toDouble()) * 1000).toLong()
                try {
                    Thread.sleep(delay)
                } catch (ie: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw GeminiException("Retry interrupted", ie)
                }
            }
        }
        
        throw lastException ?: GeminiException("Unknown error after retries")
    }
    
    class GeminiException(
        message: String,
        val isRetryable: Boolean = false,
        cause: Throwable? = null
    ) : Exception(message, cause)
}