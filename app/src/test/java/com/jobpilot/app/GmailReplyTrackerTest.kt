package com.jobpilot.app

import com.jobpilot.app.data.work.GmailReplyTracker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GmailReplyTrackerTest {

    @Test
    fun replyMatches_matchesByThreadId() {
        assertTrue(GmailReplyTracker.replyMatches(
            msgThreadId = "thread-123",
            inReplyTo = "",
            references = "",
            from = "hr@acmetech.io",
            refThreadId = "thread-123",
            refMessageId = "",
            refCompanyDomain = ""
        ))
    }

    @Test
    fun replyMatches_matchesByMessageIdInReplyTo() {
        assertTrue(GmailReplyTracker.replyMatches(
            msgThreadId = "thread-456",
            inReplyTo = "<msg-789@acmetech.io>",
            references = "",
            from = "hr@acmetech.io",
            refThreadId = "",
            refMessageId = "msg-789@acmetech.io",
            refCompanyDomain = ""
        ))
    }

    @Test
    fun replyMatches_matchesByMessageIdInReferences() {
        assertTrue(GmailReplyTracker.replyMatches(
            msgThreadId = "thread-456",
            inReplyTo = "",
            references = "<msg-789@acmetech.io>",
            from = "hr@acmetech.io",
            refThreadId = "",
            refMessageId = "msg-789@acmetech.io",
            refCompanyDomain = ""
        ))
    }

    @Test
    fun replyMatches_matchesByCompanyDomain() {
        assertTrue(GmailReplyTracker.replyMatches(
            msgThreadId = "thread-999",
            inReplyTo = "",
            references = "",
            from = "Recruiter <recruiter@acmetech.io>",
            refThreadId = "",
            refMessageId = "",
            refCompanyDomain = "acmetech.io"
        ))
    }

    @Test
    fun replyMatches_rejectsUnrelated() {
        assertFalse(GmailReplyTracker.replyMatches(
            msgThreadId = "thread-xyz",
            inReplyTo = "",
            references = "",
            from = "random@other.com",
            refThreadId = "thread-123",
            refMessageId = "msg-1",
            refCompanyDomain = "acmetech.io"
        ))
    }

    @Test
    fun replyMatches_blankFieldsAreSafe() {
        assertFalse(GmailReplyTracker.replyMatches(
            msgThreadId = "",
            inReplyTo = "",
            references = "",
            from = "",
            refThreadId = "",
            refMessageId = "",
            refCompanyDomain = ""
        ))
    }
}
