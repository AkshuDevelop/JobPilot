package com.jobpilot.app

import com.jobpilot.app.data.model.JobValidityChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoSeniorityGateTest {

    @Test
    fun indiaUser_rejectsForeignOnlyRemoteRoles() {
        val foreignRoles = listOf(
            Triple("Android Developer", "Remote (US Only)", "Must be authorized to work in the US."),
            Triple("Backend Engineer", "Remote - EU only", "European Union residents only."),
            Triple("Software Engineer", "UK Only - Remote", "Must reside in the United Kingdom."),
            Triple("Full Stack Developer", "Remote", "North America only, Canada or US."),
            Triple("AI Engineer", "San Francisco, CA", "Hybrid in San Francisco.")
        )

        foreignRoles.forEach { (title, loc, desc) ->
            val gate = JobValidityChecker.passesDeterministicGate(
                title = title,
                location = loc,
                description = desc,
                userCountry = "India",
                preferredLocations = listOf("Bangalore", "Delhi"),
                includeRemote = true
            )
            assertFalse(
                "Expected '$title' ($loc) to fail India geo gate, got passed=${gate.passed}",
                gate.passed
            )
        }

        val indiaEligible = JobValidityChecker.passesDeterministicGate(
            title = "Android Developer Intern",
            location = "Remote - Worldwide",
            description = "Open to candidates in India and globally.",
            userCountry = "India",
            preferredLocations = listOf("Bangalore"),
            includeRemote = true
        )
        assertTrue(indiaEligible.passed)
    }

    @Test
    fun internAndFresher_rejectSeniorTitlesAndHighExperienceJds() {
        val seniorities = setOf("Student / Intern", "Fresher (0–1 yr)")

        val rejected = listOf(
            "Senior Android Developer" to "Build mobile features.",
            "Sr. Software Engineer" to "Work on Kotlin.",
            "Staff Backend Engineer" to "Distributed systems.",
            "Principal Architect" to "Platform design.",
            "Lead Engineer" to "Lead a team.",
            "Engineering Manager" to "People and delivery.",
            "Android Developer" to "Requires 3+ years of Kotlin experience.",
            "Software Engineer" to "5+ years experience in distributed backends."
        )

        rejected.forEach { (title, desc) ->
            val gate = JobValidityChecker.passesDeterministicGate(
                title = title,
                location = "Bangalore, India",
                description = desc,
                userCountry = "India",
                preferredLocations = listOf("Bangalore"),
                includeRemote = true,
                selectedSeniorities = seniorities
            )
            assertFalse(
                "Expected '$title' ('$desc') to fail seniority gate for Intern/Fresher",
                gate.passed
            )
        }

        val accepted = JobValidityChecker.passesDeterministicGate(
            title = "Software Engineer Intern",
            location = "Bangalore, India",
            description = "0-1 years experience in Kotlin, Jetpack Compose, or Python.",
            userCountry = "India",
            preferredLocations = listOf("Bangalore"),
            includeRemote = true,
            selectedSeniorities = seniorities
        )
        assertTrue(accepted.passed)
    }

    @Test
    fun isFreshPosted_flagsRolesPostedWithin24Hours() {
        val now = System.currentTimeMillis()
        assertTrue(JobValidityChecker.isFreshPosted(now, now))
        assertTrue(JobValidityChecker.isFreshPosted(now - 23 * 60 * 60 * 1000, now))
        assertTrue(JobValidityChecker.isFreshPosted(now - 24 * 60 * 60 * 1000 + 1, now))
        assertFalse(JobValidityChecker.isFreshPosted(now - 24 * 60 * 60 * 1000 - 1, now))
        assertFalse(JobValidityChecker.isFreshPosted(0, now))
        assertFalse(JobValidityChecker.isFreshPosted(now - 48 * 60 * 60 * 1000, now))
    }

    @Test
    fun delhiUser_rejectsNonRemoteChennaiJob() {
        // Non-remote Chennai job must be hard-rejected when the user's preferred city is Delhi
        // (even though Chennai is a valid Indian city — it is outside the selected cluster).
        val chennaiJob = JobValidityChecker.passesDeterministicGate(
            title = "Android Developer",
            location = "Chennai, Tamil Nadu",
            description = "Build mobile apps with Kotlin and Jetpack Compose.",
            userCountry = "India",
            preferredLocations = listOf("Delhi"),
            includeRemote = true,
            selectedSeniorities = emptySet(),
            selectedJobTypes = emptySet()
        )
        assertFalse(
            "Expected non-remote Chennai job to fail Delhi city gate, got passed=${chennaiJob.passed}",
            chennaiJob.passed
        )
    }

    @Test
    fun delhiUser_expandNearbyIncludesNcrCities() {
        // With Expand Nearby Cities ON, Gurgaon/Noida count as matching Delhi.
        val gurgaonJob = JobValidityChecker.passesDeterministicGate(
            title = "Android Developer",
            location = "Gurgaon, Haryana",
            description = "Kotlin Android role.",
            userCountry = "India",
            preferredLocations = listOf("Delhi"),
            includeRemote = true,
            expandNearby = true,
            selectedSeniorities = emptySet(),
            selectedJobTypes = emptySet()
        )
        assertTrue("Gurgaon should match Delhi + nearby cluster", gurgaonJob.passed)
    }
}
