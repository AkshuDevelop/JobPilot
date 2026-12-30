package com.jobpilot.app

import com.jobpilot.app.automation.ResumeParser
import com.jobpilot.app.automation.SmartApplyController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V28ResumeAndDomTest {

    @Test
    fun parseStructuredSectionsLocally_extractsProjectsExperienceSkillsAndEducation() {
        val raw = """
            Akshat Kumar
            akshatkumarjha2005@gmail.com | +91 9876543210 | Delhi, India

            EDUCATION
            Vivekananda Institute of Professional Studies
            B.Tech Computer Science, 2023 - 2027 | CGPA: 8.6

            TECHNICAL SKILLS
            Languages: Kotlin, Python, TypeScript, SQL
            Frameworks: Jetpack Compose, Room, FastAPI, React

            PROJECTS
            JobPilot | Kotlin, Jetpack Compose, Room
            - Built native Android job discovery and resume tailoring app.
            - Implemented 4-stage referral finder and Gmail reply tracker.
            PeerLink | WebRTC, Socket.io, Node.js
            - Engineered low-latency peer-to-peer video and file transfer.

            EXPERIENCE
            Android Intern | Acme Tech | Jun 2025 - Aug 2025
            - Shipped Compose UI components and unit tests.
        """.trimIndent()

        val parsed = ResumeParser.parseStructuredSectionsLocally(
            rawText = raw,
            uris = listOf("https://github.com/AkshuDevelop/JobPilot")
        )
        assertEquals(2, parsed.projects.size)
        assertEquals("JobPilot", parsed.projects[0].title)
        assertEquals("https://github.com/AkshuDevelop/JobPilot", parsed.projects[0].link)
        assertEquals(2, parsed.projects[0].bullets.size)
        assertEquals("PeerLink", parsed.projects[1].title)

        assertEquals(1, parsed.experiences.size)
        assertEquals("Android Intern", parsed.experiences[0].role)
        assertEquals("Acme Tech", parsed.experiences[0].company)

        assertEquals(2, parsed.skills.size)
        assertTrue(parsed.skills[0].skills.contains("Kotlin"))
        assertEquals(1, parsed.education.size)
        assertEquals("8.6", parsed.education[0].gpa)
    }

    @Test
    fun compactDomJs_prioritizesFormControlsBeforeNavLinksAndAllowsCustomInputs() {
        val js = SmartApplyController.CAPTURE_COMPACT_DOM_JS
        assertTrue(js.contains("primaryRoot"))
        assertTrue(js.contains("collectRoots(primaryRoot, fieldSel"))
        assertTrue(js.contains("id >= 90"))
        assertTrue(js.contains("isFormCtrl"))
        assertFalse(js.contains("st.opacity === '0')) return false;"))
    }
}
