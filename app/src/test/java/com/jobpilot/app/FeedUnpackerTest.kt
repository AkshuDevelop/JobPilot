package com.jobpilot.app

import com.jobpilot.app.data.network.FeedScanner
import com.jobpilot.app.data.network.JobUrlFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedUnpackerTest {

    @Test
    fun parsesLinkedInGuestHtmlIntoIndividualLeafUrls() {
        val html = """
            <ul>
              <li>
                <div class="base-card">
                  <a class="base-card__full-link" href="https://in.linkedin.com/jobs/view/android-developer-intern-at-acme-4012345678?trk=public">
                    <span class="sr-only">Android Developer Intern</span>
                  </a>
                  <h3 class="base-search-card__title">Android Developer Intern</h3>
                  <h4 class="base-search-card__subtitle">Acme Labs</h4>
                  <span class="job-search-card__location">Bengaluru, Karnataka, India</span>
                </div>
              </li>
            </ul>
        """.trimIndent()

        val jobs = FeedScanner.parseLinkedInGuestHtml(html)
        assertEquals(1, jobs.size)
        assertEquals("https://www.linkedin.com/jobs/view/4012345678", jobs.first().url)
        assertEquals("Android Developer Intern", jobs.first().title)
        assertEquals("Acme Labs", jobs.first().company)
        assertTrue(JobUrlFilter.isIndividualJobUrl(jobs.first().url, jobs.first().title))
    }

    @Test
    fun parsesUnstopPublicJsonIntoIndividualLeafUrls() {
        val json = """
            {
              "data": {
                "data": [
                  {
                    "id": 987654,
                    "title": "Software Engineering Intern",
                    "organisation": { "name": "TechCorp" },
                    "locations": ["Remote"]
                  }
                ]
              }
            }
        """.trimIndent()

        val jobs = FeedScanner.parseUnstopPublicJson(json, "internships")
        assertEquals(1, jobs.size)
        assertEquals("https://unstop.com/internships/software-engineering-intern-987654", jobs.first().url)
        assertTrue(jobs.first().isRemote)
        assertTrue(JobUrlFilter.isIndividualJobUrl(jobs.first().url, jobs.first().title))
    }

    @Test
    fun parsesInternshalaListingHtmlIntoIndividualDetailUrls() {
        val html = """
            <div class="individual_internship">
              <h3 class="job-internship-name">
                <a href="/internship/detail/android-app-development-internship-in-delhi-at-startup1234">Android App Development</a>
              </h3>
              <p class="company-name">StartupXYZ</p>
              <div class="locations">Delhi</div>
              <span class="stipend">₹ 15,000 /month</span>
            </div>
        """.trimIndent()

        val jobs = FeedScanner.parseInternshalaListingHtml(html)
        assertEquals(1, jobs.size)
        assertEquals(
            "https://internshala.com/internship/detail/android-app-development-internship-in-delhi-at-startup1234",
            jobs.first().url
        )
        assertEquals("StartupXYZ", jobs.first().company)
        assertTrue(JobUrlFilter.isIndividualJobUrl(jobs.first().url, jobs.first().title))
    }
}
