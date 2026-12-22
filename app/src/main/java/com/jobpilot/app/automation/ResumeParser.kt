package com.jobpilot.app.automation

import android.content.Context
import android.net.Uri
import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.ResumeProfileData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

/**
 * Pure Android/Kotlin PDF text extractor & Master Resume importer.
 * Zero heavy external PDF dependencies: supports uncompressed PDF streams,
 * FlateDecode zlib streams, Tj/TJ text operators, and UTF-8 fallback scanning.
 */
class ResumeParser(
    private val context: Context,
    private val geminiClient: GeminiClient,
    private val json: Json
) {

    /**
     * Reads bytes from [uri] and extracts readable text from a PDF document.
     */
    suspend fun extractTextFromPdfUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IOException("Unable to open selected file."))

            if (bytes.isEmpty()) {
                return@withContext Result.failure(IOException("The selected PDF file is empty."))
            }

            val extracted = extractTextFromPdfBytes(bytes)
            if (extracted.isBlank()) {
                Result.failure(
                    IOException(
                        "No selectable text found in this PDF. Please upload a text-based ATS resume PDF (not a scanned image)."
                    )
                )
            } else {
                Result.success(extracted)
            }
        } catch (e: SecurityException) {
            Result.failure(IOException("Permission denied reading selected PDF. Please pick the file again.", e))
        } catch (e: Exception) {
            Result.failure(IOException("Failed to read PDF: ${e.message ?: e::class.java.simpleName}", e))
        }
    }

    /**
     * Extracts text once, parses into [ResumeProfileData] via Gemini if a key is configured
     * (falling back to local regex extraction otherwise), and returns a Room-ready entity (`id = 1`).
     */
    suspend fun importMasterResume(uri: Uri, fileName: String): Result<ResumeProfileEntity> =
        withContext(Dispatchers.IO) {
            val rawText = extractTextFromPdfUri(uri).getOrElse { return@withContext Result.failure(it) }

            val parsedData = geminiClient.parseMasterResumeText(rawText).getOrElse {
                parseLocally(rawText)
            }

            val entity = ResumeProfileEntity(
                id = 1,
                fullName = parsedData.fullName.ifBlank { extractNameHeuristic(rawText) },
                email = parsedData.email.ifBlank { extractEmail(rawText) },
                phone = parsedData.phone.ifBlank { extractPhone(rawText) },
                location = parsedData.location,
                linkedInUrl = parsedData.linkedIn.ifBlank { extractUrl(rawText, LINKEDIN_REGEX) },
                githubUrl = parsedData.github.ifBlank { extractUrl(rawText, GITHUB_REGEX) },
                portfolioUrl = parsedData.portfolio,
                rawText = rawText,
                parsedJson = json.encodeToString(parsedData),
                sourceFileName = fileName.ifBlank { "master_resume.pdf" },
                updatedAt = System.currentTimeMillis()
            )
            Result.success(entity)
        }

    internal fun extractTextFromPdfBytes(bytes: ByteArray): String {
        val rawLatin1 = String(bytes, StandardCharsets.ISO_8859_1)
        val isPdf = rawLatin1.startsWith("%PDF") || rawLatin1.take(1024).contains("%PDF-")
        if (!isPdf) {
            // Plain text fallback if user picked a .txt / text document
            return String(bytes, StandardCharsets.UTF_8).cleanExtractedText()
        }

        val streamTexts = mutableListOf<String>()
        var cursor = 0
        while (cursor < bytes.size) {
            val streamStartIdx = rawLatin1.indexOf("stream", cursor)
            if (streamStartIdx < 0) break

            // Look back up to 512 bytes for dictionary flags
            val dictWindowStart = (streamStartIdx - 512).coerceAtLeast(0)
            val dictSnippet = rawLatin1.substring(dictWindowStart, streamStartIdx)
            val isFlate = dictSnippet.contains("/FlateDecode") || dictSnippet.contains("/Fl ")

            // Advance past "stream" and optional CRLF / LF
            var dataStart = streamStartIdx + 6
            if (dataStart < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) dataStart++

            val streamEndIdx = rawLatin1.indexOf("endstream", dataStart)
            if (streamEndIdx < 0) break

            var dataEnd = streamEndIdx
            while (dataEnd > dataStart && (bytes[dataEnd - 1] == '\n'.code.toByte() || bytes[dataEnd - 1] == '\r'.code.toByte())) {
                dataEnd--
            }

            if (dataEnd > dataStart) {
                val slice = bytes.copyOfRange(dataStart, dataEnd)
                val decodedContent = if (isFlate) {
                    decompressFlate(slice)
                } else {
                    String(slice, StandardCharsets.ISO_8859_1)
                }
                if (!decodedContent.isNullOrBlank()) {
                    val textOps = extractTextFromContentStream(decodedContent)
                    if (textOps.isNotBlank()) {
                        streamTexts += textOps
                    }
                }
            }

            cursor = streamEndIdx + 9
        }

        val combined = streamTexts.joinToString("\n").cleanExtractedText()
        if (combined.length >= 40) return combined

        // Fallback: scan printable UTF-8 lines if PDF uses unusual encoding
        return fallbackUtf8Scan(bytes).cleanExtractedText()
    }

    private fun decompressFlate(data: ByteArray): String? {
        return tryInflate(data, nowrap = false) ?: tryInflate(data, nowrap = true)
    }

    private fun tryInflate(data: ByteArray, nowrap: Boolean): String? {
        return runCatching {
            val inflater = Inflater(nowrap)
            try {
                InflaterInputStream(data.inputStream(), inflater).use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(4096)
                    var read: Int
                    var total = 0
                    while (input.read(buffer).also { read = it } != -1 && total < MAX_DECOMPRESSED_STREAM_BYTES) {
                        out.write(buffer, 0, read)
                        total += read
                    }
                    String(out.toByteArray(), StandardCharsets.ISO_8859_1)
                }
            } finally {
                inflater.end()
            }
        }.getOrNull()
    }

    private fun extractTextFromContentStream(content: String): String {
        val out = StringBuilder()
        var i = 0
        val len = content.length
        var inTextBlock = false

        while (i < len) {
            // Track BT ... ET blocks, though also allow Tj/TJ outside if needed
            if (i + 2 <= len && content[i] == 'B' && content[i + 1] == 'T' && isBoundary(content, i - 1) && isBoundary(content, i + 2)) {
                inTextBlock = true
                i += 2
                continue
            }
            if (i + 2 <= len && content[i] == 'E' && content[i + 1] == 'T' && isBoundary(content, i - 1) && isBoundary(content, i + 2)) {
                inTextBlock = false
                out.append('\n')
                i += 2
                continue
            }

            if (inTextBlock || content.contains("Tj") || content.contains("TJ")) {
                when (content[i]) {
                    '(' -> {
                        val (decoded, nextIdx) = readPdfLiteralString(content, i)
                        val lookahead = content.substring(nextIdx, (nextIdx + 12).coerceAtMost(len))
                        if (lookahead.trimStart().startsWith("Tj") ||
                            lookahead.trimStart().startsWith("'") ||
                            lookahead.trimStart().startsWith("\"")
                        ) {
                            out.append(decoded)
                            if (lookahead.contains("'") || lookahead.contains("\"")) out.append('\n')
                        } else if (inTextBlock) {
                            out.append(decoded)
                        }
                        i = nextIdx
                        continue
                    }
                    '[' -> {
                        if (inTextBlock) {
                            val endBracket = findMatchingBracket(content, i)
                            if (endBracket > i) {
                                val after = content.substring(endBracket + 1, (endBracket + 8).coerceAtMost(len)).trimStart()
                                if (after.startsWith("TJ")) {
                                    out.append(extractTextFromTjArray(content.substring(i + 1, endBracket)))
                                    out.append(' ')
                                    i = endBracket + 1
                                    continue
                                }
                            }
                        }
                    }
                    '<' -> {
                        if (inTextBlock && i + 1 < len && content[i + 1] != '<') {
                            val closeIdx = content.indexOf('>', i + 1)
                            if (closeIdx > i) {
                                val after = content.substring(closeIdx + 1, (closeIdx + 8).coerceAtMost(len)).trimStart()
                                if (after.startsWith("Tj") || after.startsWith("'") || after.startsWith("\"")) {
                                    out.append(decodePdfHexString(content.substring(i + 1, closeIdx)))
                                    i = closeIdx + 1
                                    continue
                                }
                            }
                        }
                    }
                    'T' -> {
                        if (inTextBlock && i + 2 <= len) {
                            val next = content[i + 1]
                            if (next == 'd' || next == 'D' || next == '*') {
                                out.append('\n')
                                i += 2
                                continue
                            }
                        }
                    }
                }
            }
            i++
        }

        return out.toString()
    }

    private fun extractTextFromTjArray(arrayBody: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < arrayBody.length) {
            when (arrayBody[i]) {
                '(' -> {
                    val (str, nextIdx) = readPdfLiteralString(arrayBody, i)
                    out.append(str)
                    i = nextIdx
                }
                '<' -> {
                    val closeIdx = arrayBody.indexOf('>', i + 1)
                    if (closeIdx > i) {
                        out.append(decodePdfHexString(arrayBody.substring(i + 1, closeIdx)))
                        i = closeIdx + 1
                    } else {
                        i++
                    }
                }
                '-', in '0'..'9' -> {
                    val start = i
                    while (i < arrayBody.length && (arrayBody[i].isDigit() || arrayBody[i] == '-' || arrayBody[i] == '.')) {
                        i++
                    }
                    val num = arrayBody.substring(start, i).toDoubleOrNull()
                    if (num != null && num < -180.0) {
                        out.append(' ')
                    }
                }
                else -> i++
            }
        }
        return out.toString()
    }

    private fun readPdfLiteralString(src: String, startIdx: Int): Pair<String, Int> {
        val out = StringBuilder()
        var i = startIdx + 1
        var depth = 1
        while (i < src.length && depth > 0) {
            val ch = src[i]
            if (ch == '\\' && i + 1 < src.length) {
                i++
                when (val esc = src[i]) {
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    't' -> out.append('\t')
                    'b' -> out.append('\b')
                    'f' -> out.append('\u000C')
                    '(', ')', '\\' -> out.append(esc)
                    '\r' -> if (i + 1 < src.length && src[i + 1] == '\n') i++
                    '\n' -> {}
                    in '0'..'7' -> {
                        var oct = esc.toString()
                        if (i + 1 < src.length && src[i + 1] in '0'..'7') {
                            oct += src[++i]
                            if (i + 1 < src.length && src[i + 1] in '0'..'7') {
                                oct += src[++i]
                            }
                        }
                        out.append(oct.toInt(8).toChar())
                    }
                    else -> out.append(esc)
                }
            } else if (ch == '(') {
                depth++
                out.append(ch)
            } else if (ch == ')') {
                depth--
                if (depth > 0) out.append(ch)
            } else {
                out.append(ch)
            }
            i++
        }
        return out.toString() to i
    }

    private fun decodePdfHexString(hex: String): String {
        val cleaned = hex.filter { !it.isWhitespace() }
        if (cleaned.isEmpty()) return ""
        val padded = if (cleaned.length % 2 == 1) "${cleaned}0" else cleaned
        val bytes = ByteArray(padded.length / 2) { idx ->
            padded.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
        return if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16BE)
        } else {
            String(bytes, StandardCharsets.ISO_8859_1)
        }
    }

    private fun findMatchingBracket(src: String, startIdx: Int): Int {
        var i = startIdx + 1
        var inString = false
        while (i < src.length) {
            val ch = src[i]
            if (inString) {
                if (ch == '\\') {
                    i += 2
                    continue
                }
                if (ch == ')') inString = false
            } else {
                if (ch == '(') inString = true
                else if (ch == ']') return i
            }
            i++
        }
        return -1
    }

    private fun isBoundary(src: String, idx: Int): Boolean {
        if (idx < 0 || idx >= src.length) return true
        val ch = src[idx]
        return ch.isWhitespace() || ch == '/' || ch == '(' || ch == ')' || ch == '[' || ch == ']'
    }

    private fun fallbackUtf8Scan(bytes: ByteArray): String {
        val text = String(bytes, StandardCharsets.UTF_8)
        return text.lineSequence()
            .map { line -> line.filter { it.code in 32..126 || it == '\t' }.trim() }
            .filter { line ->
                line.length >= 6 &&
                    !line.startsWith("%") &&
                    !line.startsWith("<<") &&
                    !line.startsWith("/") &&
                    !line.contains("endobj") &&
                    !line.contains("xref") &&
                    line.count { it.isLetter() } >= 4
            }
            .joinToString("\n")
    }

    private fun String.cleanExtractedText(): String {
        return this
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .lines()
            .map { it.trim() }
            .joinToString("\n")
            .trim()
    }

    private fun parseLocally(rawText: String): ResumeProfileData {
        return ResumeProfileData(
            fullName = extractNameHeuristic(rawText),
            email = extractEmail(rawText),
            phone = extractPhone(rawText),
            location = "",
            linkedIn = extractUrl(rawText, LINKEDIN_REGEX),
            github = extractUrl(rawText, GITHUB_REGEX),
            portfolio = "",
            summary = "",
            education = emptyList(),
            experiences = emptyList(),
            projects = emptyList(),
            skills = emptyList(),
            certifications = emptyList()
        )
    }

    private fun extractEmail(text: String): String =
        EMAIL_REGEX.find(text)?.value.orEmpty()

    private fun extractPhone(text: String): String =
        PHONE_REGEX.find(text)?.value?.trim().orEmpty()

    private fun extractUrl(text: String, regex: Regex): String =
        regex.find(text)?.value?.trim()?.trimEnd('.', ',', ';').orEmpty()

    private fun extractNameHeuristic(text: String): String {
        return text.lineSequence()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length in 3..48 &&
                    !line.contains("@") &&
                    !line.contains("http", ignoreCase = true) &&
                    line.split(" ").size in 1..4 &&
                    line.all { it.isLetter() || it == ' ' || it == '.' || it == '-' }
            }.orEmpty()
    }

    companion object {
        private const val MAX_DECOMPRESSED_STREAM_BYTES = 2 * 1024 * 1024
        private val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
        private val PHONE_REGEX = Regex("(?:\\+?\\d{1,3}[\\s-]?)?(?:\\(?\\d{3,5}\\)?[\\s-]?){2}\\d{3,5}")
        private val LINKEDIN_REGEX = Regex("(?:https?://)?(?:www\\.)?linkedin\\.com/in/[a-zA-Z0-9_-]+/?", RegexOption.IGNORE_CASE)
        private val GITHUB_REGEX = Regex("(?:https?://)?(?:www\\.)?github\\.com/[a-zA-Z0-9_-]+/?", RegexOption.IGNORE_CASE)
        private val MULTI_SPACE_REGEX = Regex("[ \\t]{2,}")
        private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")
    }
}
