package com.jobpilot.app

import com.jobpilot.app.automation.EmailDraftBuilder
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ProjectEntry
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.SkillCategoryLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailDraftBuilderTest {

    private val sampleResume = ResumeProfileData(
        fullName = "Riya Nair",
        email = "riya.nair@example.com",
        linkedIn = "https://linkedin.com/in/riyanair",
        github = "https://github.com/riyanair",
        projects = listOf(
            ProjectEntry(
                title = "PulseBoard",
                techStack = "Python, FastAPI, PostgreSQL",
                bullets = listOf("Built a real-time analytics API serving 2k req/min")
            ),
            ProjectEntry(
                title = "PocketNotes",
                techStack = "Kotlin, Jetpack Compose, Room",
                bullets = listOf("Shipped an offline-first Android notes app with WorkManager sync")
            )
        ),
        skills = listOf(
            SkillCategoryLine(category = "Mobile", skills = "Kotlin, Jetpack Compose, Room"),
            SkillCategoryLine(category = "Backend", skills = "Python, FastAPI, SQL")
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
    fun resolveRealName_prioritizesResumeAndNeverFabricates() {
        assertEquals("Riya Nair", EmailDraftBuilder.resolveRealName(sampleResume, "Other Name"))
        assertEquals("Vikram Rao", EmailDraftBuilder.resolveRealName(null, "Vikram Rao", "foo@example.com"))
        assertEquals("Alex Mercer", EmailDraftBuilder.resolveRealName(null, "", "alex.mercer42@gmail.com"))
        assertEquals("Your Name", EmailDraftBuilder.resolveRealName(null, "", ""))
    }

    @Test
    fun buildColdApplicationEmail_citesMatchingProjectAndUsesRealIdentity() {
        val (subject, body) = EmailDraftBuilder.buildColdApplicationEmail(
            job = androidJob,
            resume = sampleResume,
            fallbackName = "Fallback Person",
            fallbackEmail = "fallback@example.com"
        )

        assertTrue(subject.contains("Android Developer Intern"))
        assertTrue(subject.contains("Riya Nair"))
        assertTrue(body.contains("Hi Meera,"))
        assertTrue(body.contains("PocketNotes"))
        assertTrue(body.contains("Riya Nair"))
        assertTrue(body.contains("riya.nair@example.com"))
        assertTrue(body.contains("https://github.com/riyanair"))
        assertFalse(body.contains("Ankush", ignoreCase = true))
        assertFalse(body.contains("Fallback Person"))
    }

    @Test
    fun buildColdApplicationEmail_withoutResumeIsStillNonBlankAndHuman() {
        val (subject, body) = EmailDraftBuilder.buildColdApplicationEmail(
            job = androidJob.copy(contactName = ""),
            resume = null,
            fallbackName = "Karan Mehta",
            fallbackEmail = "karan@example.com"
        )

        assertTrue(subject.isNotBlank())
        assertTrue(body.isNotBlank())
        assertTrue(body.contains("Hi Razorpay team,"))
        assertTrue(body.contains("Karan Mehta"))
        assertTrue(body.contains("karan@example.com"))
        assertFalse(body.contains("Ankush", ignoreCase = true))
    }

    @Test
    fun buildReferralEmail_referencesRealProjectsAndRealName() {
        val (subject, body) = EmailDraftBuilder.buildReferralEmail(
            company = "Razorpay",
            role = "Android Developer Intern",
            personName = "Siddharth Jain",
            resume = sampleResume,
            fallbackName = ""
        )

        assertTrue(subject.contains("Razorpay"))
        assertTrue(subject.contains("Android Developer Intern"))
        assertTrue(body.contains("Hi Siddharth,"))
        assertTrue(body.contains("PocketNotes"))
        assertTrue(body.contains("Riya Nair"))
        assertFalse(body.contains("Ankush", ignoreCase = true))
    }
}
