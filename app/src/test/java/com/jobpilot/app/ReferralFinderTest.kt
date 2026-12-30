package com.jobpilot.app

import com.jobpilot.app.automation.ReferralFinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReferralFinderTest {

    @Test
    fun roleBonusFor_prioritizesHrAndPeers() {
        assertEquals(0, ReferralFinder.roleBonusFor("Talent Acquisition", "Acme"))
        assertEquals(0, ReferralFinder.roleBonusFor("Campus Recruiter", "Acme"))
        assertEquals(0, ReferralFinder.roleBonusFor("People Ops", "Acme"))
        assertEquals(0, ReferralFinder.roleBonusFor("HR Manager", "Acme"))
        assertEquals(0, ReferralFinder.roleBonusFor("Hiring Manager", "Acme"))
        assertEquals(0, ReferralFinder.roleBonusFor("Technical Recruiter", "Acme"))

        assertEquals(1, ReferralFinder.roleBonusFor("Software Engineer", "Acme"))
        assertEquals(1, ReferralFinder.roleBonusFor("Android Developer", "Acme"))
        assertEquals(1, ReferralFinder.roleBonusFor("SWE", "Acme"))

        assertEquals(2, ReferralFinder.roleBonusFor("Alumni", "VIPS student"))
        assertEquals(2, ReferralFinder.roleBonusFor("Grad", "GGSIPU"))

        assertEquals(25, ReferralFinder.roleBonusFor("CEO", "Acme"))
        assertEquals(25, ReferralFinder.roleBonusFor("Founder", "Acme"))
        assertEquals(25, ReferralFinder.roleBonusFor("CTO", "Acme"))
        assertEquals(25, ReferralFinder.roleBonusFor("VP Engineering", "Acme"))
        assertEquals(25, ReferralFinder.roleBonusFor("Director", "Acme"))

        assertEquals(10, ReferralFinder.roleBonusFor("Account Manager", "Acme"))
    }

    @Test
    fun sourceRankFor_prefersVerifiedPersonalEmails() {
        assertEquals(0, ReferralFinder.sourceRankFor("Job Post", "priya.sharma@acmetech.io"))
        assertEquals(10, ReferralFinder.sourceRankFor("Apollo.io", "priya.sharma@acmetech.io"))
        assertEquals(12, ReferralFinder.sourceRankFor("Hunter.io", "priya.sharma@acmetech.io"))
        assertEquals(15, ReferralFinder.sourceRankFor("Web Discovery", "priya.sharma@acmetech.io"))
        assertEquals(20, ReferralFinder.sourceRankFor("Web Discovery", ""))
        assertEquals(20, ReferralFinder.sourceRankFor("Web Discovery", "info@acmetech.io"))
        assertEquals(60, ReferralFinder.sourceRankFor("Pattern Guess", "priya.sharma@acmetech.io"))
    }

    @Test
    fun patternFallbackEmail_buildsFirstLastDotDomain() {
        assertEquals("akshat.kumar@acmetech.io", ReferralFinder.patternFallbackEmail("Akshat", "Kumar", "acmetech.io"))
        assertEquals("a.b@x.io", ReferralFinder.patternFallbackEmail("A", "B", "x.io"))
    }

    @Test
    fun patternFallbackEmail_returnsNullWhenMissingParts() {
        assertNull(ReferralFinder.patternFallbackEmail("", "Kumar", "acmetech.io"))
        assertNull(ReferralFinder.patternFallbackEmail("Akshat", "", "acmetech.io"))
        assertNull(ReferralFinder.patternFallbackEmail("Akshat", "Kumar", ""))
        assertNull(ReferralFinder.patternFallbackEmail("", "", ""))
    }

    @Test
    fun domainResolves_acceptsKnownDomainsAndRejectsBogus() {
        assertTrue(ReferralFinder.domainResolves("google.com"))
        assertFalse(ReferralFinder.domainResolves("this-domain-definitely-does-not-exist-12345.invalid"))
        assertFalse(ReferralFinder.domainResolves(""))
        assertFalse(ReferralFinder.domainResolves("nodot"))
    }
}
