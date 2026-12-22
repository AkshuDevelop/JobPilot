package com.jobpilot.app

import com.jobpilot.app.automation.NvidiaNimClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NvidiaNimClientTest {

    @Test
    fun parseModelsResponse_filtersNonChatModelsAndPinsNemotronFirst() {
        val rawJson = """
            {
              "object": "list",
              "data": [
                {"id": "nvidia/nv-embedqa-e5-v5", "owned_by": "nvidia"},
                {"id": "nvidia/llama-3.2-nv-rerankqa-1b-v2", "owned_by": "nvidia"},
                {"id": "nvidia/llama-3.1-nemoguard-8b-content-safety", "owned_by": "nvidia"},
                {"id": "meta/llama-3.3-70b-instruct", "owned_by": "meta"},
                {"id": "nvidia/llama-3.3-nemotron-super-49b-v1.5", "owned_by": "nvidia"},
                {"id": "stabilityai/stable-diffusion-xl", "owned_by": "stabilityai"},
                {"id": "nvidia/nemotron-mini-4b-instruct", "owned_by": "nvidia"}
              ]
            }
        """.trimIndent()

        val models = NvidiaNimClient.parseModelsResponse(rawJson)
        val ids = models.map { it.id }

        assertFalse("nvidia/nv-embedqa-e5-v5" in ids)
        assertFalse("nvidia/llama-3.2-nv-rerankqa-1b-v2" in ids)
        assertFalse("nvidia/llama-3.1-nemoguard-8b-content-safety" in ids)
        assertFalse("stabilityai/stable-diffusion-xl" in ids)

        assertTrue("meta/llama-3.3-70b-instruct" in ids)
        assertTrue("nvidia/llama-3.3-nemotron-super-49b-v1.5" in ids)
        assertTrue("nvidia/nemotron-mini-4b-instruct" in ids)

        // Nemotron models should be pinned at the top and marked recommended
        assertTrue(models.first().id.contains("nemotron", ignoreCase = true))
        assertTrue(models.first().isRecommended)
        assertEquals("nvidia/llama-3.3-nemotron-super-49b-v1.5", models.first().id)
    }
}
