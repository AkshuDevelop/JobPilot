package com.jobpilot.app

import com.jobpilot.app.data.model.CertificationEntry
import com.jobpilot.app.data.model.EducationEntry
import com.jobpilot.app.data.model.ExperienceEntry
import com.jobpilot.app.data.model.GeminiEvaluationResult
import com.jobpilot.app.data.model.KeywordAnalysis
import com.jobpilot.app.data.model.ProjectEntry
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.RoleMode
import com.jobpilot.app.data.model.SkillCategoryLine
import com.jobpilot.app.data.model.TailoredExperience
import com.jobpilot.app.data.model.TailoredProject
import com.jobpilot.app.data.model.TailoredResumeOutput
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeTailorModelsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun resumeProfileData_roundTrip() {
        val original = ResumeProfileData(
            fullName = "Aarav Sharma",
            email = "aarav@example.com",
            phone = "+91-9876543210",
            location = "Noida, India",
            linkedIn = "https://linkedin.com/in/aaravsharma",
            github = "https://github.com/aaravsharma",
            portfolio = "https://aarav.dev",
            summary = "Android and Kotlin developer focused on offline-first mobile apps.",
            education = listOf(
                EducationEntry(
                    institution = "DTU",
                    degree = "B.Tech in Computer Science",
                    location = "Delhi",
                    dateRange = "2022 - 2026",
                    gpa = "8.7/10",
                    highlights = listOf("Relevant Coursework: DSA, OS, DBMS")
                )
            ),
            experiences = listOf(
                ExperienceEntry(
                    role = "Android Intern",
                    company = "Acme Tech",
                    location = "Remote",
                    dateRange = "May 2025 - Jul 2025",
                    bullets = listOf("Built Jetpack Compose screens reducing UI jank by 25%")
                )
            ),
            projects = listOf(
                ProjectEntry(
                    title = "PocketNotes",
                    techStack = "Kotlin, Room, Compose",
                    link = "https://github.com/aaravsharma/pocketnotes",
                    dateRange = "2025",
                    bullets = listOf("Implemented encrypted local note sync with WorkManager")
                )
            ),
            skills = listOf(
                SkillCategoryLine(category = "Languages", skills = "Kotlin, Java, SQL"),
                SkillCategoryLine(category = "Android", skills = "Jetpack Compose, Room, WorkManager")
            ),
            certifications = listOf(
                CertificationEntry(
                    name = "Associate Android Developer",
                    issuer = "Google",
                    date = "2025",
                    credentialUrl = "https://example.com/cert"
                )
            )
        )

        val encoded = json.encodeToString(ResumeProfileData.serializer(), original)
        val decoded = json.decodeFromString(ResumeProfileData.serializer(), encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun tailoredResumeOutput_roundTrip() {
        val original = TailoredResumeOutput(
            fullName = "Aarav Sharma",
            contactLine = "aarav@example.com | +91-9876543210 | Noida, India",
            email = "aarav@example.com",
            phone = "+91-9876543210",
            location = "Noida, India",
            linkedIn = "https://linkedin.com/in/aaravsharma",
            github = "https://github.com/aaravsharma",
            portfolio = "",
            roleMode = RoleMode.INTERN_FRESHER,
            summary = "",
            education = listOf(
                EducationEntry(institution = "DTU", degree = "B.Tech CS", dateRange = "2022 - 2026")
            ),
            experiences = listOf(
                TailoredExperience(
                    role = "Android Intern",
                    company = "Acme Tech",
                    location = "Remote",
                    dateRange = "May 2025 - Jul 2025",
                    bullets = listOf("Shipped offline-first caching layer using Room and Coroutines")
                )
            ),
            projects = listOf(
                TailoredProject(
                    title = "JobPilot",
                    techStack = "Kotlin, Compose, Room, OkHttp",
                    link = "https://github.com/aaravsharma/jobpilot",
                    bullets = listOf("Automated job post deduplication using SHA-256 URL hashing")
                )
            ),
            skillLines = listOf(
                SkillCategoryLine(category = "Core", skills = "Kotlin, Jetpack Compose, Room")
            ),
            certifications = emptyList(),
            antiSlopNotes = listOf("Removed generic buzzwords; verified Room/Compose against project bullets.")
        )

        val encoded = json.encodeToString(TailoredResumeOutput.serializer(), original)
        val decoded = json.decodeFromString(TailoredResumeOutput.serializer(), encoded)

        assertEquals(original, decoded)
        assertEquals(RoleMode.INTERN_FRESHER, decoded.roleMode)
    }

    @Test
    fun geminiEvaluationResult_roundTripAndUnknownKeysIgnored() {
        val original = GeminiEvaluationResult(
            matchScore = 84,
            matchRationale = "Strong Kotlin, Compose, and Room match for Android Intern role.",
            roleMode = RoleMode.INTERN_FRESHER,
            isRemote = true,
            isNcr = false,
            redFlags = listOf("No salary range listed"),
            keywordAnalysis = KeywordAnalysis(
                mustHaveMatched = listOf("Kotlin", "Jetpack Compose"),
                preferredMatched = listOf("Room", "WorkManager"),
                verbPhrasesMatched = listOf("built offline-first screens"),
                genuineGaps = listOf("GraphQL"),
                benchmarkSources = listOf("https://example.com/job/1")
            ),
            tailoredResume = TailoredResumeOutput(
                fullName = "Aarav Sharma",
                roleMode = RoleMode.INTERN_FRESHER
            ),
            changeLog = listOf("Prioritized Education above Experience for INTERN_FRESHER mode"),
            emailSubject = "Application: Android Developer Intern - Aarav Sharma",
            emailBody = "Hi Hiring Team,\nPlease find my resume attached.",
            emailTo = "jobs@example.com",
            contactName = "Priya",
            referralDraftSubject = "Quick referral question - Android Intern",
            referralDraftBody = "Hi Priya, I applied to the Android Intern role and would appreciate any tips."
        )

        val encoded = json.encodeToString(GeminiEvaluationResult.serializer(), original)
        val decoded = json.decodeFromString(GeminiEvaluationResult.serializer(), encoded)

        assertEquals(original, decoded)
        assertTrue(decoded.isRemote)
        assertFalse(decoded.isNcr)

        val withExtraField = encoded.dropLast(1) + ""","extraUnknownField":"ignored"}"""
        val decodedWithExtra = json.decodeFromString(GeminiEvaluationResult.serializer(), withExtraField)
        assertEquals(84, decodedWithExtra.matchScore)
        assertEquals(listOf("GraphQL"), decodedWithExtra.keywordAnalysis.genuineGaps)
    }
}
