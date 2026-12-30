package com.jobpilot.app

import com.jobpilot.app.data.model.DiscoveredJob
import com.jobpilot.app.data.model.JobValidityChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StipendPaidGateTest {

    @Test
    fun paidOnlyDefaultHidesUnpaidRoles() {
        val unpaid = JobValidityChecker.parseCompensation("Stipend: Unpaid · No stipend · Volunteer role")
        assertFalse("unpaid role should fail paid-only gate", JobValidityChecker.passesPaidStipendGate(unpaid, paidOnly = true, minStipendFloor = 0))

        val paid = JobValidityChecker.parseCompensation("Stipend ₹20,000/month")
        assertTrue("paid role should pass paid-only gate", JobValidityChecker.passesPaidStipendGate(paid, paidOnly = true, minStipendFloor = 0))
    }

    @Test
    fun paidOnlyOffShowsUnpaidRoles() {
        val unpaid = JobValidityChecker.parseCompensation("Unpaid internship, performance based only")
        assertTrue("with paid-only off, unpaid should pass", JobValidityChecker.passesPaidStipendGate(unpaid, paidOnly = false, minStipendFloor = 0))
    }

    @Test
    fun stipendFloorRejectsBelowFloorAndAcceptsAtOrAbove() {
        val low = JobValidityChecker.parseCompensation("Stipend ₹8,000/month")
        val high = JobValidityChecker.parseCompensation("Stipend ₹25,000/month")
        val k = JobValidityChecker.parseCompensation("Stipend ₹30k per month")

        assertFalse("₹8,000 below ₹10,000 floor rejected",
            JobValidityChecker.passesPaidStipendGate(low, paidOnly = true, minStipendFloor = 10_000))
        assertTrue("₹25,000 above ₹10,000 floor accepted",
            JobValidityChecker.passesPaidStipendGate(high, paidOnly = true, minStipendFloor = 10_000))
        assertTrue("₹30k parsed as ₹30,000 accepted at ₹10,000 floor",
            JobValidityChecker.passesPaidStipendGate(k, paidOnly = true, minStipendFloor = 10_000))
    }

    @Test
    fun unknownStipendPaidRoleNotBlockedByFloor() {
        val paidNoAmount = JobValidityChecker.parseCompensation("Monthly stipend provided")
        // Floor set but amount unparseable: not rejected (paid signal present).
        assertTrue("paid role with unparseable amount passes floor gate",
            JobValidityChecker.passesPaidStipendGate(paidNoAmount, paidOnly = true, minStipendFloor = 10_000))
    }

    @Test
    fun compensationParserDetectsUnpaidKeywords() {
        assertFalse(JobValidityChecker.parseCompensation("Unpaid internship").isPaid)
        assertFalse(JobValidityChecker.parseCompensation("No stipend offered").isPaid)
        assertFalse(JobValidityChecker.parseCompensation("Performance based only role").isPaid)
        assertFalse(JobValidityChecker.parseCompensation("₹0 / month").isPaid)
        assertTrue(JobValidityChecker.parseCompensation("Paid internship, ₹12,000/month").isPaid)
    }

    @Test
    fun repositoryGateFiltersDiscoveredJobs() {
        // Mirrors the pre-AI scoring gate applied in JobPilotRepository.ingestDiscoveredJobsReturning.
        val jobs = listOf(
            DiscoveredJob(title = "Android Intern", company = "Acme", location = "Bangalore", description = "Stipend ₹20,000/month", isPaid = true, minStipendMonthlyInr = 20000),
            DiscoveredJob(title = "Design Intern", company = "Beta", location = "Bangalore", description = "Unpaid · performance based only", isPaid = false, minStipendMonthlyInr = 0),
            DiscoveredJob(title = "Dev Intern", company = "Gamma", location = "Bangalore", description = "Stipend ₹5,000/month", isPaid = true, minStipendMonthlyInr = 5000)
        )
        val paidOnly = true
        val floor = 10000
        val kept = jobs.filter { job ->
            val comp = JobValidityChecker.parseCompensation("${job.compensationLabel} ${job.description}")
            JobValidityChecker.passesPaidStipendGate(comp, paidOnly = paidOnly, minStipendFloor = floor)
        }
        assertEquals(1, kept.size)
        assertEquals("Android Intern", kept.first().title)
    }

    @Test
    fun isFreshPosted_flagsRolesPostedWithin24Hours() {
        val now = System.currentTimeMillis()
        assertTrue("fresh role (now) is fresh", JobValidityChecker.isFreshPosted(now, now))
        assertTrue("fresh role (23h ago) is fresh", JobValidityChecker.isFreshPosted(now - 23L * 60 * 60 * 1000, now))
        assertTrue("fresh role (exactly 24h ago) is fresh", JobValidityChecker.isFreshPosted(now - 24L * 60 * 60 * 1000 + 1, now))
        assertFalse("stale role (24h ago minus 1ms) is not fresh", JobValidityChecker.isFreshPosted(now - 24L * 60 * 60 * 1000 - 1, now))
        assertFalse("zero timestamp is not fresh", JobValidityChecker.isFreshPosted(0, now))
    }

    @Test
    fun isGhostJob_flagsRolesOlderThan21Days() {
        val now = System.currentTimeMillis()
        assertTrue("ghost job (22 days ago) is ghost", JobValidityChecker.isGhostJob(now - 22L * 24 * 60 * 60 * 1000, now))
        assertTrue("ghost job (exactly 21 days ago + 1ms) is ghost", JobValidityChecker.isGhostJob(now - 21L * 24 * 60 * 60 * 1000 - 1, now))
        assertFalse("fresh job (21 days ago exactly) is not ghost", JobValidityChecker.isGhostJob(now - 21L * 24 * 60 * 60 * 1000, now))
        assertFalse("fresh job (now) is not ghost", JobValidityChecker.isGhostJob(now, now))
        assertFalse("zero timestamp is not ghost", JobValidityChecker.isGhostJob(0, now))
    }

    @Test
    fun flagAssignmentTrapAndCourseFee_detectsTrapsAndScams() {
        // Assignment traps (real scams only; normal interview coding tests allowed)
        assertTrue(JobValidityChecker.flagAssignmentTrapAndCourseFee("Dev Intern", "Unpaid assignment required")?.contains("assignment") == true)
        assertTrue(JobValidityChecker.flagAssignmentTrapAndCourseFee("Dev Intern", "Free work before hiring")?.contains("assignment") == true)
        assertTrue(JobValidityChecker.flagAssignmentTrapAndCourseFee("Dev Intern", "Unpaid trial work")?.contains("assignment") == true)
        assertNull("normal coding test is NOT a scam", JobValidityChecker.flagAssignmentTrapAndCourseFee("Dev Intern", "Coding test before interview"))

        // Course fee scams
        assertTrue(JobValidityChecker.flagAssignmentTrapAndCourseFee("Dev Intern", "Course fee of ₹5000 required")?.contains("fee") == true)
        assertTrue(JobValidityChecker.flagAssignmentTrapAndCourseFee("Dev Intern", "Training fee applicable")?.contains("fee") == true)
        assertTrue(JobValidityChecker.flagAssignmentTrapAndCourseFee("Dev Intern", "Placement fee to join")?.contains("fee") == true)

        // Clean jobs return null
        assertNull("clean job returns null", JobValidityChecker.flagAssignmentTrapAndCourseFee("Android Intern", "Build mobile apps with Kotlin"))
    }
}
