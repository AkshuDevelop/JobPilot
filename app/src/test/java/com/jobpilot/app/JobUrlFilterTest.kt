package com.jobpilot.app

import com.jobpilot.app.data.network.JobUrlFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobUrlFilterTest {

    @Test
    fun rejectsSearchDirectoryAggregatorUrlsAndTitles() {
        val rejected = listOf(
            "https://www.linkedin.com/jobs/search/?keywords=android" to "Android Jobs",
            "https://www.linkedin.com/jobs/android-developer-jobs" to "Android Developer jobs",
            "https://www.linkedin.com/jobs/collections/recommended/" to "Recommended",
            "https://www.naukri.com/android-developer-jobs-in-gurugram" to "Android Jobs in Gurugram",
            "https://www.indeed.com/q-android-jobs.html" to "Android Jobs",
            "https://www.indeed.com/jobs?q=kotlin" to "Kotlin Jobs",
            "https://internshala.com/internships/android-internship-in-delhi/" to "Android Internships",
            "https://wellfound.com/role/software-engineer" to "Software Engineer",
            "https://wellfound.com/location/bangalore" to "Bangalore Jobs",
            "https://boards.greenhouse.io/razorpay/jobs/123456" to "167 Android Developer jobs in Gurugram",
            "https://internshala.com/internship/detail/android-dev" to "Android jobs in Noida",
            "https://unstop.com/internships/android-intern-987654" to "Top 10 software roles"
        )

        rejected.forEach { (url, title) ->
            assertFalse(
                "Expected URL='$url' title='$title' to be REJECTED",
                JobUrlFilter.isIndividualJobUrl(url, title)
            )
        }
        assertTrue(JobUrlFilter.isAggregatorTitle("167 Android Developer jobs in Gurugram"))
        assertTrue(JobUrlFilter.isAggregatorTitle("Android jobs in Noida"))
        assertTrue(JobUrlFilter.isAggregatorTitle("Top 10 software roles"))
    }

    @Test
    fun acceptsIndividualJobListingUrls() {
        val accepted = listOf(
            "https://www.linkedin.com/jobs/view/4012345678" to "Android Developer Intern",
            "https://www.linkedin.com/posts/someone_hiring-123" to "Hiring Android Intern",
            "https://www.naukri.com/job-listings-android-dev-12345678" to "Android Developer",
            "https://internshala.com/internship/detail/android-app-dev-1234" to "Android App Development",
            "https://in.indeed.com/viewjob?jk=abc123def" to "Software Engineer Intern",
            "https://wellfound.com/jobs/1234567-android-dev" to "Android Developer",
            "https://unstop.com/internships/android-intern-987654" to "Android Intern",
            "https://boards.greenhouse.io/razorpay/jobs/1234567" to "Software Engineer Intern",
            "https://jobs.lever.co/meesho/12345678-1234-1234-1234-1234567890ab" to "SDE Intern",
            "https://jobs.ashbyhq.com/linear/12345678-1234-1234-1234-1234567890ab" to "Android Engineer",
            "https://www.workatastartup.com/jobs/12345" to "Full Stack Intern",
            "https://docs.google.com/forms/d/e/1FAIpQLSc/viewform" to "Apply for AI Intern"
        )

        accepted.forEach { (url, title) ->
            assertTrue(
                "Expected URL='$url' title='$title' to be ACCEPTED",
                JobUrlFilter.isIndividualJobUrl(url, title)
            )
        }
    }
}
