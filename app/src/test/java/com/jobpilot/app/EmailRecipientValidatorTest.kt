package com.jobpilot.app

import com.jobpilot.app.automation.EmailRecipientValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailRecipientValidatorTest {

    @Test
    fun blocksJobBoardDomainsAndGenericRoleMailboxes() {
        val blocked = listOf(
            "complaints@internshala.com",
            "support@naukri.com",
            "noreply@linkedin.com",
            "no-reply@indeed.com",
            "privacy@unstop.com",
            "legal@wellfound.com",
            "grievance@instahyre.com",
            "help@glassdoor.com",
            "support@internshala.com",
            "notifications@naukri.com"
        )
        blocked.forEach { email ->
            assertTrue("Expected BLOCKED: $email", EmailRecipientValidator.isBlocked(email))
            assertEquals(EmailRecipientValidator.Classification.BLOCKED, EmailRecipientValidator.classify(email))
        }
    }

    @Test
    fun demotesGenericInfoAndContactInboxes() {
        val demoted = listOf("info@acmetech.io", "contact@acmetech.io", "hello@acmetech.io")
        demoted.forEach { email ->
            assertFalse("Expected not blocked: $email", EmailRecipientValidator.isBlocked(email))
            assertEquals(
                EmailRecipientValidator.Classification.DEMOTED,
                EmailRecipientValidator.classify(email)
            )
        }
    }

    @Test
    fun clearsRealWorkEmails() {
        val clear = listOf(
            "hr@acmetech.io",
            "talent.acquisition@acmetech.io",
            "meera.kulkarni@razorpay.com",
            "jobs+apply@startup.in"
        )
        clear.forEach { email ->
            assertFalse("Expected not blocked: $email", EmailRecipientValidator.isBlocked(email))
            assertFalse("Expected not demoted: $email", EmailRecipientValidator.isDemoted(email))
            assertEquals(EmailRecipientValidator.Classification.CLEAR, EmailRecipientValidator.classify(email))
        }
    }

    @Test
    fun rejectsMalformedAddresses() {
        assertTrue(EmailRecipientValidator.isBlocked("not-an-email"))
        assertTrue(EmailRecipientValidator.isBlocked("@domain.com"))
        assertTrue(EmailRecipientValidator.isBlocked("user@"))
        assertTrue(EmailRecipientValidator.isBlocked(""))
    }
}
