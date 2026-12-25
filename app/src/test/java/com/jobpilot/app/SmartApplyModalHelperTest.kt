package com.jobpilot.app

import com.jobpilot.app.automation.SmartApplyModalHelper
import com.jobpilot.app.ui.components.computeCompanyInitials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartApplyModalHelperTest {

    @Test
    fun dedupeJobTitle_removesRepeatedTitlePhrases() {
        assertEquals(
            "AI Engineer Intern",
            SmartApplyModalHelper.dedupeJobTitle("AI Engineer Intern AI Engineer Intern")
        )
        assertEquals(
            "Software Engineer",
            SmartApplyModalHelper.dedupeJobTitle("Software Engineer   Software Engineer")
        )
        assertEquals(
            "Android Developer",
            SmartApplyModalHelper.dedupeJobTitle("Android Developer")
        )
    }

    @Test
    fun modalVisibilityJs_enforcesOpaqueBackgroundAndScrollIntoView() {
        val js = SmartApplyModalHelper.buildModalVisibilityJs()
        assertTrue(js.contains("background-color"))
        assertTrue(js.contains("z-index"))
        assertTrue(js.contains("scrollIntoView"))
        assertTrue(js.contains("overflow-y"))
    }

    @Test
    fun visibleSubmitCheckJs_checksBoundingClientRectVisibility() {
        val js = SmartApplyModalHelper.buildVisibleSubmitCheckJs()
        assertTrue(js.contains("getBoundingClientRect"))
        assertTrue(js.contains("submit application"))
    }

    @Test
    fun computeCompanyInitials_returnsAlphanumericOnly() {
        assertEquals("CO", computeCompanyInitials("Comify"))
        assertEquals("HU", computeCompanyInitials("Huru"))
        assertEquals("CC", computeCompanyInitials("C-Corp"))
        assertEquals("JP", computeCompanyInitials("   "))
    }

    @Test
    fun sanitizePopupUrl_allowsOnlyHttpAndHttps() {
        assertEquals(
            "https://jobs.example.com/apply?id=123",
            SmartApplyModalHelper.sanitizePopupUrl("  https://jobs.example.com/apply?id=123  ")
        )
        assertEquals(
            "http://example.com/form",
            SmartApplyModalHelper.sanitizePopupUrl("http://example.com/form")
        )
        assertEquals(null, SmartApplyModalHelper.sanitizePopupUrl("javascript:alert(1)"))
        assertEquals(null, SmartApplyModalHelper.sanitizePopupUrl("intent://foo"))
        assertEquals(null, SmartApplyModalHelper.sanitizePopupUrl("about:blank"))
        assertEquals(null, SmartApplyModalHelper.sanitizePopupUrl("   "))
        assertEquals(null, SmartApplyModalHelper.sanitizePopupUrl(null))
    }

    @Test
    fun webViewSources_neverAssignParentWebViewToTransport() {
        val candidates = listOf(
            java.io.File("src/main/java/com/jobpilot/app/automation/SmartApplyWebView.kt"),
            java.io.File("src/main/java/com/jobpilot/app/ui/sheets/PortalLoginSheet.kt")
        )
        val selfAssignPattern = Regex("""transport\.webView\s*=\s*(view|parentWebView|this)\b""")
        for (file in candidates) {
            if (!file.exists()) continue
            val codeOnly = file.readLines()
                .filterNot { it.trimStart().startsWith("//") || it.trimStart().startsWith("*") }
                .joinToString("\n")
            assertTrue(
                "Unsafe transport.webView self-assignment found in ${file.path}",
                !selfAssignPattern.containsMatchIn(codeOnly)
            )
        }
    }
}
