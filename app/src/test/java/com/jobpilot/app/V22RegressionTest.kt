package com.jobpilot.app

import com.jobpilot.app.automation.ReferralFinder
import com.jobpilot.app.automation.SmartApplyAgent
import com.jobpilot.app.automation.SmartApplyModalHelper
import com.jobpilot.app.automation.SmartApplyPlaybook
import com.jobpilot.app.data.model.JobValidityChecker
import com.jobpilot.app.data.model.LocationClusterHelper
import com.jobpilot.app.data.network.JdPageFetcher
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V22RegressionTest {

    @Test
    fun smartApplyAgent_extractDomElementCount_parsesSnapshotAndHandlesInvalid() {
        val snap = """{"url":"https://linkedin.com/jobs/view/123","interactiveElements":[{"idx":0},{"idx":1},{"idx":2}]}"""
        assertEquals(3, SmartApplyAgent.extractDomElementCount(snap))
        assertEquals(0, SmartApplyAgent.extractDomElementCount(""))
        assertEquals(0, SmartApplyAgent.extractDomElementCount("not json"))
    }

    @Test
    fun modalVisibilityJs_installsMutationObserverForSpaModals() {
        val js = SmartApplyModalHelper.buildModalVisibilityJs()
        assertTrue(js.contains("MutationObserver"))
        assertTrue(js.contains("__jpModalObsInstalled"))
        assertTrue(js.contains("artdeco-modal"))
    }

    @Test
    fun referralFinder_extractEmailsFromHtml_keepsMailtoAndHiringMailboxesAndBlocksPortal() {
        val html = """
            <html><body>
              <a href="mailto:careers@acmetech.in?subject=Hi">Apply</a>
              <a href="mailto:complaints@internshala.com">Complaint</a>
              <p>Reach hr@acmetech.in or priya.sharma@acmetech.in or support@acmetech.in</p>
            </body></html>
        """.trimIndent()
        val emails = ReferralFinder.extractEmailsFromHtml(html, "acmetech.in")
        assertTrue(emails.contains("careers@acmetech.in"))
        assertTrue(emails.contains("hr@acmetech.in"))
        assertTrue(emails.contains("priya.sharma@acmetech.in"))
        assertFalse(emails.contains("complaints@internshala.com"))
        assertFalse(emails.contains("support@acmetech.in"))
    }

    @Test
    fun referralFinder_isAllowedHiringMailbox_allowsCareersBlocksSupportAndPortal() {
        assertTrue(ReferralFinder.isAllowedHiringMailbox("careers@acmetech.in"))
        assertTrue(ReferralFinder.isAllowedHiringMailbox("hr@acmetech.com"))
        assertTrue(ReferralFinder.isAllowedHiringMailbox("talent@startup.io"))
        assertFalse(ReferralFinder.isAllowedHiringMailbox("support@acmetech.com"))
        assertFalse(ReferralFinder.isAllowedHiringMailbox("complaints@internshala.com"))
    }

    @Test
    fun jdPageFetcher_detectClosedReason_identifiesClosedAndAllowsLive() {
        assertTrue(JdPageFetcher.detectClosedReason("Sorry, no longer accepting applications").isNotBlank())
        assertTrue(JdPageFetcher.detectClosedReason("This job expired yesterday.").isNotBlank())
        assertTrue(JdPageFetcher.detectClosedReason("Status: Position filled").isNotBlank())
        assertEquals("", JdPageFetcher.detectClosedReason("Join our Android team building Kotlin apps!"))
    }

    @Test
    fun jdPageFetcher_isPlaceholderCompany_rejectsPlaceholders() {
        assertTrue(JdPageFetcher.isPlaceholderCompany(""))
        assertTrue(JdPageFetcher.isPlaceholderCompany("Company"))
        assertTrue(JdPageFetcher.isPlaceholderCompany("unknown"))
        assertTrue(JdPageFetcher.isPlaceholderCompany("N/A"))
        assertTrue(JdPageFetcher.isPlaceholderCompany("Confidential"))
        assertFalse(JdPageFetcher.isPlaceholderCompany("Razorpay"))
    }

    @Test
    fun jdPageFetcher_extractCompanyName_readsJsonLdHiringOrganization() {
        val html = """
            <html>
              <head>
                <title>Android Intern | LinkedIn</title>
                <script type="application/ld+json">
                  {"@type":"JobPosting","hiringOrganization":{"@type":"Organization","name":"Zepto"}}
                </script>
              </head>
              <body><p>Build fast grocery apps in Kotlin.</p></body>
            </html>
        """.trimIndent()
        val company = JdPageFetcher.extractCompanyName(Jsoup.parse(html))
        assertEquals("Zepto", company)
    }

    @Test
    fun jobValidityChecker_rejectsNonDelhiInOfficeEvenWhenTaggedIndiaOrRemote() {
        val delhiExpanded = LocationClusterHelper.expandLocations("Delhi", expandNearby = true)
        assertEquals(
            "mumbai",
            JobValidityChecker.detectConflictingOfficeCity(
                title = "Android Developer",
                location = "India",
                description = "This is an in-office role based in Mumbai, 5 days a week.",
                expandedPreferred = delhiExpanded
            )
        )
        assertFalse(
            JobValidityChecker.passesDeterministicGate(
                title = "Software Engineer Intern",
                location = "Bengaluru (Hybrid)",
                description = "Work from office in Bengaluru.",
                userCountry = "India",
                preferredLocations = listOf("Delhi"),
                includeRemote = true,
                expandNearby = true
            ).passed
        )
        assertTrue(
            JobValidityChecker.passesDeterministicGate(
                title = "Android Intern",
                location = "Gurgaon",
                description = "On-site in Gurgaon Sector 44.",
                userCountry = "India",
                preferredLocations = listOf("Delhi"),
                includeRemote = true,
                expandNearby = true
            ).passed
        )
        assertTrue(
            JobValidityChecker.passesDeterministicGate(
                title = "Kotlin Developer",
                location = "Remote, India",
                description = "100% remote role across India.",
                userCountry = "India",
                preferredLocations = listOf("Delhi"),
                includeRemote = true,
                expandNearby = true,
                isRemote = true
            ).passed
        )
    }

    @Test
    fun smartApplyAgent_confirmationCheckAndInstahyrePlaybook() {
        assertTrue(SmartApplyAgent.isConfirmationPage("""{"visibleTextSnippet":"Thank you for applying to Acme!"}"""))
        assertFalse(SmartApplyAgent.isConfirmationPage("""{"visibleTextSnippet":"Fill your name and click Next"}"""))
        assertEquals("Instahyre", SmartApplyPlaybook.detect("https://www.instahyre.com/job-123/")?.name)
    }
}
