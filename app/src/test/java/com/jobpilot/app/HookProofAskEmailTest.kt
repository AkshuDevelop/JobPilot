package com.jobpilot.app

import com.jobpilot.app.automation.EmailDraftBuilder
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ProjectEntry
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.SkillCategoryLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HookProofAskEmailTest {

    private val sampleResume = ResumeProfileData(
        fullName = "Riya Nair",
        email = "riya.nair@example.com",
        projects = listOf(
            ProjectEntry(
                title = "PocketNotes",
                techStack = "Kotlin, Jetpack Compose, Room",
                bullets = listOf("Shipped an offline-first Android notes app with WorkManager sync")
            )
        ),
        skills = listOf(
            SkillCategoryLine(category = "Mobile", skills = "Kotlin, Jetpack Compose, Room")
        )
    )

    private val androidJob = JobEntity(
        normalizedUrlHash = "hash123",
        title = "Android Developer Intern",
        company = "Razorpay",
        location = "Bangalore",
        source = "Greenhouse",
        url = "https://boards.greenhouse.io/razorpay/jobs/1",
        description = "We need an intern experienced in Kotlin, Jetpack Compose, Room, and offline-first mobile apps.",
        contactName = "Meera Kulkarni"
    )

    @Test
    fun hookProofAskEmail_isShortAndSubjectUnder50Chars() {
        val (subject, body) = EmailDraftBuilder.buildHookProofAskEmail(
            job = androidJob,
            resume = sampleResume,
            fallbackName = "Riya Nair",
            fallbackEmail = "riya.nair@example.com"
        )

        // Subject must be under 50 chars
        assertTrue("Subject must be <50 chars, got '${subject.length}': $subject", subject.length < 50)
        // Body must be under 150 words
        val wordCount = body.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        assertTrue("Body must be <150 words, got $wordCount words", wordCount < 150)
        // Must contain a hook and an ask
        assertTrue("Body should mention the role", body.contains("Android Developer Intern"))
        assertTrue("Body should contain an ask (call/meet)", body.contains("call") || body.contains("meet") || body.contains("chat"))
    }

    @Test
    fun followUpEmail_isPoliteAndConcise() {
        val (subject, body) = EmailDraftBuilder.buildFollowUpEmail(
            job = androidJob,
            resume = sampleResume,
            fallbackName = "Riya Nair",
            fallbackEmail = "riya.nair@example.com",
            daysSinceApplied = 6
        )

        assertTrue("Subject should mention follow-up", subject.contains("Following up"))
        val wordCount = body.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        assertTrue("Body should be concise (<150 words), got $wordCount words", wordCount < 150)
        assertTrue("Body should be polite", body.contains("welcome") || body.contains("interested"))
    }

    @Test
    fun followUpEmail_day5_7_badge() {
        // Day 5-7 range should show follow-up badge
        for (day in 5..7) {
            val (_, body) = EmailDraftBuilder.buildFollowUpEmail(
                job = androidJob,
                resume = sampleResume,
                fallbackName = "Riya Nair",
                fallbackEmail = "riya.nair@example.com",
                daysSinceApplied = day
            )
            assertTrue("Day $day follow-up should mention timing", body.contains("few days ago") || body.contains("couple of weeks ago"))
        }
    }

    @Test
    fun followUpEmail_day14_badge() {
        val (_, body) = EmailDraftBuilder.buildFollowUpEmail(
            job = androidJob,
            resume = sampleResume,
            fallbackName = "Riya Nair",
            fallbackEmail = "riya.nair@example.com",
            daysSinceApplied = 14
        )
        assertTrue("Day 14 follow-up should mention couple of weeks", body.contains("couple of weeks ago"))
    }
}
