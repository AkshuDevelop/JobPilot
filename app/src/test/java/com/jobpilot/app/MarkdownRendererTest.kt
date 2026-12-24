package com.jobpilot.app

import com.jobpilot.app.ui.components.markdownToAnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownRendererTest {

    private fun plain(annotated: androidx.compose.ui.text.AnnotatedString): String = annotated.text

    @Test
    fun plainTextPassesThroughUnchanged() {
        assertEquals("Hello JobPilot Assistant", plain(markdownToAnnotatedString("Hello JobPilot Assistant")))
    }

    @Test
    fun boldMarkdownStripsAsterisks() {
        assertEquals("This is bold text", plain(markdownToAnnotatedString("This is **bold** text")))
    }

    @Test
    fun italicMarkdownStripsAsterisks() {
        assertEquals("This is italic text", plain(markdownToAnnotatedString("This is *italic* text")))
    }

    @Test
    fun codeMarkdownStripsBackticks() {
        assertEquals("Use runCatching here", plain(markdownToAnnotatedString("Use `runCatching` here")))
    }

    @Test
    fun linkMarkdownKeepsLabelDropsUrl() {
        assertEquals("See GitHub", plain(markdownToAnnotatedString("See [GitHub](https://github.com/AkshuDevelop/JobPilot)")))
    }

    @Test
    fun multipleFormatsInOneString() {
        assertEquals(
            "Bold and italic and code and link",
            plain(markdownToAnnotatedString("**Bold** and *italic* and `code` and [link](https://example.com)"))
        )
    }

    @Test
    fun unmatchedDelimitersAreEmittedLiterally() {
        assertEquals("Incomplete *bold", plain(markdownToAnnotatedString("Incomplete *bold")))
    }
}
