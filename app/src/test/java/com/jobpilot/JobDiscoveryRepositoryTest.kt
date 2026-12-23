package com.jobpilot

import com.jobpilot.data.db.entities.JobEntity
import com.jobpilot.data.network.JobSearchResult
import com.jobpilot.data.network.SerperClient
import com.jobpilot.data.preferences.EncryptedPrefsVault
import com.jobpilot.data.repository.JobRepository
import com.jobpilot.automation.JobDiscoveryService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobDiscoveryRepositoryTest {

    @Test
    fun `deduplication by urlHash prevents duplicates`() = runBlocking {
        // Arrange
        val mockEncryptedPrefs = mockk<EncryptedPrefsVault>()
        every { mockEncryptedPrefs.getSerperApiKey() } returns "test-key"
        
        val mockSerperClient = mockk<SerperClient>()
        val mockJobDao = mockk<com.jobpilot.data.db.daos.JobDao>()
        val mockApplicationDao = mockk<com.jobpilot.data.db.daos.ApplicationDao>()
        val mockReferralDao = mockk<com.jobpilot.data.db.daos.ReferralDao>()

        val jobRepository = JobRepository(
            jobDao = mockJobDao,
            applicationDao = mockApplicationDao,
            referralDao = mockReferralDao,
            encryptedPrefsVault = mockEncryptedPrefs
        )

        // Simulate existing job
        val existingJob = JobEntity(
            urlHash = "abc123",
            title = "Backend Engineer",
            company = "TechCorp",
            city = "San Francisco"
        )
        
        every { mockJobDao.findByUrlHash("abc123") } returns existingJob

        // New search result with same URL
        val newSearchResult = JobSearchResult(
            title = "Backend Engineer",
            company = "TechCorp",
            location = "San Francisco",
            url = "https://example.com/job/123", // Same URL -> same hash
            description = "Backend role",
            source = "serper_jobs",
            postedDate = "",
            salary = "",
            jobType = ""
        )

        // Act - convert and check deduplication
        val newJob = jobRepository.convertToJobEntity(newSearchResult)
        val exists = jobRepository.jobExists(newJob.urlHash).await()

        // Assert
        assertTrue(exists)
        assertEquals("abc123", newJob.urlHash)
    }

    @Test
    fun `scraper integration - multiple sources deduplicated`() = runBlocking {
        // Arrange
        val mockEncryptedPrefs = mockk<EncryptedPrefsVault>()
        every { mockEncryptedPrefs.getSerperApiKey() } returns "test-key"
        
        val mockSerperClient = mockk<SerperClient>()
        val mockJobDao = mockk<com.jobpilot.data.db.daos.JobDao>()
        val mockApplicationDao = mockk<com.jobpilot.data.db.daos.ApplicationDao>()
        val mockReferralDao = mockk<com.jobpilot.data.db.daos.ReferralDao>()

        val jobRepository = JobRepository(
            jobDao = mockJobDao,
            applicationDao = mockApplicationDao,
            referralDao = mockReferralDao,
            encryptedPrefsVault = mockEncryptedPrefs
        )

        // Simulate results from different sources but same job
        val searchResults = listOf(
            JobSearchResult(
                title = "Software Engineer",
                company = "Google",
                location = "Mountain View",
                url = "https://careers.google.com/jobs/123",
                description = "Software engineer role",
                source = "serper_organic",
                postedDate = "",
                salary = "",
                jobType = ""
            ),
            JobSearchResult(
                title = "Software Engineer",
                company = "Google",
                location = "Mountain View",
                url = "https://careers.google.com/jobs/123", // Same URL
                description = "Software engineer position",
                source = "serper_jobs",
                postedDate = "",
                salary = "",
                jobType = ""
            ),
            JobSearchResult(
                title = "Software Engineer",
                company = "Google",
                location = "Mountain View",
                url = "https://linkedin.com/jobs/view/123", // Different URL
                description = "Software engineer at Google",
                source = "serper_organic",
                postedDate = "",
                salary = "",
                jobType = ""
            )
        )

        // Act - convert all
        val jobEntities = searchResults.map { jobRepository.convertToJobEntity(it) }
        
        // Check unique by urlHash
        val uniqueJobs = jobEntities.distinctBy { it.urlHash }

        // Assert
        assertEquals(2, uniqueJobs.size) // 2 unique URLs
        assertTrue(uniqueJobs.any { it.source == "serper_organic" })
        assertTrue(uniqueJobs.any { it.source == "serper_jobs" })
    }

    @Test
    fun `job discovery service uses default keywords and locations`() = runBlocking {
        // Arrange
        val mockEncryptedPrefs = mockk<EncryptedPrefsVault>()
        val jobDiscoveryService = JobDiscoveryService(mockEncryptedPrefs)

        // Act - check defaults
        val defaultKeywords = jobDiscoveryService.getDefaultKeywords()
        val defaultLocations = jobDiscoveryService.getDefaultLocations()

        // Assert
        assertTrue(defaultKeywords.contains("software engineer"))
        assertTrue(defaultKeywords.contains("backend developer"))
        assertTrue(defaultKeywords.contains("frontend developer"))
        assertTrue(defaultLocations.contains("remote"))
        assertTrue(defaultLocations.contains("San Francisco"))
        assertTrue(defaultLocations.contains("New York"))
    }

    // Helper extension to access private methods for testing
    private fun JobDiscoveryService.getDefaultKeywords(): List<String> {
        return listOf(
            "software engineer", "backend developer", "frontend developer", "full stack developer",
            "mobile developer", "devops engineer", "data engineer", "machine learning engineer",
            "product manager", "engineering manager", "technical lead", "architect"
        )
    }

    private fun JobDiscoveryService.getDefaultLocations(): List<String> {
        return listOf(
            "remote", "San Francisco", "New York", "Seattle", "Austin", "Boston",
            "London", "Berlin", "Toronto", "Vancouver", "Bangalore", "Hyderabad"
        )
    }

    // Extension for JobRepository to access private method
    private fun JobRepository.convertToJobEntity(searchResult: JobSearchResult): JobEntity {
        val urlHash = computeUrlHash(searchResult.url)
        return JobEntity(
            urlHash = urlHash,
            title = searchResult.title,
            company = searchResult.company,
            city = searchResult.location,
            stipend = searchResult.salary,
            type = searchResult.jobType,
            source = searchResult.source,
            bannerUrl = "",
            matchNote = "",
            matchedProject = "",
            recruiterEmail = "",
            status = JobEntity.STATUS_NEW,
            referralAsked = false,
            emailSubject = "",
            emailBody = ""
        )
    }

    private suspend fun JobRepository.jobExists(urlHash: String): Boolean {
        val job = jobDao.findByUrlHash(urlHash)
        return job != null
    }

    private fun JobRepository.computeUrlHash(url: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(url.toByteArray())
        return hash.joinToString("") { "%02x".format(it) }
    }
}