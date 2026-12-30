package com.jobpilot.app.automation.ai

import kotlinx.coroutines.delay
import java.util.concurrent.ThreadLocalRandom
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.pow

/**
 * Coroutine context marker indicating a rate-limit permit has already been acquired
 * for the current logical AI request (prevents double-charging across AiRouter -> client).
 */
internal object RateLimitPermit : AbstractCoroutineContextElement(RateLimitPermit.Key) {
    object Key : CoroutineContext.Key<RateLimitPermit>
}

/**
 * Thread-safe Token-Bucket rate limiter for LLM calls (zero Android framework imports).
 *
 * Defaults to 32 RPM (~1 token every 1.875s) with a small burst capacity and jitter
 * to keep free-tier NVIDIA NIM / Gemini quotas healthy without thundering herds.
 *
 * Clock, sleeper, and jitter generator are injectable for deterministic <10ms JVM tests.
 */
class AiRateLimiter(
    val tokensPerMinute: Int = DEFAULT_TOKENS_PER_MINUTE,
    val capacity: Int = DEFAULT_BURST_CAPACITY,
    val maxJitterMs: Long = DEFAULT_MAX_JITTER_MS,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val sleeper: suspend (Long) -> Unit = { delay(it) },
    private val randomJitter: (Long) -> Long = { bound ->
        if (bound <= 0L) 0L else ThreadLocalRandom.current().nextLong(bound + 1L)
    }
) {
    init {
        require(tokensPerMinute > 0) { "tokensPerMinute must be > 0, got $tokensPerMinute" }
        require(capacity >= 1) { "capacity must be >= 1, got $capacity" }
        require(maxJitterMs >= 0L) { "maxJitterMs must be >= 0, got $maxJitterMs" }
    }

    private val lock = Any()
    private val refillRatePerMs: Double = tokensPerMinute.toDouble() / 60_000.0
    private var availableTokens: Double = capacity.toDouble()
    private var lastRefillMs: Long = clock()

    /**
     * Acquires [permits] tokens from the bucket, suspending outside the lock if pacing is needed.
     * Returns the total wait duration requested (in ms), or `0L` when served immediately from burst.
     */
    suspend fun acquire(permits: Int = 1): Long {
        require(permits >= 1) { "permits must be >= 1, got $permits" }

        val waitMs = synchronized(lock) {
            refillLocked(clock())
            availableTokens -= permits.toDouble()
            if (availableTokens >= 0.0) {
                0L
            } else {
                val deficit = -availableTokens
                val baseWait = ceil(deficit / refillRatePerMs).toLong().coerceAtLeast(1L)
                val jitter = if (maxJitterMs > 0L) randomJitter(maxJitterMs).coerceIn(0L, maxJitterMs) else 0L
                baseWait + jitter
            }
        }

        if (waitMs > 0L) {
            try {
                sleeper(waitMs)
            } catch (t: Throwable) {
                // Refund reserved permits if the caller is cancelled while waiting
                synchronized(lock) {
                    availableTokens = min(capacity.toDouble(), availableTokens + permits.toDouble())
                }
                throw t
            }
        }
        return waitMs
    }

    /**
     * Acquires a token only if the current coroutine doesn't already hold a [RateLimitPermit].
     */
    suspend fun acquireIfNeeded(permits: Int = 1): Long {
        if (coroutineContext[RateLimitPermit.Key] != null) return 0L
        return acquire(permits)
    }

    /**
     * Returns the current approximate number of available tokens after refilling to `clock()`.
     */
    fun availableTokensSnapshot(): Double = synchronized(lock) {
        refillLocked(clock())
        availableTokens
    }

    /**
     * Computes exponential backoff delay (in ms) for HTTP 429 / transient retries.
     * Honors an explicit [retryAfterSeconds] value from a `Retry-After` header when present.
     */
    fun computeBackoffMs(attempt: Int, retryAfterSeconds: Long? = null): Long {
        val safeAttempt = attempt.coerceAtLeast(0).coerceAtMost(10)
        val jitter = if (maxJitterMs > 0L) randomJitter(maxJitterMs).coerceIn(0L, maxJitterMs) else 0L

        if (retryAfterSeconds != null && retryAfterSeconds > 0L) {
            val headerMs = (retryAfterSeconds * 1_000L).coerceAtMost(MAX_RETRY_AFTER_MS)
            return headerMs + jitter
        }

        val expMs = (BASE_BACKOFF_MS * 2.0.pow(safeAttempt.toDouble())).toLong()
        return min(expMs, MAX_BACKOFF_MS) + jitter
    }

    /**
     * Convenience overload that parses a raw HTTP `Retry-After` header string.
     */
    fun computeBackoffMs(attempt: Int, retryAfterHeader: String?): Long =
        computeBackoffMs(attempt, parseRetryAfterSeconds(retryAfterHeader))

    private fun refillLocked(nowMs: Long) {
        val elapsedMs = (nowMs - lastRefillMs).coerceAtLeast(0L)
        if (elapsedMs > 0L) {
            val added = elapsedMs * refillRatePerMs
            availableTokens = min(capacity.toDouble(), availableTokens + added)
            lastRefillMs = nowMs
        }
    }

    companion object {
        const val DEFAULT_TOKENS_PER_MINUTE = 32
        const val DEFAULT_BURST_CAPACITY = 4
        const val DEFAULT_MAX_JITTER_MS = 120L
        const val BASE_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 32_000L
        const val MAX_RETRY_AFTER_MS = 60_000L

        /**
         * Process-wide shared rate limiter used by [com.jobpilot.app.automation.AiRouter]
         * and [com.jobpilot.app.automation.NvidiaNimClient].
         */
        val shared: AiRateLimiter by lazy { AiRateLimiter() }

        /**
         * Parses an integer-seconds HTTP `Retry-After` header value; returns `null` if blank or non-numeric.
         */
        fun parseRetryAfterSeconds(headerValue: String?): Long? {
            val trimmed = headerValue?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val seconds = trimmed.toLongOrNull() ?: return null
            return if (seconds > 0L) seconds else null
        }

        /**
         * Static exponential backoff helper delegating to [shared].
         */
        fun computeBackoffMs(attempt: Int, retryAfterSeconds: Long? = null): Long =
            shared.computeBackoffMs(attempt, retryAfterSeconds)
    }
}
