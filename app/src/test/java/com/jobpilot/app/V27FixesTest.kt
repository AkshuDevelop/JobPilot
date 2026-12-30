package com.jobpilot.app

import com.jobpilot.app.automation.AiTaskProfile
import com.jobpilot.app.automation.ApplicationBundleGenerator
import com.jobpilot.app.automation.NvidiaNimClient
import com.jobpilot.app.automation.SmartApplyModalHelper
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ProjectEntry
import com.jobpilot.app.data.model.ResumeProfileData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V27FixesTest {

    @Test
    fun nvidiaRequest_disablesThinkingForStructuredFastAndRaisesMaxTokens() {
        assertEquals(1536, AiTaskProfile.STRUCTURED_FAST.maxTokens)
        assertFalse(AiTaskProfile.STRUCTURED_FAST.enableThinking)
        assertEquals(4096, AiTaskProfile.REASONING.maxTokens)

        val body = NvidiaNimClient.buildChatRequestJson(
            model = NvidiaNimClient.DEFAULT_MODEL,
            systemPrompt = "Return JSON",
            userPrompt = "Hi",
            temperature = AiTaskProfile.STRUCTURED_FAST.temperature,
            maxTokens = AiTaskProfile.STRUCTURED_FAST.maxTokens,
            useJsonObjectFormat = true,
            disableThinking = !AiTaskProfile.STRUCTURED_FAST.enableThinking
        )
        assertTrue(body.contains("\"chat_template_kwargs\""))
        assertTrue(body.contains("\"enable_thinking\":false"))
        assertTrue(body.contains("\"max_tokens\":1536"))
    }

    @Test
    fun nvidiaExtractor_fallsBackToReasoningContentJsonWhenContentNull() {
        val raw = """
            {
              "choices": [{
                "message": {
                  "content": null,
                  "reasoning_content": "Thinking about it... {\"status\":\"ok\",\"actions\":[]}"
                }
              }]
            }
        """.trimIndent()
        assertEquals("{\"status\":\"ok\",\"actions\":[]}", NvidiaNimClient.extractMessageText(raw))
    }

    @Test
    fun nvidiaModels_pinsVerifiedModelsAndFiltersBrokenPreviews() {
        val raw = """
            {
              "data": [
                {"id":"nvidia/nemotron-3-ultra-550b-a55b","owned_by":"nvidia"},
                {"id":"moonshotai/kimi-k3.1-pro","owned_by":"moonshot"},
                {"id":"nvidia/nemotron-3.5-super-vl-120b-a12b","owned_by":"nvidia"},
                {"id":"nvidia/nemotron-3-nano-omni-30b-a3b-reasoning","owned_by":"nvidia"},
                {"id":"nvidia/nemotron-3.5-lightning-30b-a3b","owned_by":"nvidia"}
              ]
            }
        """.trimIndent()
        val models = NvidiaNimClient.parseModelsResponse(raw)
        assertEquals(NvidiaNimClient.DEFAULT_MODEL, models[0].id)
        assertEquals(NvidiaNimClient.BACKUP_MODEL, models[1].id)
        assertEquals(NvidiaNimClient.FALLBACK_MODEL, models[2].id)
        assertFalse(models.any { it.id.contains("nemotron-3-ultra-550b-a55b") })
        assertFalse(models.any { it.id.contains("kimi-k3.1-pro") })
    }

    @Test
    fun applicationBundle_deterministicFallbackPreservesAndReordersAllProjects() {
        val job = JobEntity(
            normalizedUrlHash = "hash1",
            title = "Android Engineer Intern",
            company = "Acme",
            location = "Delhi",
            source = "LinkedIn",
            url = "https://www.linkedin.com/jobs/view/123456",
            description = "Kotlin Jetpack Compose Room Android app development"
        )
        val master = ResumeProfileData(
            fullName = "akshat kumar",
            email = "akshatkumarjha2005@gmail.com",
            projects = listOf(
                ProjectEntry(title = "VidConvert", techStack = "Python FFmpeg", bullets = listOf("Converted videos")),
                ProjectEntry(title = "JobPilot", techStack = "Kotlin Jetpack Compose Room", bullets = listOf("Built Android job app"))
            )
        )
        val bundle = ApplicationBundleGenerator.buildDeterministicFallbackBundle(job, master)
        assertEquals(2, bundle.tailoredResume.projects.size)
        assertEquals("JobPilot", bundle.tailoredResume.projects.first().title)
        assertTrue(bundle.coldEmailSubject.isNotBlank())
        assertTrue(bundle.linkedinDm.isNotBlank())
        assertTrue(bundle.coverNote.isNotBlank())
    }

    @Test
    fun smartApply_dataTransferUploadJsContainsFileAndChangeEvents() {
        val js = SmartApplyModalHelper.buildDataTransferUploadJs("JVBERi0=", "Akshat_Kumar_Resume.pdf", 4)
        assertTrue(js.contains("new DataTransfer()"))
        assertTrue(js.contains("new File("))
        assertTrue(js.contains("application/pdf"))
        assertTrue(js.contains("input.files = dt.files"))
        assertTrue(js.contains("Akshat_Kumar_Resume.pdf"))
        assertTrue(js.contains("data-jp-idx=\\\"4\\\"") || js.contains("data-jp-idx=\"4\""))
    }
}
