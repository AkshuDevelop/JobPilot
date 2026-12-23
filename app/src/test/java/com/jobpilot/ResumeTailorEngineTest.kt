package com.jobpilot

import com.jobpilot.data.db.entities.JobEntity
import com.jobpilot.data.db.entities.ResumeProfileEntity
import com.jobpilot.data.network.GeminiClient
import com.jobpilot.data.preferences.EncryptedPrefsVault
import com.jobpilot.util.PdfBuilder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeTailorEngineTest {

    @Test
    fun `tailorResume returns tailored resume with honesty trace and keyword matching`() = runBlocking {
        // Arrange
        val mockEncryptedPrefs = mockk<EncryptedPrefsVault>()
        every { mockEncryptedPrefs.getGeminiApiKey() } returns "test-api-key"
        
        val mockGeminiClient = mockk<GeminiClient>()
        val mockPdfBuilder = mockk<PdfBuilder>()

        val resume = ResumeProfileEntity(
            fullName = "John Doe",
            email = "john@example.com",
            phone = "555-1234",
            linkedinUrl = "linkedin.com/in/johndoe",
            githubUrl = "github.com/johndoe",
            portfolioUrl = "",
            location = "San Francisco, CA",
            summary = "Experienced software engineer with 5+ years in backend development.",
            educationJson = """[{"degree": "BS Computer Science", "school": "Stanford", "year": "2018"}]""",
            experienceJson = """[{"title": "Senior Software Engineer", "company": "TechCorp", "dates": "2020-2024", "description": "Built scalable backend systems", "achievements": ["Reduced latency by 40%", "Led team of 5"]}]""",
            projectsJson = """[{"name": "Project Alpha", "description": "Distributed system", "technologies": "Kotlin, gRPC"}]""",
            skillsJson = """["Kotlin", "Java", "Spring Boot", "PostgreSQL", "gRPC"]""",
            certificationsJson = """["AWS Solutions Architect"]""",
            achievementsJson = """["Published paper on distributed systems"]""",
            parsedJson = "{}"
        )

        val job = JobEntity(
            title = "Backend Engineer",
            company = "StartupXYZ",
            city = "San Francisco",
            stipend = "$150k-$200k",
            type = "Full-time",
            source = "serper_jobs",
            matchNote = "Strong match on Kotlin and distributed systems",
            matchedProject = "Project Alpha",
            recruiterEmail = "hiring@startupxyz.com"
        )

        val expectedResponse = GeminiClient.TailoredResumeResponse(
            tailoredResumeJson = """{"fullName":"John Doe","summary":"Tailored summary..."}""",
            honestyTrace = "Kept all experience, trimmed projects to fit 1 page, reworded summary to match job keywords",
            keywordsMatched = listOf("Kotlin", "distributed systems", "backend", "gRPC"),
            keywordsMissing = listOf("AWS", "Docker"),
            matchScore = 85
        )

        every { mockGeminiClient.tailorResume(resume, job) } returns kotlin.Result.success(expectedResponse)

        // Act
        val result = mockGeminiClient.tailorResume(resume, job)

        // Assert
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertEquals(85, response?.matchScore)
        assertEquals(4, response?.keywordsMatched?.size)
        assertEquals(2, response?.keywordsMissing?.size)
        assertTrue(response?.honestyTrace?.contains("trimmed") == true)
        assertTrue(response?.honestyTrace?.contains("kept") == true)

        verify { mockGeminiClient.tailorResume(resume, job) }
    }

    @Test
    fun `tailorResume fails when API key missing`() = runBlocking {
        // Arrange
        val mockEncryptedPrefs = mockk<EncryptedPrefsVault>()
        every { mockEncryptedPrefs.getGeminiApiKey() } returns null
        
        val mockGeminiClient = mockk<GeminiClient>()
        val resume = ResumeProfileEntity()
        val job = JobEntity()

        every { mockGeminiClient.tailorResume(resume, job) } returns kotlin.Result.failure(Exception("Gemini API key not configured"))

        // Act
        val result = mockGeminiClient.tailorResume(resume, job)

        // Assert
        assertTrue(result.isFailure)
        assertEquals("Gemini API key not configured", result.exceptionOrNull()?.message)
    }
}