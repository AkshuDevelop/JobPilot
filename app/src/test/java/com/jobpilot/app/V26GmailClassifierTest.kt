package com.jobpilot.app

import com.jobpilot.app.automation.validation.BoundaryResult
import com.jobpilot.app.automation.validation.Clock
import com.jobpilot.app.automation.validation.GmailClient
import com.jobpilot.app.automation.validation.GmailMessageSummary
import com.jobpilot.app.data.db.ReferralEntity
import com.jobpilot.app.data.model.ReferralStatus
import com.jobpilot.app.data.work.GmailReplyTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V26GmailClassifierTest {

    private val userEmail = "akshay@example.com"
    private val dayMs = 86_400_000L

    @Test
    fun classifyInboundMessage_inboxReply_returnsReplied() {
        val status = GmailReplyTracker.classifyInboundMessage(
            from = "Priya Sharma <priya@acmetech.io>",
            subject = "Re: Referral for Android Intern",
            snippet = "Happy to refer you! Please share your resume.",
            isSpam = false,
            userEmail = userEmail
        )
        assertEquals(ReferralStatus.REPLIED.name, status)
    }

    @Test
    fun classifyInboundMessage_spamReply_returnsRepliedInSpam() {
        val status = GmailReplyTracker.classifyInboundMessage(
            from = "Recruiter <recruiter@startup.io>",
            subject = "Re: Quick question",
            snippet = "Let's chat next week about the role.",
            isSpam = true,
            userEmail = userEmail
        )
        assertEquals(ReferralStatus.REPLIED_IN_SPAM.name, status)
    }

    @Test
    fun classifyInboundMessage_selfSent_returnsNull() {
        assertNull(
            GmailReplyTracker.classifyInboundMessage(
                from = "Akshay <AKSHAY@EXAMPLE.COM>",
                subject = "Referral request",
                snippet = "Hi, following up on my application.",
                isSpam = false,
                userEmail = userEmail
            )
        )
        assertNull(
            GmailReplyTracker.classifyInboundMessage(
                from = "akshay@example.com",
                subject = "Sent copy",
                snippet = "Checking in",
                isSpam = true,
                userEmail = "  akshay@example.com "
            )
        )
    }

    @Test
    fun classifyInboundMessage_similarAddressNotIgnoredAsSelf() {
        val status = GmailReplyTracker.classifyInboundMessage(
            from = "other.akshay@example.com",
            subject = "Re: Referral",
            snippet = "Sure, happy to help.",
            isSpam = false,
            userEmail = userEmail
        )
        assertEquals(ReferralStatus.REPLIED.name, status)
    }

    @Test
    fun classifyInboundMessage_bounceMarkers_returnBounced() {
        val cases = listOf(
            Triple("Mail Delivery Subsystem <mailer-daemon@googlemail.com>", "Failure", "Message blocked"),
            Triple("postmaster@corp.com", "Notice", "Could not deliver"),
            Triple("noreply@mx.net", "Delivery Status Notification (Failure)", "Error"),
            Triple("system@mx.net", "Undeliverable: Referral", "Try again"),
            Triple("system@mx.net", "Failed", "Address not found for user@corp.com"),
            Triple("system@mx.net", "SMTP error", "550 5.1.1 The email account does not exist"),
            Triple("system@mx.net", "Rejected", "Recipient rejected by server")
        )
        for ((from, subject, snippet) in cases) {
            val status = GmailReplyTracker.classifyInboundMessage(
                from = from,
                subject = subject,
                snippet = snippet,
                isSpam = true, // Bounce takes precedence over spam label
                userEmail = userEmail
            )
            assertEquals("Expected BOUNCED for ($from, $subject, $snippet)", ReferralStatus.BOUNCED.name, status)
        }
    }

    @Test
    fun classifyInboundMessage_autoReplyMarkers_returnAutoReply() {
        val cases = listOf(
            Triple("hr@corp.com", "Out of Office: Re: Referral", "I am away"),
            Triple("hr@corp.com", "Automatic reply: Android role", "Thanks for writing"),
            Triple("hr@corp.com", "Auto-Reply", "Currently unavailable"),
            Triple("hr@corp.com", "Re: Hello", "I am on vacation until Monday"),
            Triple("hr@corp.com", "Re: Hello", "I am away from office this week"),
            Triple("hr@corp.com", "Re: Hello", "I will respond when I return next Tuesday")
        )
        for ((from, subject, snippet) in cases) {
            val status = GmailReplyTracker.classifyInboundMessage(
                from = from,
                subject = subject,
                snippet = snippet,
                isSpam = true, // Auto-reply takes precedence over spam label
                userEmail = userEmail
            )
            assertEquals("Expected AUTO_REPLY for ($from, $subject, $snippet)", ReferralStatus.AUTO_REPLY.name, status)
        }
    }

    @Test
    fun isFollowUpDue_day5BoundaryAndNonSentStatuses() {
        val sentAt = 1_700_000_000_000L

        assertFalse(GmailReplyTracker.isFollowUpDue("SENT", sentAt, sentAt + 5 * dayMs - 1L))
        assertTrue(GmailReplyTracker.isFollowUpDue("SENT", sentAt, sentAt + 5 * dayMs))
        assertTrue(GmailReplyTracker.isFollowUpDue("SENT", sentAt, sentAt + 7 * dayMs))
        assertTrue(GmailReplyTracker.isFollowUpDue("SENT", sentAt, sentAt + 3 * dayMs, daysThreshold = 3L))

        // Invalid sentAt timestamp must never trigger follow-up
        assertFalse(GmailReplyTracker.isFollowUpDue("SENT", 0L, sentAt + 10 * dayMs))
        assertFalse(GmailReplyTracker.isFollowUpDue("SENT", -1L, sentAt + 10 * dayMs))

        // Non-SENT statuses must never be overwritten as FOLLOW_UP_DUE
        val protectedStatuses = listOf(
            ReferralStatus.REPLIED.name,
            ReferralStatus.REPLIED_IN_SPAM.name,
            ReferralStatus.BOUNCED.name,
            ReferralStatus.AUTO_REPLY.name,
            ReferralStatus.FOLLOW_UP_DUE.name,
            ReferralStatus.PENDING.name,
            ReferralStatus.DISMISSED.name,
            ""
        )
        for (status in protectedStatuses) {
            assertFalse("Expected false for $status", GmailReplyTracker.isFollowUpDue(status, sentAt, sentAt + 10 * dayMs))
        }
    }

    @Test
    fun classifyPlatformSender_recognizesAllKnownPlatformsAndIgnoresOthers() {
        assertEquals("Internshala", GmailReplyTracker.classifyPlatformSender("Internshala <noreply@internshala.com>"))
        assertEquals("LinkedIn", GmailReplyTracker.classifyPlatformSender("LinkedIn Jobs <jobs-noreply@linkedin.com>"))
        assertEquals("Naukri", GmailReplyTracker.classifyPlatformSender("Naukri Alerts <alerts@mail.naukri.com>"))
        assertEquals("Wellfound", GmailReplyTracker.classifyPlatformSender("Wellfound <team@wellfound.com>"))
        assertEquals("Unstop", GmailReplyTracker.classifyPlatformSender("Unstop <info@unstop.com>"))
        assertEquals("Instahyre", GmailReplyTracker.classifyPlatformSender("Instahyre <opportunities@instahyre.com>"))

        assertNull(GmailReplyTracker.classifyPlatformSender("recruiter@acmetech.io"))
        assertNull(GmailReplyTracker.classifyPlatformSender(""))
    }

    @Test
    fun pollWithBoundaries_classifiesRepliesIgnoresSelfAndMarksOverdue() = runBlocking {
        val sentAt = 1_700_000_000_000L
        val fakeClock = object : Clock {
            override fun nowMs(): Long = sentAt + 6 * dayMs
            override suspend fun sleepMs(durationMs: Long) {}
        }
        val refs = listOf(
            ReferralEntity(id = 1L, threadId = "t-reply", replyStatus = "SENT", sentAt = sentAt),
            ReferralEntity(id = 2L, threadId = "t-spam", replyStatus = "SENT", sentAt = sentAt),
            ReferralEntity(id = 3L, threadId = "t-bounce", replyStatus = "SENT", sentAt = sentAt),
            ReferralEntity(id = 4L, threadId = "t-overdue", replyStatus = "SENT", sentAt = sentAt),
            ReferralEntity(id = 5L, threadId = "t-recent", replyStatus = "SENT", sentAt = sentAt + 3 * dayMs)
        )
        val fakeGmail = object : GmailClient {
            override suspend fun listRecentMessages(
                query: String,
                maxResults: Int,
                includeSpamTrash: Boolean
            ): BoundaryResult<List<GmailMessageSummary>> = BoundaryResult.Ok(
                listOf(
                    GmailMessageSummary("m1", "t-reply", "Akshay <$userEmail>", "Re:", "Self copy"),
                    GmailMessageSummary("m2", "t-reply", "hr@acme.io", "Out of Office", "On vacation"),
                    GmailMessageSummary("m3", "t-reply", "hr@acme.io", "Re: Referral", "Happy to refer!"),
                    GmailMessageSummary("m4", "t-spam", "lead@foo.io", "Re: Referral", "Got it", isSpam = true),
                    GmailMessageSummary("m5", "t-bounce", "mailer-daemon@google.com", "Delivery Status Notification", "550 5.1.1")
                )
            )

            override suspend fun sendMessage(to: String, subject: String, body: String): BoundaryResult<String> =
                BoundaryResult.Err("READONLY", "Not used")
        }

        val res = GmailReplyTracker.pollWithBoundaries(
            gmailClient = fakeGmail,
            sentReferrals = refs,
            userEmail = userEmail,
            clock = fakeClock
        )
        assertTrue(res is BoundaryResult.Ok)
        val byId = (res as BoundaryResult.Ok).value.associate { it.first.id to it.second }
        assertEquals(ReferralStatus.REPLIED.name, byId[1L])
        assertEquals(ReferralStatus.REPLIED_IN_SPAM.name, byId[2L])
        assertEquals(ReferralStatus.BOUNCED.name, byId[3L])
        assertEquals(ReferralStatus.FOLLOW_UP_DUE.name, byId[4L])
        assertNull(byId[5L])
    }
}
