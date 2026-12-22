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

    @Test
    fun buildExpiryCookieHeaders_includesWildcardDomainAndSecureFlags() {
        val headers = PortalCookieHelper.buildExpiryCookieHeaders("nauk_at", "https://www.naukri.com")
        assertTrue(headers.any { it.contains("Domain=.naukri.com") && it.contains("Max-Age=0") })
        assertTrue(headers.any { it.contains("Domain=.naukri.com") && it.contains("Secure") && it.contains("HttpOnly") })
        assertTrue(headers.any { it.contains("Path=/; Secure") })
    }

    @Test
    fun parseInjectedCookies_supportsFullHeaderAndBareToken() {
        val fromHeader = PortalCookieHelper.parseInjectedCookies("foo=1; li_at=AQED_token_123; lang=en", "li_at")
        assertEquals(3, fromHeader.size)
        assertTrue(fromHeader.contains("li_at" to "AQED_token_123"))

        val fromBare = PortalCookieHelper.parseInjectedCookies("AQED_token_only_999", "li_at")
        assertEquals(listOf("li_at" to "AQED_token_only_999"), fromBare)
    }
}
