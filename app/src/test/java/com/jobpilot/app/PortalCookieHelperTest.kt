package com.jobpilot.app

import com.jobpilot.app.data.security.PortalCookieHelper
import com.jobpilot.app.data.security.PortalSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalCookieHelperTest {

    @Test
    fun hasValidAuthCookie_matchesExactCookieWithNonEmptyNonDeletedValue() {
        val authNames = listOf("li_at", "JSESSIONID")

        assertTrue(
            PortalCookieHelper.hasValidAuthCookie(
                rawCookieHeader = "foo=bar; li_at=AQEDAT_real_token_12345; lang=en",
                authCookieNames = authNames
            )
        )
        assertFalse(
            PortalCookieHelper.hasValidAuthCookie(
                rawCookieHeader = "li_at_other=token123; foo=bar",
                authCookieNames = authNames
            )
        )
        assertFalse(
            PortalCookieHelper.hasValidAuthCookie(
                rawCookieHeader = "li_at=; foo=bar",
                authCookieNames = authNames
            )
        )
        assertFalse(
            PortalCookieHelper.hasValidAuthCookie(
                rawCookieHeader = "li_at=deleted; foo=bar",
                authCookieNames = authNames
            )
        )
        assertFalse(
            PortalCookieHelper.hasValidAuthCookie(
                rawCookieHeader = null,
                authCookieNames = authNames
            )
        )
    }

    @Test
    fun resolveSessionStatus_handlesSignedInExpiredAndNotSignedIn() {
        assertEquals(
            PortalSessionStatus.SIGNED_IN,
            PortalCookieHelper.resolveSessionStatus(hasAuthCookie = true, previouslyConnected = false)
        )
        assertEquals(
            PortalSessionStatus.SIGNED_IN,
            PortalCookieHelper.resolveSessionStatus(hasAuthCookie = true, previouslyConnected = true)
        )
        assertEquals(
            PortalSessionStatus.SESSION_EXPIRED,
            PortalCookieHelper.resolveSessionStatus(hasAuthCookie = false, previouslyConnected = true)
        )
        assertEquals(
            PortalSessionStatus.NOT_SIGNED_IN,
            PortalCookieHelper.resolveSessionStatus(hasAuthCookie = false, previouslyConnected = false)
        )
    }
}
