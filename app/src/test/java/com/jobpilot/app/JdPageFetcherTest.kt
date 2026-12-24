package com.jobpilot.app

import com.jobpilot.app.data.network.JdPageFetcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JdPageFetcherTest {

    @Test
    fun extractFromHtml_blocksJobBoardAndGenericRoleEmails() {
        val html = """
            <html><body>
            <article>
              Apply now at Acme Tech.
              Contact: complaints@internshala.com (board mailbox - blocked)
              Contact: support@naukri.com (board mailbox - blocked)
              Contact: noreply@linkedin.com (blocked)
              Contact: hr@acmetech.io (real recruiter - kept)
              Contact: info@acmetech.io (generic inbox - kept, demoted)
            </article>
            </body></html>
        """.trimIndent()

        val details = JdPageFetcher(okhttp3.OkHttpClient()).extractFromHtml(html, "https://acmetech.io/job/1")

        assertFalse("complaints@internshala.com must be blocked", details.contactEmails.any { it.contains("internshala") })
        assertFalse("support@naukri.com must be blocked", details.contactEmails.any { it.contains("naukri") })
        assertFalse("noreply@linkedin.com must be blocked", details.contactEmails.any { it.contains("linkedin") })
        assertTrue("hr@acmetech.io must be kept", details.contactEmails.any { it.contains("acmetech.io") && it.contains("hr") })
    }

    @Test
    fun extractFromHtml_keepsOnlyFiveEmails() {
        val emails = List(7) { i -> "user$i@company$i.io" }.joinToString(", ")
        val html = "<html><body><article>Contact: $emails</article></body></html>"
        val details = JdPageFetcher(okhttp3.OkHttpClient()).extractFromHtml(html)
        assertTrue("Should cap at 5 emails, got ${details.contactEmails.size}", details.contactEmails.size <= 5)
    }
}
