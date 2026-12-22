package com.jobpilot.app

import com.jobpilot.app.automation.ResumeEntityLock
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.EducationEntry
import com.jobpilot.app.data.model.ExperienceEntry
import com.jobpilot.app.data.model.ProjectEntry
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.SkillCategoryLine
import com.jobpilot.app.data.model.TailoredExperience
import com.jobpilot.app.data.model.TailoredProject
import com.jobpilot.app.data.model.TailoredResumeOutput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeEntityLockTest {

    @Test
    fun autocorrectProperNouns_fixesPeerLingToPeerLink() {
        val whitelist = setOf("PeerLink", "Kotlin", "JobPilot")
        val (corrected, log) = ResumeEntityLock.autocorrectProperNouns(
            text = "Built PeerLing using Kotlim for real-time audio calls.",
            whitelist = whitelist
        )

        assertTrue(corrected.contains("PeerLink"))
        assertFalse(corrected.contains("PeerLing"))
        assertTrue(log.any { it.contains("PeerLing") && it.contains("PeerLink") })
    }

    @Test
    fun verifyAndLockTailoredResume_locksHeadersProjectsDatesAndStripsUnevidencedSkills() {
        val master = ResumeProfileData(
            fullName = "Akshat Kumar",
            email = "akshat@example.com",
            phone = "+91 88827 04482",
            location = "Noida, India",
            linkedIn = "https://www.linkedin.com/in/akshudevelop",
            github = "https://github.com/AkshuDevelop",
            education = listOf(
                EducationEntry(
                    institution = "Bennett University",
                    degree = "BCA",
                    dateRange = "2024 - 2027",
                    gpa = "8.9/10"
                )
            ),
            projects = listOf(
                ProjectEntry(
                    title = "PeerLink",
                    techStack = "Kotlin, WebRTC, Jetpack Compose",
                    link = "https://github.com/AkshuDevelop/PeerLink",
                    bullets = listOf("Built low-latency peer-to-peer chat using Kotlin and WebRTC.")
                )
            ),
            experiences = listOf(
                ExperienceEntry(
                    role = "Android Intern",
                    company = "NovaLabs",
                    location = "Remote",
                    dateRange = "May 2025 - Jul 2025",
                    bullets = listOf("Shipped Compose screens and offline Room caching.")
                )
            )
        )

        val lock = ResumeEntityLock.buildLock(
            resume = master,
            profile = ApplicantProfile(fullName = "Akshat Kumar", email = "akshat@example.com")
        )

        val hallucinated = TailoredResumeOutput(
            fullName = "Wrong Name",
            email = "fake@gmail.com",
            phone = "0000000000",
            education = listOf(
                EducationEntry(institution = "MIT", degree = "PhD", dateRange = "2099", gpa = "4.0")
            ),
            projects = listOf(
                TailoredProject(
                    title = "PeerLing",
                    techStack = "Swift, Objective-C",
                    link = "https://evil.example.com",
                    bullets = listOf("Shipped PeerLing video calling with Kotlin and WebRTC.")
                )
            ),
            experiences = listOf(
                TailoredExperience(
                    role = "Staff Engineer",
                    company = "NovaLabs",
                    location = "Mars",
                    dateRange = "2020 - 2025",
                    bullets = listOf("Built Room database cache for Android.")
                )
            ),
            skillLines = listOf(
                SkillCategoryLine(category = "Core", skills = "Kotlin, WebRTC, Room, Kubernetes, Rust")
            )
        )

        val (locked, audit) = ResumeEntityLock.verifyAndLockTailoredResume(hallucinated, lock)

        assertEquals("Akshat Kumar", locked.fullName)
        assertEquals("akshat@example.com", locked.email)
        assertEquals("+91 88827 04482", locked.phone)
        assertEquals("Bennett University", locked.education.first().institution)
        assertEquals("2024 - 2027", locked.education.first().dateRange)
        assertEquals("PeerLink", locked.projects.first().title)
        assertEquals("https://github.com/AkshuDevelop/PeerLink", locked.projects.first().link)
        assertEquals("Kotlin, WebRTC, Jetpack Compose", locked.projects.first().techStack)
        assertTrue(locked.projects.first().bullets.first().contains("PeerLink"))
        assertEquals("Android Intern", locked.experiences.first().role)
        assertEquals("May 2025 - Jul 2025", locked.experiences.first().dateRange)
        assertEquals("Remote", locked.experiences.first().location)

        val skillsOut = locked.skillLines.joinToString(",") { it.skills }
        assertTrue(skillsOut.contains("Kotlin"))
        assertTrue(skillsOut.contains("WebRTC"))
        assertTrue(skillsOut.contains("Room"))
        assertFalse("Kubernetes should be stripped as unevidenced", skillsOut.contains("Kubernetes"))
        assertFalse("Rust should be stripped as unevidenced", skillsOut.contains("Rust"))
        assertTrue(audit.isNotEmpty())
    }
}
