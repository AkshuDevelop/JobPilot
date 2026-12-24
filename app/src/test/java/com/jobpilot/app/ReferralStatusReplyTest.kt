package com.jobpilot.app

import com.jobpilot.app.data.model.ReferralStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReferralStatusReplyTest {

    @Test
    fun isHumanReply_recognizesRealReplies() {
        assertTrue(ReferralStatus.isHumanReply(ReferralStatus.REPLIED.name))
        assertTrue(ReferralStatus.isHumanReply(ReferralStatus.REPLIED_IN_SPAM.name))
        assertFalse(ReferralStatus.isHumanReply(ReferralStatus.SENT.name))
        assertFalse(ReferralStatus.isHumanReply(ReferralStatus.PENDING.name))
        assertFalse(ReferralStatus.isHumanReply(ReferralStatus.BOUNCED.name))
        assertFalse(ReferralStatus.isHumanReply(ReferralStatus.AUTO_REPLY.name))
        assertFalse(ReferralStatus.isHumanReply(ReferralStatus.FOLLOW_UP_DUE.name))
        assertFalse(ReferralStatus.isHumanReply(ReferralStatus.DISMISSED.name))
    }

    @Test
    fun fromString_parsesAllNewReplyStatuses() {
        assertEquals(ReferralStatus.REPLIED, ReferralStatus.fromString("REPLIED"))
        assertEquals(ReferralStatus.REPLIED_IN_SPAM, ReferralStatus.fromString("REPLIED_IN_SPAM"))
        assertEquals(ReferralStatus.BOUNCED, ReferralStatus.fromString("BOUNCED"))
        assertEquals(ReferralStatus.AUTO_REPLY, ReferralStatus.fromString("AUTO_REPLY"))
        assertEquals(ReferralStatus.FOLLOW_UP_DUE, ReferralStatus.fromString("FOLLOW_UP_DUE"))
        assertEquals(ReferralStatus.PENDING, ReferralStatus.fromString("unknown_status"))
    }

    @Test
    fun labels_matchEnumNames() {
        assertEquals("Replied", ReferralStatus.REPLIED.label)
        assertEquals("Replied (Spam)", ReferralStatus.REPLIED_IN_SPAM.label)
        assertEquals("Bounced", ReferralStatus.BOUNCED.label)
        assertEquals("Auto Reply", ReferralStatus.AUTO_REPLY.label)
        assertEquals("Follow Up Due", ReferralStatus.FOLLOW_UP_DUE.label)
    }
}
