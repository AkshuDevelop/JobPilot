package com.jobpilot.app.automation.validation

import kotlinx.coroutines.delay

/**
 * Result type for fakeable boundary interfaces (Blood-inspired zero-Android core).
 * Enables fast (<2s) JVM unit testing of orchestration logic without Robolectric or emulators.
 */
sealed interface BoundaryResult<out T> {
    data class Ok<T>(val value: T) : BoundaryResult<T>
    data class Err(
        val code: String,
        val message: String,
        val retryable: Boolean = false
    ) : BoundaryResult<Nothing>

    val isOk: Boolean get() = this is Ok
    val isErr: Boolean get() = this is Err

    fun getOrNull(): T? = when (this) {
        is Ok -> value
        is Err -> null
    }

    fun errorOrNull(): Err? = when (this) {
        is Ok -> null
        is Err -> this
    }
}

inline fun <T, R> BoundaryResult<T>.map(transform: (T) -> R): BoundaryResult<R> = when (this) {
    is BoundaryResult.Ok -> BoundaryResult.Ok(transform(value))
    is BoundaryResult.Err -> this
}

inline fun <T> BoundaryResult<T>.getOrElse(onError: (BoundaryResult.Err) -> T): T = when (this) {
    is BoundaryResult.Ok -> value
    is BoundaryResult.Err -> onError(this)
}

/**
 * Injectable time source boundary.
 */
interface Clock {
    fun nowMs(): Long
    suspend fun sleepMs(durationMs: Long)
}

object SystemClock : Clock {
    override fun nowMs(): Long = System.currentTimeMillis()
    override suspend fun sleepMs(durationMs: Long) {
        if (durationMs > 0L) delay(durationMs)
    }
}

/**
 * HTTP response envelope returned by [HttpFetcher].
 */
data class HttpBoundaryResponse(
    val code: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
)

/**
 * Fakeable HTTP transport boundary.
 */
interface HttpFetcher {
    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): BoundaryResult<HttpBoundaryResponse>

    suspend fun post(
        url: String,
        body: String,
        contentType: String = "application/json; charset=utf-8",
        headers: Map<String, String> = emptyMap()
    ): BoundaryResult<HttpBoundaryResponse>
}

/**
 * Fakeable WebView DOM automation boundary.
 */
interface DomBridge {
    suspend fun evaluateJs(script: String): BoundaryResult<String>
    suspend fun captureCompactDom(): BoundaryResult<String>
    suspend fun currentUrl(): BoundaryResult<String>
}

/**
 * Compact Gmail message representation for [GmailClient].
 */
data class GmailMessageSummary(
    val id: String,
    val threadId: String,
    val from: String,
    val subject: String,
    val snippet: String,
    val isSpam: Boolean = false,
    val receivedAtMs: Long = 0L
)

/**
 * Fakeable Gmail API boundary.
 */
interface GmailClient {
    suspend fun listRecentMessages(
        query: String,
        maxResults: Int = 40,
        includeSpamTrash: Boolean = true
    ): BoundaryResult<List<GmailMessageSummary>>

    suspend fun sendMessage(
        to: String,
        subject: String,
        body: String
    ): BoundaryResult<String>
}

/**
 * Fakeable LLM completion boundary.
 */
interface AiClient {
    suspend fun generateJson(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double = 0.0,
        maxTokens: Int = 768
    ): BoundaryResult<String>

    suspend fun generateText(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double = 0.25,
        maxTokens: Int = 2048
    ): BoundaryResult<String>
}
