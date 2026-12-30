package com.jobpilot.app

import com.jobpilot.app.automation.SmartApplyAgent
import com.jobpilot.app.automation.SmartApplyPlaybook
import com.jobpilot.app.data.work.GmailReplyTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V25UpgradeTest {

    @Test
    fun classifyPlatformSender_detectsKnownPlatformsAndIgnoresUnrelated() {
        assertEquals("Internshala", GmailReplyTracker.classifyPlatformSender("Internshala <no-reply@internshala.com>"))
        assertEquals("LinkedIn", GmailReplyTracker.classifyPlatformSender("LinkedIn Job Alerts <jobalerts-noreply@linkedin.com>"))
        assertEquals("Naukri", GmailReplyTracker.classifyPlatformSender("alerts@naukri.com"))
        assertEquals("Wellfound", GmailReplyTracker.classifyPlatformSender("Wellfound <team@mail.wellfound.com>"))
        assertEquals("Unstop", GmailReplyTracker.classifyPlatformSender("Unstop <noreply@unstop.com>"))
        assertEquals("Instahyre", GmailReplyTracker.classifyPlatformSender("Instahyre <jobs@instahyre.com>"))
        assertNull(GmailReplyTracker.classifyPlatformSender("Recruiter <hr@acme-example.org>"))
        assertNull(GmailReplyTracker.classifyPlatformSender("newsletter@github.com"))
        assertNull(GmailReplyTracker.classifyPlatformSender("   "))
    }

    @Test
    fun smartApplyAgent_extractsValidationErrorsAndDetectsWallsAndFinalSubmit() {
        val snapshotWithErrorsAndWall = """
            {
              "url": "https://careers.example.com/apply",
              "validationErrors": ["Phone number is required", "Invalid email format"],
              "hasLoginOrCaptcha": true,
              "hasVisibleFinalSubmit": false
            }
        """.trimIndent()

        assertEquals(
            listOf("Phone number is required", "Invalid email format"),
            SmartApplyAgent.extractValidationErrors(snapshotWithErrorsAndWall)
        )
        assertTrue(SmartApplyAgent.hasLoginOrCaptchaWall(snapshotWithErrorsAndWall))
        assertFalse(SmartApplyAgent.hasVisibleFinalSubmit(snapshotWithErrorsAndWall))

        val snapshotReadyToSubmit = """
            {
              "url": "https://careers.example.com/apply/review",
              "validationErrors": [],
              "hasLoginOrCaptcha": false,
              "hasVisibleFinalSubmit": true
            }
        """.trimIndent()

        assertTrue(SmartApplyAgent.extractValidationErrors(snapshotReadyToSubmit).isEmpty())
        assertFalse(SmartApplyAgent.hasLoginOrCaptchaWall(snapshotReadyToSubmit))
        assertTrue(SmartApplyAgent.hasVisibleFinalSubmit(snapshotReadyToSubmit))

        assertTrue(SmartApplyAgent.extractValidationErrors("").isEmpty())
        assertFalse(SmartApplyAgent.hasLoginOrCaptchaWall("not-json"))
        assertFalse(SmartApplyAgent.hasVisibleFinalSubmit("{}"))
    }

    @Test
    fun smartApplyPlaybook_returnsGenericGuidanceForUnknownCareerSite() {
        val unknownUrl = "https://careers.unknown-startup-xyz.io/jobs/backend-intern/apply"
        assertNull(SmartApplyPlaybook.detect(unknownUrl))
        val guidance = SmartApplyPlaybook.systemPromptFor(unknownUrl)
        assertTrue("Expected non-empty generic guidance for unknown URL", guidance.isNotBlank())
    }
}
