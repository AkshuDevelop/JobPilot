package com.jobpilot.app

import com.jobpilot.app.automation.AiRouter
import com.jobpilot.app.automation.AiTaskProfile
import com.jobpilot.app.automation.EmailRecipientValidator
import com.jobpilot.app.automation.ResumeEntityLock
import com.jobpilot.app.automation.ai.AiRateLimiter
import com.jobpilot.app.automation.ai.BatchJobCandidate
import com.jobpilot.app.automation.ai.BatchJobScorer
import com.jobpilot.app.automation.ai.LruScoreCache
import com.jobpilot.app.automation.ai.RateLimitPermit
import com.jobpilot.app.automation.validation.AiClient
import com.jobpilot.app.automation.validation.BoundaryResult
import com.jobpilot.app.automation.validation.Clock
import com.jobpilot.app.automation.validation.DomBridge
import com.jobpilot.app.automation.validation.GmailClient
import com.jobpilot.app.automation.validation.GmailMessageSummary
import com.jobpilot.app.automation.validation.HttpBoundaryResponse
import com.jobpilot.app.automation.validation.HttpFetcher
import com.jobpilot.app.automation.validation.getOrElse
import com.jobpilot.app.automation.validation.map
import com.jobpilot.app.data.model.ProjectEntry
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.TailoredProject
import com.jobpilot.app.data.model.TailoredResumeOutput
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V26AiEngineTest {

    // --- (a) AiRateLimiter token-bucket pacing & 429 exponential backoff ---

    @Test
    fun aiRateLimiter_pacesAfterBurstAndAvoidsDoubleChargeWithPermit() = runTest {
        var nowMs = 0L
        val sleeps = mutableListOf<Long>()
        val limiter = AiRateLimiter(
            tokensPerMinute = 60, // 1 token per 1000ms
            capacity = 2,
            maxJitterMs = 0L,
            clock = { nowMs },
            sleeper = { ms ->
                sleeps += ms
                nowMs += ms
            }
        )

        assertEquals(0L, limiter.acquire()) // burst 1
        assertEquals(0L, limiter.acquire()) // burst 2
        assertEquals(1000L, limiter.acquire()) // paced
        assertEquals(1000L, limiter.acquire()) // paced
        assertEquals(listOf(1000L, 1000L), sleeps)

        // Calling acquireIfNeeded inside RateLimitPermit must NOT consume another token
        val waited = withContext(RateLimitPermit) { limiter.acquireIfNeeded() }
        assertEquals(0L, waited)
        assertEquals(listOf(1000L, 1000L), sleeps)

        // Full idle refill restores capacity
        nowMs += 5_000L
        assertEquals(2.0, limiter.availableTokensSnapshot(), 0.001)
    }

    @Test
    fun aiRateLimiter_exponentialBackoffAndRetryAfterHeader() {
        val limiter = AiRateLimiter(
            tokensPerMinute = 32,
            maxJitterMs = 100L,
            randomJitter = { 50L }
        )

        assertEquals(1_050L, limiter.computeBackoffMs(attempt = 0))
        assertEquals(2_050L, limiter.computeBackoffMs(attempt = 1))
        assertEquals(4_050L, limiter.computeBackoffMs(attempt = 2))
        // Capped at MAX_BACKOFF_MS (32_000) + jitter (50)
        assertEquals(32_050L, limiter.computeBackoffMs(attempt = 10))

        // Retry-After header takes precedence
        assertEquals(7_050L, limiter.computeBackoffMs(attempt = 0, retryAfterHeader = "7"))
        assertEquals(60_050L, limiter.computeBackoffMs(attempt = 0, retryAfterSeconds = 120L))
        assertNull(AiRateLimiter.parseRetryAfterSeconds("not-a-number"))
        assertNull(AiRateLimiter.parseRetryAfterSeconds("0"))
        assertEquals(12L, AiRateLimiter.parseRetryAfterSeconds(" 12 "))
        assertEquals(32, AiRateLimiter.DEFAULT_TOKENS_PER_MINUTE)
    }

    // --- (b) BatchJobScorer parsing, chunking, and URL+JD SHA-256 LRU cache ---

    @Test
    fun batchJobScorer_parsesCompactWrappedAndFencedJsonAndClampsScores() {
        val rawArray = """[{"id":1,"score":82,"reason":"Strong Kotlin fit"},{"id":"2","score":145,"reason":"Clamped"},{"id":3,"score":-5,"reason":"Floor"}]"""
        val parsed = BatchJobScorer.parseBatchScoresJson(rawArray)
        assertEquals(3, parsed.size)
        assertEquals(82 to "Strong Kotlin fit", parsed[1L])
        assertEquals(100 to "Clamped", parsed[2L])
        assertEquals(0 to "Floor", parsed[3L])

        val fenced = """
            ```json
            [{"id":10,"score":74,"reason":"Good Android overlap"}]
            ```
        """.trimIndent()
        assertEquals(mapOf(10L to (74 to "Good Android overlap")), BatchJobScorer.parseBatchScoresJson(fenced))

        val wrapped = """{"scores":[{"id":4,"score":91,"reason":"Direct match"}]}"""
        assertEquals(mapOf(4L to (91 to "Direct match")), BatchJobScorer.parseBatchScoresJson(wrapped))

        val withProse = """Here are the scores: [{"id":7,"score":66,"reason":"Partial fit"}] Thanks!"""
        assertEquals(mapOf(7L to (66 to "Partial fit")), BatchJobScorer.parseBatchScoresJson(withProse))

        assertTrue(BatchJobScorer.parseBatchScoresJson("").isEmpty())
        assertTrue(BatchJobScorer.parseBatchScoresJson("totally invalid").isEmpty())
    }

    @Test
    fun batchJobScorer_cacheKeyAndLruDedupePreventDoubleScoring() = runTest {
        val k1 = BatchJobScorer.cacheKey("https://Example.com/jobs/1/#apply", "Build Kotlin  apps")
        val k2 = BatchJobScorer.cacheKey("https://example.com/jobs/1", "Build Kotlin apps")
        val k3 = BatchJobScorer.cacheKey("https://example.com/jobs/1", "Build Rust systems")
        assertEquals("Normalized URL and whitespace should produce identical keys", k1, k2)
        assertNotEquals("Different JD must produce different SHA-256 cache key", k1, k3)

        // LRU eviction test (capacity 2)
        val lru = LruScoreCache(maxEntries = 2)
        lru.put("a", 80, "r1")
        lru.put("b", 70, "r2")
        // Touch "a" so "b" becomes least recently used
        assertEquals(80 to "r1", lru.get("a"))
        lru.put("c", 90, "r3")
        assertTrue(lru.contains("a"))
        assertFalse(lru.contains("b"))
        assertTrue(lru.contains("c"))

        // Batch dedupe test: 6 jobs on run 1 -> 1 LLM call; run 2 with 6 same + 1 new -> only 1 new job sent
        val scorer = BatchJobScorer(cache = LruScoreCache(maxEntries = 50), batchSize = 6)
        val initialJobs = (1L..6L).map { idx ->
            BatchJobCandidate(
                id = idx,
                title = "Android Intern $idx",
                company = "Acme $idx",
                location = "Remote",
                url = "https://acme.test/jobs/$idx",
                description = "Kotlin Compose Android role #$idx"
            )
        }
        val prompts = mutableListOf<String>()
        val firstScores = scorer.scoreJobs(initialJobs, "Kotlin, Jetpack Compose, Room") { _, prompt ->
            prompts += prompt
            Result.success(
                initialJobs.joinToString(",", "[", "]") {
                    """{"id":${it.id},"score":${70 + it.id},"reason":"match ${it.id}"}"""
                }
            )
        }
        assertEquals(1, prompts.size)
        assertEquals(6, firstScores.size)
        assertEquals(76 to "match 6", firstScores[6L])

        val newJob = BatchJobCandidate(
            id = 99L,
            title = "Mobile Dev Intern",
            company = "Beta",
            url = "https://beta.test/jobs/99",
            description = "Build Compose UI"
        )
        val secondScores = scorer.scoreJobs(initialJobs + newJob, "Kotlin, Jetpack Compose, Room") { _, prompt ->
            prompts += prompt
            Result.success("""[{"id":99,"score":88,"reason":"great fit"}]""")
        }
        assertEquals(2, prompts.size)
        assertFalse("Already cached job 1 must not be re-sent", prompts.last().contains("Acme 1"))
        assertTrue("Uncached job 99 must be sent", prompts.last().contains("Beta"))
        assertEquals(7, secondScores.size)
        assertEquals(88 to "great fit", secondScores[99L])
    }

    // --- AiTaskProfile & AiRouter JSON auto-repair ---

    @Test
    fun aiTaskProfileAndJsonAutoRepairContract() = runTest {
        assertEquals(0.0, AiTaskProfile.STRUCTURED_FAST.temperature, 0.0001)
        assertEquals(1536, AiTaskProfile.STRUCTURED_FAST.maxTokens)
        assertEquals(0.25, AiTaskProfile.REASONING.temperature, 0.0001)
        assertEquals(4096, AiTaskProfile.REASONING.maxTokens)

        assertTrue(AiRouter.isValidJsonPayload("""{"ok":true}"""))
        assertTrue(AiRouter.isValidJsonPayload("```json\n[{\"id\":1}]\n```"))
        assertFalse(AiRouter.isValidJsonPayload("Sorry, I cannot help with that."))
        assertFalse(AiRouter.isValidJsonPayload("{broken: json"))

        var repairCalls = 0
        val repaired = AiRouter.generateJsonWithRepair(
            primaryCall = { Result.success("{bad json") },
            repairCall = {
                repairCalls++
                Result.success("""{"fixed":true}""")
            },
            originalUserPrompt = "Return status object"
        )
        assertEquals(1, repairCalls)
        assertEquals("""{"fixed":true}""", repaired.getOrNull())

        var skippedRepairCalls = 0
        val alreadyValid = AiRouter.generateJsonWithRepair(
            primaryCall = { Result.success("""{"already":"valid"}""") },
            repairCall = {
                skippedRepairCalls++
                Result.success("""{"unused":true}""")
            },
            originalUserPrompt = "Return status object"
        )
        assertEquals(0, skippedRepairCalls)
        assertEquals("""{"already":"valid"}""", alreadyValid.getOrNull())
    }

    // --- (c) Boundaries.kt pure JVM fake implementation contract ---

    @Test
    fun boundaries_fakesImplementAllContractsWithoutAndroid() = runTest {
        val fakeClock = object : Clock {
            var time = 1_000L
            override fun nowMs(): Long = time
            override suspend fun sleepMs(durationMs: Long) { time += durationMs }
        }
        val fakeDom = object : DomBridge {
            override suspend fun evaluateJs(script: String): BoundaryResult<String> =
                BoundaryResult.Ok("evaluated:$script")
            override suspend fun captureCompactDom(): BoundaryResult<String> =
                BoundaryResult.Ok("""{"controls":[]}""")
            override suspend fun currentUrl(): BoundaryResult<String> =
                BoundaryResult.Ok("https://jobs.example/apply")
        }
        val fakeHttp = object : HttpFetcher {
            override suspend fun get(url: String, headers: Map<String, String>): BoundaryResult<HttpBoundaryResponse> =
                BoundaryResult.Ok(HttpBoundaryResponse(200, "ok"))
            override suspend fun post(
                url: String,
                body: String,
                contentType: String,
                headers: Map<String, String>
            ): BoundaryResult<HttpBoundaryResponse> =
                BoundaryResult.Err("HTTP_429", "Rate limited", retryable = true)
        }
        val fakeGmail = object : GmailClient {
            override suspend fun listRecentMessages(
                query: String,
                maxResults: Int,
                includeSpamTrash: Boolean
            ): BoundaryResult<List<GmailMessageSummary>> =
                BoundaryResult.Ok(
                    listOf(GmailMessageSummary("m1", "t1", "hr@acme.io", "Interview", "Let's chat"))
                )
            override suspend fun sendMessage(to: String, subject: String, body: String): BoundaryResult<String> =
                BoundaryResult.Ok("sent-1")
        }
        val fakeAi = object : AiClient {
            override suspend fun generateJson(
                systemPrompt: String,
                userPrompt: String,
                temperature: Double,
                maxTokens: Int
            ): BoundaryResult<String> =
                BoundaryResult.Ok("""{"score":90}""")
            override suspend fun generateText(
                systemPrompt: String,
                userPrompt: String,
                temperature: Double,
                maxTokens: Int
            ): BoundaryResult<String> =
                BoundaryResult.Ok("Ready to send")
        }

        fakeClock.sleepMs(250L)
        assertEquals(1_250L, fakeClock.nowMs())
        assertEquals("https://jobs.example/apply", fakeDom.currentUrl().getOrNull())
        assertEquals(200, fakeHttp.get("https://a.test").map { it.code }.getOrNull())
        val err = fakeHttp.post("https://a.test", "{}").errorOrNull()
        assertEquals("HTTP_429", err?.code)
        assertTrue(err?.retryable == true)
        assertEquals("fallback", fakeHttp.post("https://a.test", "{}").map { it.body }.getOrElse { "fallback" })
        assertEquals(1, fakeGmail.listRecentMessages("from:hr").getOrNull()?.size)
        assertEquals("sent-1", fakeGmail.sendMessage("hr@acme.io", "Hi", "Body").getOrNull())
        assertEquals("""{"score":90}""", fakeAi.generateJson("sys", "usr").getOrNull())
        assertEquals("Ready to send", fakeAi.generateText("sys", "usr").getOrNull())
    }

    // --- (d) Rattle output contracts: EmailRecipientValidator & ResumeEntityLock ---

    @Test
    fun rattleContracts_emailValidatorBlocksNoiseAndEntityLockFixesJobPlot() {
        assertTrue(EmailRecipientValidator.isBlocked("hr@internshala.com"))
        assertTrue(EmailRecipientValidator.isBlocked("jobs@naukri.com"))
        assertTrue(EmailRecipientValidator.isBlocked("complaints@company.io"))
        assertTrue(EmailRecipientValidator.isBlocked("noreply@company.io"))
        assertFalse(EmailRecipientValidator.isBlocked("meera@company.io"))

        val master = ResumeProfileData(
            fullName = "Akshat Kumar",
            email = "akshat@example.com",
            projects = listOf(
                ProjectEntry(
                    title = "JobPilot",
                    techStack = "Kotlin, Jetpack Compose, Room",
                    link = "https://github.com/AkshuDevelop/JobPilot",
                    bullets = listOf("Built JobPilot automated Android job assistant.")
                ),
                ProjectEntry(
                    title = "PeerLink",
                    techStack = "Kotlin, WebRTC",
                    link = "https://github.com/AkshuDevelop/PeerLink",
                    bullets = listOf("Shipped PeerLink peer-to-peer calling.")
                )
            )
        )
        val lock = ResumeEntityLock.buildLock(master)
        assertEquals(2, lock.projects.size)

        val tailored = TailoredResumeOutput(
            fullName = "Akshat Kumar",
            email = "akshat@example.com",
            summary = "Creator of JobPlot Android automation.",
            projects = listOf(
                TailoredProject(
                    title = "JobPlot",
                    techStack = "WrongStack",
                    link = "https://evil.example",
                    bullets = listOf("Engineered JobPlot with Kotlin and Room.")
                ),
                TailoredProject(
                    title = "PeerLink",
                    techStack = "Kotlin, WebRTC",
                    link = "https://github.com/AkshuDevelop/PeerLink",
                    bullets = listOf("Built PeerLink with WebRTC.")
                )
            )
        )

        val (locked, audit) = ResumeEntityLock.verifyAndLockTailoredResume(tailored, lock)
        // Zero project deletion
        assertEquals(2, locked.projects.size)
        assertEquals(2, lock.projects.size)
        // Typo correction: JobPlot -> JobPilot in summary, title, and bullets
        assertTrue(locked.summary.contains("JobPilot"))
        assertFalse(locked.summary.contains("JobPlot"))
        assertEquals("JobPilot", locked.projects[0].title)
        assertEquals("https://github.com/AkshuDevelop/JobPilot", locked.projects[0].link)
        assertEquals("Kotlin, Jetpack Compose, Room", locked.projects[0].techStack)
        assertTrue(locked.projects[0].bullets.first().contains("JobPilot"))
        assertFalse(locked.projects[0].bullets.first().contains("JobPlot"))
        assertTrue(audit.isNotEmpty())
    }
}
