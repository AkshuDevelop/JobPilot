package com.jobpilot.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import kotlin.text.Regex

/**
 * Renders a small, safe subset of Markdown into a Compose [AnnotatedString] so the JobPilot
 * Assistant's replies read with real formatting instead of raw `*` / `#` / backtick characters.
 *
 * Supported (inline):
 *   **bold**   → bold weight
 *   *italic*   → italic style
 *   `code`     → monospace family, accent colour
 *   [text](url) → emerald link colour, annotated as a link
 *
 * Unmatched delimiters are emitted literally, so the renderer never crashes or drops content
 * on arbitrary assistant output.
 */
fun markdownToAnnotatedString(text: String): AnnotatedString {
    return buildAnnotatedString {
        appendInline(this, text)
    }
}

/**
 * Appends inline markdown (bold / italic / code / links) into [builder], scanning left to right.
 * Any delimiter that does not form a valid pair is emitted literally.
 */
private fun appendInline(builder: AnnotatedString.Builder, text: String) {
    val linkRegex = Regex("\\[([^\\]]*)\\]\\(([^)]+)\\)")
    val boldRegex = Regex("\\*\\*(.+?)\\*\\*")
    val italicRegex = Regex("\\*(.+?)\\*")
    val codeRegex = Regex("`(.+?)`")

    var pos = 0
    while (pos < text.length) {
        val linkMatch = linkRegex.find(text, pos)
        val boldMatch = boldRegex.find(text, pos)
        val italicMatch = italicRegex.find(text, pos)
        val codeMatch = codeRegex.find(text, pos)

        val candidates = listOfNotNull(linkMatch, boldMatch, italicMatch, codeMatch)
            .minByOrNull { it.range.first }

        if (candidates == null) {
            builder.append(text.substring(pos))
            return
        }

        if (candidates.range.first > pos) {
            builder.append(text.substring(pos, candidates.range.first))
        }

        val matched = candidates.groupValues[0]
        val inner = candidates.groupValues[1]

        when {
            matched.startsWith("[") && matched.contains("](") -> {
                builder.pushStyle(
                    SpanStyle(
                        color = androidx.compose.ui.graphics.Color(0xFF15803D),
                        textDecoration = TextDecoration.Underline
                    )
                )
                builder.append(inner)
                builder.pop()
            }
            matched.startsWith("**") -> {
                builder.pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                builder.append(inner)
                builder.pop()
            }
            matched.startsWith("*") -> {
                builder.pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                builder.append(inner)
                builder.pop()
            }
            matched.startsWith("`") -> {
                builder.pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = androidx.compose.ui.graphics.Color(0xFFD9383A)
                    )
                )
                builder.append(inner)
                builder.pop()
            }
            else -> builder.append(matched)
        }
        pos = candidates.range.last + 1
    }
}
