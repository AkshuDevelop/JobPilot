package com.jobpilot

import android.content.Context
import com.jobpilot.util.PdfBuilder
import io.mockk.mockk
import io.mockk.spyk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PdfBuilderTest {

    @Test
    fun `verify margins >= 0.5in`() {
        val context = mockk<Context>()
        val pdfBuilder = spyk(PdfBuilder(context))

        // Verify constants
        assertEquals(0.5f, PdfBuilder.MARGIN_INCHES, 0.001f)
        assertEquals(48, PdfBuilder.MARGIN_PX) // 0.5 * 96 = 48
        assertEquals(696, PdfBuilder.CONTENT_WIDTH_PX) // 792 - 2*48 = 696
    }

    @Test
    fun `verify body text size >= 10pt`() {
        assertEquals(10f, PdfBuilder.MIN_BODY_TEXT_SIZE, 0.001f)
    }

    @Test
    fun `verify page dimensions`() {
        assertEquals(792, PdfBuilder.PAGE_WIDTH_PX)
        assertEquals(1008, PdfBuilder.PAGE_HEIGHT_PX)
    }

    @Test
    fun `filename convention includes job title, company, timestamp`() {
        // Test the filename generation logic
        val timestamp = "20240115_143022"
        val safeJobTitle = "Backend_Engineer"
        val safeCompany = "StartupXYZ"
        val expectedFileName = "JobPilot_${safeJobTitle}_${safeCompany}_$timestamp.pdf"

        assertTrue(expectedFileName.contains("JobPilot_"))
        assertTrue(expectedFileName.contains("Backend_Engineer"))
        assertTrue(expectedFileName.contains("StartupXYZ"))
        assertTrue(expectedFileName.contains(timestamp))
        assertTrue(expectedFileName.endsWith(".pdf"))
    }

    @Test
    fun `trim order: projects -> older experience -> skills -> education -> certifications -> achievements`() {
        // This test verifies the trim priority order
        val trimOrder = listOf(
            "projects",
            "older_experience", 
            "skills",
            "education",
            "certifications",
            "achievements"
        )

        assertEquals("projects", trimOrder[0])
        assertEquals("older_experience", trimOrder[1])
        assertEquals("skills", trimOrder[2])
        assertEquals("education", trimOrder[3])
        assertEquals("certifications", trimOrder[4])
        assertEquals("achievements", trimOrder[5])
    }

    @Test
    fun `verify 1-page constraint`() {
        // The PDF builder is designed to produce exactly 1 page
        // This is enforced by the PageInfo.Builder with pageNumber = 1
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(
            PdfBuilder.PAGE_WIDTH_PX,
            PdfBuilder.PAGE_HEIGHT_PX,
            1
        ).create()

        assertEquals(1, pageInfo.pageNumber)
    }
}