package com.jobpilot.app

import com.jobpilot.app.automation.SmartApplyPlaybook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartApplyPlaybookTest {

    @Test
    fun detect_matchesKnownPlatformsByUrl() {
        assertEquals("Internshala", SmartApplyPlaybook.detect("https://internshala.com/internship/detail/123")!!.name)
        assertEquals("Wellfound", SmartApplyPlaybook.detect("https://wellfound.com/jobs/123")!!.name)
        assertEquals("LinkedIn Easy Apply", SmartApplyPlaybook.detect("https://www.linkedin.com/jobs/view/4012345678")!!.name)
        assertEquals("Naukri", SmartApplyPlaybook.detect("https://www.naukri.com/job-listings-123")!!.name)
        assertEquals("Unstop", SmartApplyPlaybook.detect("https://unstop.com/internships/123")!!.name)
        assertEquals("Greenhouse", SmartApplyPlaybook.detect("https://boards.greenhouse.io/acmetech/jobs/456")!!.name)
        assertEquals("Lever", SmartApplyPlaybook.detect("https://jobs.lever.co/acmetech/12345")!!.name)
        assertEquals("Ashby", SmartApplyPlaybook.detect("https://jobs.ashbyhq.com/acmetech/12345")!!.name)
        assertEquals("Workday", SmartApplyPlaybook.detect("https://acme.myworkdayjobs.com/en-US/Careers/job/123")!!.name)
        assertEquals("Google Forms", SmartApplyPlaybook.detect("https://docs.google.com/forms/d/e/1FAIpQLSc/viewform")!!.name)
    }

    @Test
    fun detect_returnsNullForUnknownPortal() {
        assertNull(SmartApplyPlaybook.detect("https://example.com/careers"))
        assertNull(SmartApplyPlaybook.detect(""))
    }

    @Test
    fun detect_isCaseInsensitive() {
        assertEquals("Internshala", SmartApplyPlaybook.detect("HTTPS://INTERNSHALA.COM/INTERNSHIP/DETAIL/123")!!.name)
    }

    @Test
    fun normalizeActionType_mapsAliases() {
        assertEquals("fill", SmartApplyPlaybook.normalizeActionType("TYPE"))
        assertEquals("attach_pdf", SmartApplyPlaybook.normalizeActionType("UPLOAD_RESUME"))
        assertEquals("attach_pdf", SmartApplyPlaybook.normalizeActionType("attach_resume"))
        assertEquals("click", SmartApplyPlaybook.normalizeActionType("CLICK"))
        assertEquals("select_option", SmartApplyPlaybook.normalizeActionType("SELECT_OPTION"))
        assertEquals("done", SmartApplyPlaybook.normalizeActionType("done"))
    }

    @Test
    fun systemPromptFor_includesPlatformHint() {
        val hint = SmartApplyPlaybook.systemPromptFor("https://wellfound.com/jobs/123")
        assertTrue(hint.contains("WELLFOUND"))
        assertTrue(hint.contains("React"))
        assertTrue(hint.contains("combobox"))
    }

    @Test
    fun systemPromptFor_returnsGenericGuidanceForUnknown() {
        val hint = SmartApplyPlaybook.systemPromptFor("https://example.com/xyz")
        assertTrue(hint.isNotBlank())
    }

    @Test
    fun allPlatforms_isNonEmpty() {
        assertTrue(SmartApplyPlaybook.allPlatforms.isNotEmpty())
    }
}
