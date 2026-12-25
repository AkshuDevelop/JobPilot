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
}
