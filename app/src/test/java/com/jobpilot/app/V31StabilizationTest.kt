package com.jobpilot.app

import com.jobpilot.app.automation.EmailRecipientValidator
import com.jobpilot.app.automation.ReferralFinder
import com.jobpilot.app.automation.ResumeEntityLock
import com.jobpilot.app.automation.ResumeParser
import com.jobpilot.app.data.model.JobValidityChecker
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.model.ProjectEntry
import com.jobpilot.app.data.model.ResumeProfileData
import com.jobpilot.app.data.model.SkillCategoryLine
import com.jobpilot.app.data.model.TailoredProject
import com.jobpilot.app.data.model.TailoredResumeOutput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V31StabilizationTest {

    @Test
    fun emailValidator_blocksSubdomainsAndRoleMailboxesForReferrals() {
        assertTrue(EmailRecipientValidator.isBlocked("hr@mail.linkedin.com"))
        assertTrue(EmailRecipientValidator.isBlocked("alerts@jobs.internshala.com"))
        assertTrue(EmailRecipientValidator.isRoleOrCareersMailbox("careers@razorpay.com"))
        assertTrue(EmailRecipientValidator.isBlockedForReferral("careers@razorpay.com"))
        assertTrue(EmailRecipientValidator.isBlockedForReferral("hr@razorpay.com"))
        assertFalse(EmailRecipientValidator.isBlockedForReferral("priya.sharma@razorpay.com"))
        assertFalse(EmailRecipientValidator.isBlockedForDirectApplication("careers@razorpay.com"))
    }

    @Test
    fun referralFinder_preservesMultiPartPublicSuffixAndRanksHumansFirst() {
        assertEquals("razorpay.co.in", ReferralFinder.extractCompanyDomainFromUrl("https://careers.razorpay.co.in/jobs/123"))
        assertEquals("acme.co.uk", ReferralFinder.extractCompanyDomainFromUrl("https://www.acme.co.uk/careers"))
        assertNull(ReferralFinder.extractCompanyDomainFromUrl("https://jobs.internshala.com/internship/detail/1"))

        assertTrue(
            ReferralFinder.sourceRankFor("Apollo.io", "priya@razorpay.com") <
                ReferralFinder.sourceRankFor("Pattern Guess", "priya@razorpay.com")
        )
        assertTrue(
            ReferralFinder.sourceRankFor("Web Discovery", "") <
                ReferralFinder.sourceRankFor("Pattern Guess", "priya@razorpay.com")
        )
    }

    @Test
    fun resumeEntityLock_usesWordBoundarySkillEvidence() {
        val master = ResumeProfileData(
            fullName = "Test User",
            email = "test@example.org",
            projects = listOf(ProjectEntry(title = "DigitalHub", techStack = "JavaScript, React", link = "", bullets = listOf("Built digital portal")))
        )
        val lock = ResumeEntityLock.buildLock(master)
        val tailored = TailoredResumeOutput(
            fullName = "Test User",
            projects = listOf(TailoredProject("DigitalHub", "JavaScript, React", "", listOf("Built digital portal"))),
            skillLines = listOf(SkillCategoryLine("Languages", "Git, Java, JavaScript, React"))
        )
        val (locked, _) = ResumeEntityLock.verifyAndLockTailoredResume(tailored, lock)
        val kept = locked.skillLines.flatMap { it.skills.split(',').map { s -> s.trim() } }
        assertTrue(kept.contains("JavaScript"))
        assertTrue(kept.contains("React"))
        assertFalse("Git must NOT match 'digital'", kept.contains("Git"))
        assertFalse("Java must NOT match 'JavaScript'", kept.contains("Java"))
    }

    @Test
    fun resumeParser_joinsWrappedBulletContinuations() {
        val raw = """
            PROJECTS
            JobPilot | Kotlin, Compose
            - Built an Android app that scans multiple
            portals and tailors resumes safely.
        """.trimIndent()
        val parsed = ResumeParser.parseStructuredSectionsLocally(raw)
        assertEquals(1, parsed.projects.size)
        assertEquals(1, parsed.projects[0].bullets.size)
        assertTrue(parsed.projects[0].bullets[0].contains("portals and tailors resumes safely"))
    }

    @Test
    fun jobValidityChecker_doesNotFlagNormalCodingTestAsScam() {
        assertNull(JobValidityChecker.flagAssignmentTrapAndCourseFee("Android Intern", "Process includes a 60-minute coding test and technical interview."))
        assertTrue(JobValidityChecker.flagAssignmentTrapAndCourseFee("Intern", "Unpaid assignment required before interview") != null)
    }

    @Test
    fun locationClusters_splitPuneFromMumbai() {
        val mumbai = LocationClusterHelper.expandLocations("Mumbai", expandNearby = true).map { it.lowercase() }
        assertTrue("mumbai" in mumbai)
        assertTrue("navi mumbai" in mumbai)
        assertFalse("pune" in mumbai)
    }
}
