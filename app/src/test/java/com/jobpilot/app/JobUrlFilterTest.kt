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
            "https://www.linkedin.com/jobs/android-developer-jobs-gurugram" to "Android Developer jobs",
            "https://www.linkedin.com/jobs/collections/recommended/" to "Recommended",
            "https://www.indeed.com/q-android-developer-jobs.html" to "Android Developer",
            "https://www.indeed.com/jobs?q=kotlin" to "Kotlin Jobs",
            "https://www.naukri.com/android-developer-jobs-in-noida" to "Android Jobs in Noida",
            "https://www.naukri.com/jobs-in-bangalore" to "Jobs in Bangalore",
            "https://internshala.com/internships/android-internship-in-delhi/" to "Android Internships",
            "https://wellfound.com/role/software-engineer" to "Software Engineer",
            "https://boards.greenhouse.io/razorpay/jobs/123456" to "167 Android Developer jobs in Gurugram",
            "https://internshala.com/internship/detail/android-dev" to "42+ Kotlin internships in Noida"
        )

        rejected.forEach { (url, title) ->
            assertFalse(
                "Expected URL='$url' title='$title' to be REJECTED",
                JobUrlFilter.isIndividualJobListing(url, title)
            )
        }
        assertTrue(JobUrlFilter.isAggregatorTitle("167 Android Developer jobs in Gurugram"))
    }

    @Test
    fun acceptsIndividualJobListingUrls() {
        val accepted = listOf(
            "https://www.linkedin.com/jobs/view/3987654321/" to "Android Developer Intern",
            "https://www.linkedin.com/posts/founder_hiring-android-intern-activity-123" to "Hiring Android Intern",
            "https://internshala.com/internship/detail/android-development-internship-at-acme123" to "Android Development",
            "https://internshala.com/job/detail/software-engineer-fresher-at-acme123" to "Software Engineer",
            "https://boards.greenhouse.io/razorpay/jobs/4567890" to "Software Engineer Intern",
            "https://job-boards.greenhouse.io/stripe/jobs/987654" to "Backend Intern",
            "https://jobs.lever.co/meesho/12345678-abcd-4ef0-9123-123456789abc" to "SDE Intern",
            "https://jobs.ashbyhq.com/linear/abcdef12-3456-7890-abcd-ef1234567890" to "Android Engineer",
            "https://www.workatastartup.com/jobs/65432" to "Full Stack Intern",
            "https://docs.google.com/forms/d/e/1FAIpQLSeXYZ123/viewform" to "Apply for AI Intern"
        )

        accepted.forEach { (url, title) ->
            assertTrue(
                "Expected URL='$url' title='$title' to be ACCEPTED",
                JobUrlFilter.isIndividualJobListing(url, title)
            )
        }
    }
}
