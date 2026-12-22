package com.jobpilot.app.automation

import android.content.Context
import android.net.Uri
import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ResumeProfileData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

/**
 * Pure Android/Kotlin PDF text extractor, `/URI` annotation reader, `ToUnicode` CMap decoder,
 * and deterministic zero-AI Master Resume / ApplicantProfile importer.
 *
 * Zero heavy external PDF dependencies: supports uncompressed PDF streams,
 * FlateDecode zlib streams, `ToUnicode` CMap (`beginbfchar`/`beginbfrange`),
 * `Tj`/`TJ` text operators, `/URI (...)` & `/URI <...>` link annotations, and UTF-8 fallback.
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
     * Zero-AI instant extraction for Onboarding: parses PDF `/URI` annotations, `ToUnicode` CMap,
     * and deterministic contact/education regexes immediately with NO Gemini call.
     * Returns `Pair(ApplicantProfile, ResumeProfileEntity(id = 1))`.
     */
    suspend fun extractApplicantProfileFromUri(
        uri: Uri,
        fileName: String = "master_resume.pdf"
    ): Result<Pair<ApplicantProfile, ResumeProfileEntity>> = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IOException("Unable to open selected file."))

            if (bytes.isEmpty()) {
                return@withContext Result.failure(IOException("The selected PDF file is empty."))
            }

            val (rawText, uris) = extractTextAndUrisFromPdfBytes(bytes)
            if (rawText.isBlank() && uris.isEmpty()) {
                return@withContext Result.failure(
                    IOException(
                        "No selectable text found in this PDF. Please upload a text-based ATS resume PDF (not a scanned image)."
                    )
                )
            }

            val profile = parseProfileFieldsLocally(rawText, uris)
            val data = ResumeProfileData(
                fullName = profile.fullName,
                email = profile.email,
                phone = profile.phone,
                location = profile.currentLocation,
                linkedIn = profile.linkedInUrl,
                github = profile.githubUrl,
                portfolio = profile.portfolioUrl
            )
            val entity = ResumeProfileEntity(
                id = 1,
                fullName = profile.fullName,
                email = profile.email,
                phone = profile.phone,
                location = profile.currentLocation,
                linkedInUrl = profile.linkedInUrl,
                githubUrl = profile.githubUrl,
                portfolioUrl = profile.portfolioUrl,
                rawText = rawText,
                parsedJson = json.encodeToString(data),
                sourceFileName = fileName.ifBlank { "master_resume.pdf" },
                updatedAt = System.currentTimeMillis()
            )
            Result.success(profile to entity)
        } catch (e: SecurityException) {
            Result.failure(IOException("Permission denied reading selected PDF. Please pick the file again.", e))
        } catch (e: Exception) {
            Result.failure(IOException("Failed to read PDF: ${e.message ?: e::class.java.simpleName}", e))
        }
    }

    /**
     * Extracts text + `/URI` annotations, runs deterministic regex extraction FIRST,
     * calls Gemini to structure projects/experience/skills if a key is configured,
     * and ALWAYS preserves verified local `/URI` / `mailto:` / phone contact fields
     * so Gemini can never overwrite clean values with gibberish or bare `"linkedin.com"`.
     */
    suspend fun importMasterResume(uri: Uri, fileName: String): Result<ResumeProfileEntity> =
        withContext(Dispatchers.IO) {
            val bytes = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext Result.failure(IOException("Unable to open selected file."))
            } catch (e: SecurityException) {
                return@withContext Result.failure(
                    IOException("Permission denied reading selected PDF. Please pick the file again.", e)
                )
            } catch (e: Exception) {
                return@withContext Result.failure(
                    IOException("Failed to read PDF: ${e.message ?: e::class.java.simpleName}", e)
                )
            }

            if (bytes.isEmpty()) {
                return@withContext Result.failure(IOException("The selected PDF file is empty."))
            }

            val (rawText, uris) = extractTextAndUrisFromPdfBytes(bytes)
            if (rawText.isBlank() && uris.isEmpty()) {
                return@withContext Result.failure(
                    IOException(
                        "No selectable text found in this PDF. Please upload a text-based ATS resume PDF (not a scanned image)."
                    )
                )
            }

            val localProfile = parseProfileFieldsLocally(rawText, uris)
            val aiData = geminiClient.parseMasterResumeText(rawText).getOrNull()

            // Always prefer verified local /URI annotation & regex fields over AI guesses
            val finalName = localProfile.fullName.ifBlank { aiData?.fullName.orEmpty().trim() }
            val finalEmail = localProfile.email.ifBlank {
                aiData?.email.orEmpty().trim().takeIf { isCleanEmail(it) }.orEmpty()
            }
            val finalPhone = localProfile.phone.ifBlank {
                normalizePhone(aiData?.phone.orEmpty())
            }
            val finalLinkedIn = localProfile.linkedInUrl.ifBlank {
                normalizeFullProfileUrl(aiData?.linkedIn.orEmpty(), "linkedin.com/in/").orEmpty()
            }
            val finalGithub = localProfile.githubUrl.ifBlank {
                normalizeGithubProfileUrl(aiData?.github.orEmpty())
            }
            val finalPortfolio = localProfile.portfolioUrl.ifBlank {
                aiData?.portfolio.orEmpty().trim().takeIf { isValidPortfolioUrl(it) }.orEmpty()
            }
            val finalLocation = aiData?.location?.trim().orEmpty().ifBlank { localProfile.currentLocation }

            val mergedData = (aiData ?: ResumeProfileData()).copy(
                fullName = finalName,
                email = finalEmail,
                phone = finalPhone,
                location = finalLocation,
                linkedIn = finalLinkedIn,
                github = finalGithub,
                portfolio = finalPortfolio
            )

            val entity = ResumeProfileEntity(
                id = 1,
                fullName = finalName,
                email = finalEmail,
                phone = finalPhone,
                location = finalLocation,
                linkedInUrl = finalLinkedIn,
                githubUrl = finalGithub,
                portfolioUrl = finalPortfolio,
                rawText = rawText,
                parsedJson = json.encodeToString(mergedData),
                sourceFileName = fileName.ifBlank { "master_resume.pdf" },
                updatedAt = System.currentTimeMillis()
            )
            Result.success(entity)
        }

    internal fun extractTextFromPdfBytes(bytes: ByteArray): String =
        extractTextAndUrisFromPdfBytes(bytes).first

    internal fun extractTextAndUrisFromPdfBytes(bytes: ByteArray): Pair<String, List<String>> {
        val rawLatin1 = String(bytes, StandardCharsets.ISO_8859_1)
        val isPdf = rawLatin1.startsWith("%PDF") || rawLatin1.take(1024).contains("%PDF-")
        if (!isPdf) {
            val plain = String(bytes, StandardCharsets.UTF_8).cleanExtractedText()
            return plain to extractUrisFromText(plain)
        }

        // Collect all raw & decompressed streams once
        val decodedStreams = mutableListOf<String>()
        val uriSet = linkedSetOf<String>()
        extractUriAnnotationsFromText(rawLatin1, uriSet)

        var cursor = 0
        while (cursor < bytes.size) {
            val streamStartIdx = rawLatin1.indexOf("stream", cursor)
            if (streamStartIdx < 0) break

            val dictWindowStart = (streamStartIdx - 512).coerceAtLeast(0)
            val dictSnippet = rawLatin1.substring(dictWindowStart, streamStartIdx)
            val isFlate = dictSnippet.contains("/FlateDecode") || dictSnippet.contains("/Fl ")

            var dataStart = streamStartIdx + 6
            if (dataStart < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) dataStart++

            val streamEndIdx = rawLatin1.indexOf("endstream", dataStart)
            if (streamEndIdx < 0) break

            var dataEnd = streamEndIdx
            while (dataEnd > dataStart &&
                (bytes[dataEnd - 1] == '\n'.code.toByte() || bytes[dataEnd - 1] == '\r'.code.toByte())
            ) {
                dataEnd--
            }

            if (dataEnd > dataStart) {
                val slice = bytes.copyOfRange(dataStart, dataEnd)
                val decoded = if (isFlate) {
                    decompressFlate(slice)
                } else {
                    String(slice, StandardCharsets.ISO_8859_1)
                }
                if (!decoded.isNullOrBlank()) {
                    decodedStreams += decoded
                    extractUriAnnotationsFromText(decoded, uriSet)
                }
            }

            cursor = streamEndIdx + 9
        }

        // Pass 1: Build combined ToUnicode CMap from all CMap streams
        val cMap = mutableMapOf<Int, String>()
        decodedStreams.forEach { stream ->
            if (stream.contains("beginbfchar") || stream.contains("beginbfrange")) {
                parseToUnicodeCMap(stream, cMap)
            }
        }

        // Pass 2: Extract text from all content streams using the CMap lookup
        val streamTexts = mutableListOf<String>()
        decodedStreams.forEach { stream ->
            if (stream.contains("beginbfchar") || stream.contains("beginbfrange")) return@forEach
            val textOps = extractTextFromContentStream(stream, cMap)
            if (textOps.isNotBlank()) {
                streamTexts += textOps
            }
        }

        val combined = streamTexts.joinToString("\n").cleanExtractedText()
        val finalText = if (combined.length >= 40) combined else fallbackUtf8Scan(bytes).cleanExtractedText()
        extractUrisFromText(finalText).forEach { uriSet.add(it) }
        return finalText to uriSet.toList()
    }

    /**
     * Parses PDF `ToUnicode` CMap `beginbfchar` and `beginbfrange` mappings into [outMap].
     */
    internal fun parseToUnicodeCMap(cMapText: String, outMap: MutableMap<Int, String>) {
        // beginbfchar ... endbfchar: <srcHex> <dstHex>
        BFCHAR_BLOCK_REGEX.findAll(cMapText).forEach { blockMatch ->
            val block = blockMatch.groupValues[1]
            BFCHAR_ENTRY_REGEX.findAll(block).forEach { entry ->
                val src = entry.groupValues[1].filter { !it.isWhitespace() }.toIntOrNull(16) ?: return@forEach
                val dst = decodeUtf16Hex(entry.groupValues[2])
                if (dst.isNotEmpty()) outMap[src] = dst
            }
        }

        // beginbfrange ... endbfrange: <start> <end> <dstStart> OR <start> <end> [<dst1> <dst2> ...]
        BFRANGE_BLOCK_REGEX.findAll(cMapText).forEach { blockMatch ->
            val block = blockMatch.groupValues[1]
            BFRANGE_ARRAY_REGEX.findAll(block).forEach { entry ->
                val start = entry.groupValues[1].filter { !it.isWhitespace() }.toIntOrNull(16) ?: return@forEach
                val end = entry.groupValues[2].filter { !it.isWhitespace() }.toIntOrNull(16) ?: return@forEach
                val arrBody = entry.groupValues[3]
                val hexTargets = HEX_TOKEN_REGEX.findAll(arrBody).map { it.groupValues[1] }.toList()
                val limit = (end - start + 1).coerceAtMost(hexTargets.size).coerceAtMost(512)
                for (i in 0 until limit) {
                    val dst = decodeUtf16Hex(hexTargets[i])
                    if (dst.isNotEmpty()) outMap[start + i] = dst
                }
            }
            BFRANGE_RANGE_REGEX.findAll(block).forEach { entry ->
                val start = entry.groupValues[1].filter { !it.isWhitespace() }.toIntOrNull(16) ?: return@forEach
                val end = entry.groupValues[2].filter { !it.isWhitespace() }.toIntOrNull(16) ?: return@forEach
                val dstHex = entry.groupValues[3].filter { !it.isWhitespace() }
                val dstStart = dstHex.toIntOrNull(16) ?: return@forEach
                val count = (end - start + 1).coerceAtMost(512)
                for (i in 0 until count) {
                    val codePoint = dstStart + i
                    if (codePoint in 32..0x10FFFF) {
                        outMap[start + i] = String(Character.toChars(codePoint))
                    }
                }
            }
        }
    }

    internal fun extractUriAnnotationsFromText(text: String, out: MutableSet<String>) {
        // /URI (https://...) or /URI (mailto:...)
        URI_PAREN_REGEX.findAll(text).forEach { match ->
            val raw = unescapePdfLiteral(match.groupValues[1]).trim()
            if (raw.isNotBlank()) out.add(raw)
        }
        // /URI <68747470...>
        URI_HEX_REGEX.findAll(text).forEach { match ->
            val decoded = decodePdfHexString(match.groupValues[1], emptyMap()).trim()
            if (decoded.isNotBlank()) out.add(decoded)
        }
    }

    /**
     * Deterministic zero-AI profile field extractor combining `/URI` annotations and regexes.
     */
    internal fun parseProfileFieldsLocally(
        rawText: String,
        uris: List<String> = emptyList()
    ): ApplicantProfile {
        val allUris = (uris + extractUrisFromText(rawText))
            .map { it.trim().trimEnd('.', ',', ';', ')') }
            .filter { it.isNotBlank() }

        // 1. Email: prefer mailto: URI annotation first, then clean ASCII regex
        val mailtoEmail = allUris.firstOrNull { it.startsWith("mailto:", ignoreCase = true) }
            ?.removePrefix("mailto:")?.removePrefix("MAILTO:")
            ?.substringBefore('?')
            ?.trim()
            ?.takeIf { isCleanEmail(it) }
        val email = mailtoEmail
            ?: EMAIL_REGEX.findAll(rawText)
                .map { it.value.trim() }
                .firstOrNull { isCleanEmail(it) }
                .orEmpty()

        // 2. Phone: robust Indian + international phone matcher (10..13 normalized digits)
        val phone = extractBestPhone(rawText)

        // 3. LinkedIn: prefer full /in/<handle> from URIs first, then text (never bare linkedin.com)
        val linkedInUrl = allUris.firstNotNullOfOrNull { normalizeFullProfileUrl(it, "linkedin.com/in/") }
            ?: LINKEDIN_REGEX.find(rawText)?.value?.let { normalizeFullProfileUrl(it, "linkedin.com/in/") }
            ?: ""

        // 4. GitHub: prefer profile root github.com/<username> over repo subpaths
        val githubCandidates = (allUris + GITHUB_REGEX.findAll(rawText).map { it.value }.toList())
            .mapNotNull { normalizeGithubProfileUrl(it).takeIf(String::isNotBlank) }
            .distinct()
        val githubUrl = githubCandidates.firstOrNull { it.count { ch -> ch == '/' } <= 3 }
            ?: githubCandidates.firstOrNull()
            ?: ""

        // 5. Portfolio: non-social clean https URL
        val portfolioUrl = allUris.firstOrNull { isValidPortfolioUrl(it) }
            ?.let { ensureHttps(it) }
            .orEmpty()

        // 6. Full Name: smart top-lines heuristic skipping URLs, emails, phones, headers
        val fullName = extractNameHeuristic(rawText)

        // 7. Education & marks regexes
        val college = extractCollege(rawText)
        val degree = DEGREE_REGEX.find(rawText)?.value?.trim().orEmpty()
        val branch = extractBranch(rawText)
        val graduationYear = GRAD_YEAR_REGEX.find(rawText)?.groupValues?.get(1)?.trim()
            ?: YEAR_RANGE_END_REGEX.find(rawText)?.groupValues?.get(1)?.trim()
            ?: ""
        val cgpa = CGPA_REGEX.find(rawText)?.groupValues?.get(1)?.trim().orEmpty()
        val twelfthPercentage = TWELFTH_REGEX.find(rawText)?.groupValues?.get(1)?.trim()?.let {
            if (it.endsWith("%")) it else "$it%"
        }.orEmpty()
        val tenthPercentage = TENTH_REGEX.find(rawText)?.groupValues?.get(1)?.trim()?.let {
            if (it.endsWith("%")) it else "$it%"
        }.orEmpty()

        return ApplicantProfile(
            fullName = fullName,
            email = email,
            phone = phone,
            currentLocation = "",
            linkedInUrl = linkedInUrl,
            githubUrl = githubUrl,
            portfolioUrl = portfolioUrl,
            college = college,
            degree = degree,
            branch = branch,
            graduationYear = graduationYear,
            cgpa = cgpa,
            twelfthPercentage = twelfthPercentage,
            tenthPercentage = tenthPercentage
        )
    }

    private fun extractUrisFromText(text: String): List<String> =
        RAW_URL_REGEX.findAll(text).map { it.value.trimEnd('.', ',', ';', ')') }.toList()

    private fun extractBestPhone(text: String): String {
        PHONE_REGEX.findAll(text).forEach { match ->
            val normalized = normalizePhone(match.value)
            if (normalized.isNotBlank()) return normalized
        }
        return ""
    }

    private fun normalizePhone(raw: String): String {
        val candidate = raw.trim().replace(Regex("\\s+"), " ")
        val digits = candidate.filter { it.isDigit() }
        if (digits.length !in 10..13) return ""
        // Exclude year ranges like 2023-2027 concatenated with anything
        if (candidate.startsWith("20") && digits.length == 10 && candidate.contains("202")) return ""
        return candidate
    }

    private fun isCleanEmail(value: String): Boolean {
        if (value.isBlank() || value.length > 80) return false
        if (!value.all { it.code in 33..126 }) return false
        return EMAIL_REGEX.matches(value)
    }

    private fun normalizeFullProfileUrl(raw: String, requiredPath: String): String? {
        val trimmed = raw.trim().trimEnd('.', ',', ';', ')')
        val lower = trimmed.lowercase(Locale.US)
        if (!lower.contains(requiredPath)) return null
        val cleaned = ensureHttps(trimmed)
        // Reject bare domain with empty handle
        val afterPath = cleaned.substringAfter(requiredPath, "").trim('/')
        if (afterPath.isBlank()) return null
        return cleaned
    }

    private fun normalizeGithubProfileUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('.', ',', ';', ')')
        val match = GITHUB_REGEX.find(trimmed) ?: return ""
        val path = match.groupValues[1].trim('/')
        if (path.isBlank()) return ""
        val firstSeg = path.substringBefore('/').lowercase(Locale.US)
        if (firstSeg in GITHUB_RESERVED_PATHS) return ""
        return "https://github.com/$path"
    }

    private fun isValidPortfolioUrl(raw: String): Boolean {
        val lower = raw.trim().lowercase(Locale.US)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (lower.contains("mailto:")) return false
        if (lower.contains("linkedin.com") || lower.contains("github.com")) return false
        return IGNORED_URL_DOMAINS.none { lower.contains(it) }
    }

    private fun ensureHttps(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
            else -> "https://$trimmed"
        }
    }

    private fun extractCollege(text: String): String {
        return text.lineSequence()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length in 5..90 &&
                    COLLEGE_KEYWORD_REGEX.containsMatchIn(line) &&
                    !line.contains("@") &&
                    !line.contains("http", ignoreCase = true)
            }
            ?.substringBefore('|')
            ?.trim()
            .orEmpty()
    }

    private fun extractBranch(text: String): String {
        val match = BRANCH_REGEX.find(text) ?: return ""
        return match.value.trim()
    }

    private fun extractNameHeuristic(text: String): String {
        return text.lineSequence()
            .take(12)
            .map { it.trim() }
            .firstOrNull { line ->
                val lower = line.lowercase(Locale.US)
                line.length in 3..45 &&
                    !line.contains("@") &&
                    !line.contains("http", ignoreCase = true) &&
                    !line.any { it.isDigit() } &&
                    lower !in SECTION_HEADER_STOP_WORDS &&
                    !lower.contains("resume") &&
                    !lower.contains("curriculum") &&
                    !lower.contains("linkedin") &&
                    !lower.contains("github") &&
                    line.split(Regex("\\s+")).size in 2..4 &&
                    line.all { it.isLetter() || it == ' ' || it == '.' || it == '-' }
            }.orEmpty()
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

    private fun extractTextFromContentStream(content: String, cMap: Map<Int, String>): String {
        val out = StringBuilder()
        var i = 0
        val len = content.length
        var inTextBlock = false

        while (i < len) {
            if (i + 2 <= len && content[i] == 'B' && content[i + 1] == 'T' &&
                isBoundary(content, i - 1) && isBoundary(content, i + 2)
            ) {
                inTextBlock = true
                i += 2
                continue
            }
            if (i + 2 <= len && content[i] == 'E' && content[i + 1] == 'T' &&
                isBoundary(content, i - 1) && isBoundary(content, i + 2)
            ) {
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
                                    out.append(extractTextFromTjArray(content.substring(i + 1, endBracket), cMap))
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
                                    out.append(decodePdfHexString(content.substring(i + 1, closeIdx), cMap))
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

    private fun extractTextFromTjArray(arrayBody: String, cMap: Map<Int, String>): String {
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
                        out.append(decodePdfHexString(arrayBody.substring(i + 1, closeIdx), cMap))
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

    private fun unescapePdfLiteral(src: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < src.length) {
            val ch = src[i]
            if (ch == '\\' && i + 1 < src.length) {
                i++
                when (val esc = src[i]) {
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    't' -> out.append('\t')
                    '(', ')', '\\' -> out.append(esc)
                    else -> out.append(esc)
                }
            } else {
                out.append(ch)
            }
            i++
        }
        return out.toString()
    }

    private fun decodeUtf16Hex(hex: String): String {
        val cleaned = hex.filter { !it.isWhitespace() }
        if (cleaned.isEmpty()) return ""
        val padded = if (cleaned.length % 2 == 1) "${cleaned}0" else cleaned
        val bytes = ByteArray(padded.length / 2) { idx ->
            padded.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
        return if (bytes.size >= 2 && bytes.size % 2 == 0) {
            String(bytes, StandardCharsets.UTF_16BE)
        } else {
            String(bytes, StandardCharsets.ISO_8859_1)
        }
    }

    private fun decodePdfHexString(hex: String, cMap: Map<Int, String>): String {
        val cleaned = hex.filter { !it.isWhitespace() }
        if (cleaned.isEmpty()) return ""
        val padded = if (cleaned.length % 2 == 1) "${cleaned}0" else cleaned

        // 1. Check ToUnicode CMap first (2-byte CID lookup, then 1-byte fallback)
        if (cMap.isNotEmpty()) {
            val mapped = StringBuilder()
            var idx = 0
            var matchedAny = false
            while (idx + 4 <= padded.length) {
                val cid2 = padded.substring(idx, idx + 4).toIntOrNull(16)
                val hit2 = cid2?.let { cMap[it] }
                if (hit2 != null) {
                    mapped.append(hit2)
                    matchedAny = true
                    idx += 4
                } else {
                    break
                }
            }
            if (matchedAny && idx == padded.length) {
                return mapped.toString()
            }

            // Try 1-byte glyph lookup
            val mapped1 = StringBuilder()
            var all1 = true
            var j = 0
            while (j + 2 <= padded.length) {
                val cid1 = padded.substring(j, j + 2).toIntOrNull(16)
                val hit1 = cid1?.let { cMap[it] }
                if (hit1 != null) {
                    mapped1.append(hit1)
                } else {
                    all1 = false
                    break
                }
                j += 2
            }
            if (all1 && mapped1.isNotEmpty()) {
                return mapped1.toString()
            }
        }

        // 2. Fallback to UTF-16BE (if BOM present) or ISO-8859-1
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

    companion object {
        private const val MAX_DECOMPRESSED_STREAM_BYTES = 2 * 1024 * 1024

        private val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
        private val PHONE_REGEX = Regex("(?:\\+\\d{1,3}[\\s.-]?)?(?:\\(?\\d{3,5}\\)?[\\s.-]?){1,3}\\d{3,5}")
        private val LINKEDIN_REGEX = Regex("(?:https?://)?(?:www\\.)?linkedin\\.com/in/[a-zA-Z0-9_-]+/?", RegexOption.IGNORE_CASE)
        private val GITHUB_REGEX = Regex("(?:https?://)?(?:www\\.)?github\\.com/([a-zA-Z0-9_.-]+(?:/[a-zA-Z0-9_.-]+)?)", RegexOption.IGNORE_CASE)
        private val RAW_URL_REGEX = Regex("https?://[a-zA-Z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]+", RegexOption.IGNORE_CASE)

        private val URI_PAREN_REGEX = Regex("/URI\\s*\\(((?:\\\\.|[^\\\\)])+)\\)")
        private val URI_HEX_REGEX = Regex("/URI\\s*<([0-9A-Fa-f\\s]+)>")

        private val BFCHAR_BLOCK_REGEX = Regex("beginbfchar(.*?)endbfchar", setOf(RegexOption.DOT_MATCHES_ALL))
        private val BFCHAR_ENTRY_REGEX = Regex("<([0-9A-Fa-f\\s]+)>\\s*<([0-9A-Fa-f\\s]+)>")
        private val BFRANGE_BLOCK_REGEX = Regex("beginbfrange(.*?)endbfrange", setOf(RegexOption.DOT_MATCHES_ALL))
        private val BFRANGE_ARRAY_REGEX = Regex("<([0-9A-Fa-f\\s]+)>\\s*<([0-9A-Fa-f\\s]+)>\\s*\\[([^]]+)]")
        private val BFRANGE_RANGE_REGEX = Regex("<([0-9A-Fa-f\\s]+)>\\s*<([0-9A-Fa-f\\s]+)>\\s*<([0-9A-Fa-f\\s]+)>")
        private val HEX_TOKEN_REGEX = Regex("<([0-9A-Fa-f\\s]+)>")

        private val COLLEGE_KEYWORD_REGEX = Regex(
            "\\b(university|institute|college|iit|nit|iiit|bits|vit|srm|manipal|amity|dtu|nsut|pec|school of engineering)\\b",
            RegexOption.IGNORE_CASE
        )
        private val DEGREE_REGEX = Regex(
            "\\b(B\\.?\\s?Tech|M\\.?\\s?Tech|B\\.?\\s?E\\.?|B\\.?\\s?S\\.?|M\\.?\\s?S\\.?|BCA|MCA|B\\.?\\s?Sc|M\\.?\\s?Sc|Bachelor of [A-Za-z]+|Master of [A-Za-z]+)\\b",
            RegexOption.IGNORE_CASE
        )
        private val BRANCH_REGEX = Regex(
            "\\b(Computer Science(?:\\s+(?:and|&)\\s+Engineering)?|CSE|Information Technology|Electronics(?:\\s+(?:and|&)\\s+Communication)?|ECE|AI\\s*(?:&|and)\\s*ML|Data Science|Software Engineering|Mechanical|Electrical)\\b",
            RegexOption.IGNORE_CASE
        )
        private val CGPA_REGEX = Regex(
            "(?:CGPA|GPA)\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?(?:\\s*/\\s*10(?:\\.0)?|\\s*/\\s*4(?:\\.0)?)?)",
            RegexOption.IGNORE_CASE
        )
        private val TWELFTH_REGEX = Regex(
            "(?:12th|XII|HSC|Senior Secondary|Intermediate)[^\\n\\d]{0,20}(\\d{2}(?:\\.\\d{1,2})?)\\s*%?",
            RegexOption.IGNORE_CASE
        )
        private val TENTH_REGEX = Regex(
            "(?:10th|SSC|Matriculation|Class\\s*X\\b)[^\\n\\d]{0,20}(\\d{2}(?:\\.\\d{1,2})?)\\s*%?",
            RegexOption.IGNORE_CASE
        )
        private val GRAD_YEAR_REGEX = Regex(
            "(?:Class of|Batch|Expected|Graduat\\w*)[^\\n\\d]{0,15}(20[2-3]\\d)",
            RegexOption.IGNORE_CASE
        )
        private val YEAR_RANGE_END_REGEX = Regex("20[1-2]\\d\\s*[-–—to]+\\s*(20[2-3]\\d)", RegexOption.IGNORE_CASE)

        private val MULTI_SPACE_REGEX = Regex("[ \\t]{2,}")
        private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")

        private val IGNORED_URL_DOMAINS = listOf(
            "fonts.googleapis", "fonts.gstatic", "w3.org", "schemas", "adobe.com",
            "orcid.org", "doi.org", "drive.google", "docs.google"
        )
        private val GITHUB_RESERVED_PATHS = setOf(
            "features", "topics", "explore", "settings", "notifications", "login", "signup", "orgs", "marketplace"
        )
        private val SECTION_HEADER_STOP_WORDS = setOf(
            "education", "experience", "projects", "skills", "summary", "certifications",
            "achievements", "publications", "profile", "contact", "objective", "technical skills"
        )
    }
}
