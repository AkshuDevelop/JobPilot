package com.jobpilot.app

import com.jobpilot.app.automation.AiTaskProfile
import com.jobpilot.app.automation.BatchExecutionDiff
import com.jobpilot.app.automation.SmartApplyAgent
import com.jobpilot.app.automation.SmartApplyController
import com.jobpilot.app.automation.SmartApplyModalHelper
import com.jobpilot.app.automation.SmartApplyPlaybook
import com.jobpilot.app.automation.validation.AiClient
import com.jobpilot.app.automation.validation.BoundaryResult
import com.jobpilot.app.automation.validation.Clock
import com.jobpilot.app.automation.validation.DomBridge
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ApplicantProfile
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class V26SmartApplyFixtureTest {

    @Test
    fun formatCompactPrompt_stripsNoiseAndStaysUnder4000Chars() {
        val base64Blob = "data:image/png;base64," + "A".repeat(2500)
        val noisyHtml = buildString {
            append("<script>window.__BIG__ = '").append("x".repeat(1200)).append("';</script>")
            append("<style>.hero{background:url(").append(base64Blob).append(");}</style>")
            append("<svg viewBox='0 0 100 100'><path d='M0 0 L100 100'/></svg>")
            append("<img src='").append(base64Blob).append("'/>")
            append("<input name='email' placeholder='Email'/>")
        }
        val manyControls = (0 until 55).joinToString(",") { i ->
            """{"idx":$i,"tag":"input","type":"text","role":"textbox","label":"Question field number $i with extra descriptive wording","value":"","required":true,"options":["Option Alpha","Option Beta","Option Gamma","Option Delta","Option Epsilon","Option Zeta","Option Eta"]}"""
        }
        val bloatedSnapshot = """
            {
              "url": "https://careers.example.com/apply/123",
              "pageHash": "https://careers.example.com/apply/123|55|Apply",
              "validationErrors": ["Phone number is required"],
              "hasLoginOrCaptcha": false,
              "hasVisibleFinalSubmit": false,
              "hasVisibleNextOrApply": true,
              "formHtmlSummary": ${JsonPrimitive(noisyHtml)},
              "visibleTextSnippet": "Apply for Software Engineer Intern ${"lorem ipsum ".repeat(80)}",
              "interactiveElements": [$manyControls]
            }
        """.trimIndent()

        assertTrue("Fixture must start bloated (>4000 chars)", bloatedSnapshot.length > 4000)

        val compact = SmartApplyAgent.formatCompactPrompt(bloatedSnapshot, maxChars = 4000)
        assertTrue("Compact DOM must stay <= 4000 chars (got ${compact.length})", compact.length <= 4000)
        assertFalse("Must strip <script>", compact.contains("<script", ignoreCase = true))
        assertFalse("Must strip <style>", compact.contains("<style", ignoreCase = true))
        assertFalse("Must strip <svg>", compact.contains("<svg", ignoreCase = true))
        assertFalse("Must strip base64 image data URI", compact.contains("data:image/", ignoreCase = true))
        assertTrue("Must preserve url", compact.contains("https://careers.example.com/apply/123"))
        assertTrue("Must preserve validationErrors", compact.contains("Phone number is required"))
        assertTrue("Must preserve compact controls key", compact.contains("\"controls\""))
        assertTrue("Compact controls must remain parseable", SmartApplyAgent.extractDomElementCount(compact) > 0)
    }

    @Test
    fun formatCompactPrompt_handlesEmptyAndNonJsonInput() {
        assertEquals("", SmartApplyAgent.formatCompactPrompt(""))
        val longPlain = "x".repeat(5000)
        assertEquals(4000, SmartApplyAgent.formatCompactPrompt(longPlain, maxChars = 4000).length)
    }

    @Test
    fun captureCompactDomJs_containsNoiseStrippingAndCompactSchema() {
        val js = SmartApplyController.CAPTURE_COMPACT_DOM_JS
        assertTrue(js.contains("<script"))
        assertTrue(js.contains("<style"))
        assertTrue(js.contains("<svg"))
        assertTrue(js.contains("data:image"))
        assertTrue(js.contains("validationErrors"))
        assertTrue(js.contains("hasLoginOrCaptcha"))
        assertTrue(js.contains("hasVisibleFinalSubmit"))
        assertTrue(js.contains("hasVisibleNextOrApply"))
        assertTrue(js.contains("pageHash"))
        assertTrue(js.contains("shadowRoot"))
        assertTrue(js.contains("iframe"))
        assertTrue(js.contains("controls"))
        assertTrue(js.contains("MAX_CHARS"))
    }

    @Test
    fun parseActionsJson_parsesBatchedPlanIncludingCheckAndUploadResume() {
        val raw = """
            ```json
            {
              "actions": [
                {"type":"fill","idx":0,"value":"Akshay","reason":"First name"},
                {"type":"select_option","idx":2,"value":"India","reason":"Country"},
                {"type":"check","idx":4,"value":"true","reason":"Agree to terms"},
                {"type":"upload_resume","idx":5,"value":"","reason":"Upload tailored PDF"},
                {"type":"click","idx":9,"value":"","reason":"Click Next"}
              ]
            }
            ```
        """.trimIndent()

        val actions = SmartApplyAgent.parseActionsJson(raw)
        assertEquals(5, actions.size)
        assertEquals("fill", actions[0].type)
        assertEquals("select_option", actions[1].type)
        assertEquals("check", actions[2].type)
        assertEquals("attach_pdf", SmartApplyPlaybook.normalizeActionType(actions[3].type))
        assertEquals("click", actions[4].type)
        assertEquals(9, actions[4].idx)
    }

    @Test
    fun batchExecutionDiff_toSummary_returnsCrispThreeToFiveLineDiff() {
        val clean = BatchExecutionDiff(
            filled = 4,
            selected = 1,
            checked = 1,
            clicked = 1,
            uploaded = 1,
            missed = 0
        ).toSummary()
        val cleanLines = clean.lines()
        assertTrue("Expected 3-5 lines, got ${cleanLines.size}: $clean", cleanLines.size in 3..5)
        assertTrue(clean.contains("Applied: 8"))
        assertTrue(clean.contains("Missed: 0"))
        assertTrue(clean.contains("filled=4"))
        assertTrue(clean.contains("selected=1"))
        assertTrue(clean.contains("checked=1"))
        assertTrue(clean.contains("uploaded=1"))
        assertTrue(clean.contains("clicked=1"))

        val partial = BatchExecutionDiff(
            filled = 2,
            selected = 0,
            checked = 1,
            clicked = 0,
            uploaded = 0,
            missed = 2
        ).toSummary()
        val partialLines = partial.lines()
        assertTrue("Expected 3-5 lines, got ${partialLines.size}: $partial", partialLines.size in 3..5)
        assertTrue(partial.contains("partial"))
    }

    @Test
    fun parseBatchDiffSummary_formatsExpectedCounts() {
        assertEquals(
            "Filled 4, Selected 1, Clicked 1",
            SmartApplyAgent.parseBatchDiffSummary(
                actionsExecuted = 6,
                filled = 4,
                selected = 1,
                checked = 0,
                clicked = 1,
                missed = 0
            )
        )
        assertEquals(
            "Filled 2, Checked 1, Missed 1",
            SmartApplyAgent.parseBatchDiffSummary(
                actionsExecuted = 3,
                filled = 2,
                selected = 0,
                checked = 1,
                clicked = 0,
                missed = 1
            )
        )
        assertEquals(
            "No changes",
            SmartApplyAgent.parseBatchDiffSummary(0, 0, 0, 0, 0, 0)
        )
        assertEquals(
            "Executed 2 action(s)",
            SmartApplyAgent.parseBatchDiffSummary(2, 0, 0, 0, 0, 0)
        )
    }

    @Test
    fun validationErrorsAndRequiredFields_workOnCompactControlsSchema() {
        val compactWithUnfilledReqAndErrors = """
            {
              "url": "https://jobs.example.com/step-2",
              "pageHash": "h1",
              "validationErrors": ["College name is required", "Please confirm work authorization"],
              "hasLoginOrCaptcha": false,
              "hasVisibleFinalSubmit": true,
              "hasVisibleNextOrApply": false,
              "controls": [
                {"id":0,"tag":"input","role":"","label":"College","type":"text","req":true},
                {"id":1,"tag":"input","role":"","label":"Terms","type":"checkbox","chk":false,"req":true},
                {"id":2,"tag":"button","role":"button","label":"Submit application","type":"submit"}
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf("College name is required", "Please confirm work authorization"),
            SmartApplyAgent.extractValidationErrors(compactWithUnfilledReqAndErrors)
        )
        assertEquals(3, SmartApplyAgent.extractDomElementCount(compactWithUnfilledReqAndErrors))
        assertTrue(SmartApplyAgent.hasVisibleFinalSubmit(compactWithUnfilledReqAndErrors))
        assertTrue(SmartApplyAgent.hasUnfilledRequiredFields(compactWithUnfilledReqAndErrors))
        assertFalse(SmartApplyAgent.isConfirmationPage(compactWithUnfilledReqAndErrors))

        val compactReady = """
            {
              "url": "https://jobs.example.com/confirm",
              "confirmed": true,
              "controls": [
                {"id":0,"tag":"input","role":"","label":"College","type":"text","val":"IIT","req":true}
              ]
            }
        """.trimIndent()
        assertFalse(SmartApplyAgent.hasUnfilledRequiredFields(compactReady))
        assertTrue(SmartApplyAgent.isConfirmationPage(compactReady))
    }

    @Test
    fun smartApplyWebView_preservesPopupSafetyAndFullTeardown() {
        assertNull(SmartApplyModalHelper.sanitizePopupUrl("javascript:alert(1)"))
        assertNull(SmartApplyModalHelper.sanitizePopupUrl("intent://open"))
        assertEquals(
            "https://jobs.lever.co/acme/apply",
            SmartApplyModalHelper.sanitizePopupUrl("https://jobs.lever.co/acme/apply")
        )

        val file = File("src/main/java/com/jobpilot/app/automation/SmartApplyWebView.kt")
        assertTrue("SmartApplyWebView.kt must exist", file.exists())
        val codeOnly = file.readLines()
            .filterNot { it.trimStart().startsWith("//") || it.trimStart().startsWith("*") }
            .joinToString("\n")

        val selfAssignPattern = Regex("""transport\.webView\s*=\s*(view|parentWebView|this)\b""")
        assertFalse(
            "Must NEVER assign parent WebView to transport.webView",
            selfAssignPattern.containsMatchIn(codeOnly)
        )
        assertTrue("Must call stopLoading() in teardown", codeOnly.contains("stopLoading()"))
        assertTrue("Must load about:blank in teardown", codeOnly.contains("""loadUrl("about:blank")"""))
        assertTrue("Must call clearHistory() in teardown", codeOnly.contains("clearHistory()"))
        assertTrue("Must call removeAllViews() in teardown", codeOnly.contains("removeAllViews()"))
        assertTrue("Must call destroy() in teardown", codeOnly.contains("destroy()"))
        assertTrue("Must preserve onShowFileChooser", codeOnly.contains("onShowFileChooser"))
        assertTrue("Must preserve sanitizePopupUrl", codeOnly.contains("sanitizePopupUrl"))
    }

    @Test
    fun planStepActions_usesStructuredFastProfileAndFakeBoundaries() = runBlocking {
        val capturedTemps = mutableListOf<Double>()
        val capturedMaxTokens = mutableListOf<Int>()
        val capturedPrompts = mutableListOf<String>()
        var sleeps = mutableListOf<Long>()
        var domCalls = 0

        val fakeDom = object : DomBridge {
            override suspend fun evaluateJs(script: String) = BoundaryResult.Ok("true")
            override suspend fun captureCompactDom(): BoundaryResult<String> {
                domCalls++
                return BoundaryResult.Ok(
                    """{"url":"https://jobs.example.com/apply","validationErrors":["Email is required"],"controls":[{"id":0,"tag":"input","label":"Email","type":"email","req":true}]}"""
                )
            }
            override suspend fun currentUrl() = BoundaryResult.Ok("https://jobs.example.com/apply")
        }

        val fakeClock = object : Clock {
            override fun nowMs(): Long = 1_700_000_000_000L
            override suspend fun sleepMs(durationMs: Long) {
                sleeps += durationMs
            }
        }

        val fakeAi = object : AiClient {
            private var callCount = 0
            override suspend fun generateJson(
                systemPrompt: String,
                userPrompt: String,
                temperature: Double,
                maxTokens: Int
            ): BoundaryResult<String> {
                callCount++
                capturedTemps += temperature
                capturedMaxTokens += maxTokens
                capturedPrompts += userPrompt
                return if (callCount == 1) {
                    BoundaryResult.Ok("{}")
                } else {
                    BoundaryResult.Ok(
                        """{"actions":[{"type":"fill","idx":0,"value":"dev@example.com","reason":"Fill required email"}]}"""
                    )
                }
            }

            override suspend fun generateText(
                systemPrompt: String,
                userPrompt: String,
                temperature: Double,
                maxTokens: Int
            ): BoundaryResult<String> = BoundaryResult.Err("unused", "not expected")
        }

        val job = JobEntity(
            normalizedUrlHash = "hash-1",
            title = "Android Intern",
            company = "Acme",
            location = "Remote",
            source = "Direct",
            url = "https://jobs.example.com/apply",
            description = "Build Android apps with Kotlin"
        )
        val profile = ApplicantProfile(email = "dev@example.com")

        val result = SmartApplyAgent.planStepActions(
            domBridge = fakeDom,
            aiClient = fakeAi,
            clock = fakeClock,
            step = 1,
            maxSteps = 25,
            snapshotJson = """{"url":"https://jobs.example.com/apply","validationErrors":["Email is required"],"controls":[{"id":0,"tag":"input","label":"Email","type":"email","req":true}]}""",
            job = job,
            profile = profile,
            resume = null,
            realName = "Akshay",
            history = emptyList(),
            validationErrors = listOf("Email is required")
        )

        assertTrue("Expected Ok result from planStepActions", result is BoundaryResult.Ok)
        val actions = (result as BoundaryResult.Ok).value
        assertEquals(1, actions.size)
        assertEquals("fill", actions[0].type)
        assertEquals("dev@example.com", actions[0].value)

        // Verify retry waited via injected Clock and re-captured via DomBridge
        assertEquals(listOf(700L), sleeps)
        assertEquals(1, domCalls)

        // Verify every AI call used AiTaskProfile.STRUCTURED_FAST parameters
        assertEquals(2, capturedTemps.size)
        capturedTemps.forEach { assertEquals(AiTaskProfile.STRUCTURED_FAST.temperature, it, 0.0001) }
        capturedMaxTokens.forEach { assertEquals(AiTaskProfile.STRUCTURED_FAST.maxTokens, it) }

        // Verify inline validation errors are placed at the top of the prompt
        assertTrue(
            "Validation error priority block must lead the prompt",
            capturedPrompts.first().startsWith("=== FIX THESE VALIDATION ERRORS FIRST ===")
        )
    }
}
