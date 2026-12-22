package com.jobpilot.app

import com.jobpilot.app.data.network.ManualPostParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualPostParserTest {

    private val parser = ManualPostParser()

    @Test
    fun parseBlankText_returnsEmptyDefaults() {
        val result = parser.parse("   \n\t  ")
        assertEquals("", result.title)
        assertEquals("", result.company)
        assertEquals("", result.url)
        assertEquals("", result.contactEmail)
        assertFalse(result.isRemote)
        assertFalse(result.isNcr)
    }

    @Test
    fun parseLinkedInPostWithGoogleFormAndEmail_extractsAllFields() {
        val post = """
            We are hiring at Acme Labs!
            Role: Android Developer Intern
            Location: Remote / Noida
            Please reach out to Priya Verma at hiring@acmelabs.io
            Apply here: https://docs.google.com/forms/d/e/1FAIpQLSe12345/viewform
            Company page: https://www.linkedin.com/company/acmelabs
        """.trimIndent()

        val result = parser.parse(post)

        assertEquals("Android Developer Intern", result.title)
        assertEquals("Acme Labs", result.company)
        assertEquals("hiring@acmelabs.io", result.contactEmail)
        assertEquals("Priya Verma", result.contactName)
        assertEquals("https://docs.google.com/forms/d/e/1FAIpQLSe12345/viewform", result.url)
        assertEquals("Google Form", result.source)
        assertTrue(result.isRemote)
        assertTrue(result.isNcr)
        assertEquals("Remote / Noida", result.location)
    }

    @Test
    fun parseAtsUrl_prefersGreenhouseOverGeneralLinks() {
        val post = """
            Check out our blog: https://example.com/blog/engineering
            Job Title: Software Engineer Fresher
            Company: NovaGrid
            Apply now: https://boards.greenhouse.io/novagrid/jobs/987654).
            Based in Gurugram (on-site).
        """.trimIndent()

        val result = parser.parse(post)

        assertEquals("Software Engineer Fresher", result.title)
        assertEquals("NovaGrid", result.company)
        assertEquals("https://boards.greenhouse.io/novagrid/jobs/987654", result.url)
        assertEquals("Greenhouse", result.source)
        assertFalse(result.isRemote)
        assertTrue(result.isNcr)
    }

    @Test
    fun parseEmailDomain_infersCompanyWhenNotFreeProvider() {
        val post = """
            Hiring a Backend Developer (WFH)
            Send resume to careers@orbitpay.com
        """.trimIndent()

        val result = parser.parse(post)

        assertEquals("careers@orbitpay.com", result.contactEmail)
        assertEquals("Orbitpay", result.company)
        assertTrue(result.isRemote)
        assertFalse(result.isNcr)
        assertEquals("Remote", result.location)
    }

    @Test
    fun parseFreeEmailDomain_doesNotUseGmailAsCompany() {
        val post = """
            Hiring a Flutter Developer
            Send CV to founder.xyz@gmail.com
        """.trimIndent()

        val result = parser.parse(post)

        assertEquals("founder.xyz@gmail.com", result.contactEmail)
        assertEquals("", result.company)
    }
}
