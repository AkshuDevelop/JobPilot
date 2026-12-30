package com.jobpilot.app.automation

import android.content.Context
import android.net.Uri
import com.jobpilot.app.data.db.ResumeProfileEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ResumeProfileData
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.text.PDFTextStripper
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
 * Pure Android/Kotlin PDF text extractor, `/URI` annotation reader, **per-font** `ToUnicode` CMap decoder,
 * and deterministic zero-AI Master Resume / ApplicantProfile importer.
 *
 * Key architecture (v0.6.2):
 * - Parses PDF indirect object numbers (`N G obj ... endobj`) so each font's `ToUnicode` CMap is stored
 *   and resolved strictly per font resource name (`/F1`, `/F2`, ...) tracked via `Tf` operators.
 *   Never merges subsetted font CMaps into a single colliding global map!
 * - Extracts `/URI (...)` and `/URI <...>` annotations from both raw bytes and FlateDecode streams.
 * - Strictly excludes project demo links (`vercel.app`, `netlify.app`, `onrender.com`, etc.) from `portfolioUrl`.
 * - Normalizes GitHub strictly to profile root (`https://github.com/<username>`) and LinkedIn to
 *   `https://www.linkedin.com/in/<slug>`.
 */
class ResumeParser(
    private val context: Context,
    private val geminiClient: GeminiClient,
    private val json: Json
) {
    /** Optional router (NVIDIA NIM / Gemini) wired by AppContainer so resume import uses active provider. */
    @Volatile
    var aiProviderOverride: AiProvider? = null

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
     * Zero-AI instant extraction for Onboarding: parses PDF `/URI` annotations, per-font `ToUnicode` CMaps,
     * and deterministic contact/education regexes immediately with NO Gemini call.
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

            val (rawTextRaw, uris) = extractTextAndUrisFromPdfBytes(bytes)
            val rawText = normalizeCidShiftedText(rawTextRaw)
            if (rawText.isBlank() && uris.isEmpty()) {
                return@withContext Result.failure(
                    IOException(
                        "No selectable text found in this PDF. Please upload a text-based ATS resume PDF (not a scanned image)."
                    )
                )
            }

            val profile = parseProfileFieldsLocally(rawText, uris)
            val structured = parseStructuredSectionsLocally(rawText, uris)
            val data = structured.copy(
                fullName = profile.fullName.ifBlank { structured.fullName },
                email = profile.email.ifBlank { structured.email },
                phone = profile.phone.ifBlank { structured.phone },
                location = profile.currentLocation.ifBlank { structured.location },
                linkedIn = profile.linkedInUrl.ifBlank { structured.linkedIn },
                github = profile.githubUrl.ifBlank { structured.github },
                portfolio = profile.portfolioUrl.ifBlank { structured.portfolio }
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

            val (rawTextRaw, uris) = extractTextAndUrisFromPdfBytes(bytes)
            val rawText = normalizeCidShiftedText(rawTextRaw)
            if (rawText.isBlank() && uris.isEmpty()) {
                return@withContext Result.failure(
                    IOException(
                        "No selectable text found in this PDF. Please upload a text-based ATS resume PDF (not a scanned image)."
                    )
                )
            }

            val localProfile = parseProfileFieldsLocally(rawText, uris)
            val localStructured = parseStructuredSectionsLocally(rawText, uris)
            val activeAi = aiProviderOverride ?: geminiClient
            val aiData = activeAi.parseMasterResumeText(rawText).getOrNull()

            // Always prefer verified local /URI annotation & regex fields over AI guesses
            val finalName = localProfile.fullName.ifBlank { aiData?.fullName.orEmpty().trim() }
            val finalEmail = localProfile.email.ifBlank {
                aiData?.email.orEmpty().trim().takeIf { isCleanEmail(it) }.orEmpty()
            }
            val finalPhone = localProfile.phone.ifBlank {
                normalizePhone(aiData?.phone.orEmpty())
            }
            val finalLinkedIn = localProfile.linkedInUrl.ifBlank {
                normalizeLinkedInUrl(aiData?.linkedIn.orEmpty()).orEmpty()
            }
            val finalGithub = localProfile.githubUrl.ifBlank {
                normalizeGithubProfileRoot(aiData?.github.orEmpty()).orEmpty()
            }
            val finalPortfolio = localProfile.portfolioUrl.ifBlank {
                aiData?.portfolio.orEmpty().trim()
                    .takeIf { isValidPersonalPortfolioUrl(it, finalName, finalGithub, inHeader = false) }
                    .orEmpty()
            }
            val finalLocation = aiData?.location?.trim().orEmpty().ifBlank { localProfile.currentLocation }

            val mergedData = (aiData ?: localStructured).copy(
                fullName = finalName,
                email = finalEmail,
                phone = finalPhone,
                location = finalLocation,
                linkedIn = finalLinkedIn,
                github = finalGithub,
                portfolio = finalPortfolio,
                summary = aiData?.summary?.takeIf { it.isNotBlank() } ?: localStructured.summary,
                education = aiData?.education?.takeIf { it.isNotEmpty() } ?: localStructured.education,
                experiences = aiData?.experiences?.takeIf { it.isNotEmpty() } ?: localStructured.experiences,
                projects = aiData?.projects?.takeIf { it.isNotEmpty() } ?: localStructured.projects,
                skills = aiData?.skills?.takeIf { it.isNotEmpty() } ?: localStructured.skills,
                certifications = aiData?.certifications?.takeIf { it.isNotEmpty() } ?: localStructured.certifications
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

        // Primary: pdfbox-android (handles /ObjStm compressed streams, per-font ToUnicode CMaps,
        // literal strings, and real PDAnnotationLink / PDActionURI link annotations cleanly).
        val pdfBoxResult = runCatching {
            PDDocument.load(bytes).use { doc ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                }
                val text = stripper.getText(doc).orEmpty()
                    .replace("\r\n", "\n")
                    .replace('\r', '\n')
                    .replace(MULTI_NEWLINE_REGEX, "\n\n")
                    .trim()
                val uris = linkedSetOf<String>()
                for (page in doc.pages) {
                    val annotations = runCatching { page.annotations }.getOrDefault(emptyList())
                    for (annot in annotations) {
                        if (annot is PDAnnotationLink) {
                            val action = annot.action
                            if (action is PDActionURI && !action.uri.isNullOrBlank()) {
                                uris.add(action.uri.trim())
                            }
                        }
                    }
                }
                extractUrisFromText(text).forEach { uris.add(it) }
                if (text.isNotBlank() || uris.isNotEmpty()) text to uris.toList() else null
            }
        }.getOrNull()
        if (pdfBoxResult != null) return pdfBoxResult

        val uriSet = linkedSetOf<String>()
        extractUriAnnotationsFromText(rawLatin1, uriSet)

        // Per-object structures for TRUE per-font ToUnicode CMap resolution
        val toUnicodeByObjNum = mutableMapOf<Int, Map<Int, String>>()
        val fontToUnicodeRef = mutableMapOf<Int, Int>()
        val fontResourceDictsByObjNum = mutableMapOf<Int, Map<String, Int>>()
        val fontResourceMap = mutableMapOf<String, Int>()
        val contentStreams = mutableListOf<String>()

        // Walk PDF indirect objects: "<objNum> <gen> obj ... endobj"
        var objSearchPos = 0
        val objMatches = OBJ_START_REGEX.findAll(rawLatin1).toList()

        if (objMatches.isNotEmpty()) {
            for (objMatch in objMatches) {
                val objNum = objMatch.groupValues[1].toIntOrNull() ?: continue
                val objBodyStart = objMatch.range.last + 1
                val objBodyEnd = rawLatin1.indexOf("endobj", objBodyStart).takeIf { it >= 0 } ?: continue
                val objDictAndStream = rawLatin1.substring(objBodyStart, objBodyEnd)

                // Check for /ToUnicode N G R inside font dictionaries
                TO_UNICODE_REF_REGEX.find(objDictAndStream)?.let { refMatch ->
                    refMatch.groupValues[1].toIntOrNull()?.let { targetObj ->
                        fontToUnicodeRef[objNum] = targetObj
                    }
                }

                // Check for inline /Font << /F1 12 0 R /F2 15 0 R ... >> resource dictionaries
                FONT_DICT_INLINE_REGEX.findAll(objDictAndStream).forEach { dictMatch ->
                    val parsed = parseFontResourceEntries(dictMatch.groupValues[1])
                    if (parsed.isNotEmpty()) {
                        fontResourceMap.putAll(parsed)
                        fontResourceDictsByObjNum[objNum] = parsed
                    }
                }

                // If the object itself is a font resource dictionary (contains /F1 12 0 R entries without /Type /Font)
                if (!objDictAndStream.contains("/ToUnicode") && !objDictAndStream.contains("stream")) {
                    val directEntries = parseFontResourceEntries(objDictAndStream)
                    if (directEntries.isNotEmpty()) {
                        fontResourceDictsByObjNum[objNum] = directEntries
                        fontResourceMap.putAll(directEntries)
                    }
                }

                // Decode any stream belonging to this object
                val streamIdx = objDictAndStream.indexOf("stream")
                if (streamIdx >= 0) {
                    val dictBeforeStream = objDictAndStream.substring(0, streamIdx)
                    val isFlate = dictBeforeStream.contains("/FlateDecode") || dictBeforeStream.contains("/Fl ")

                    var relStart = streamIdx + 6
                    if (relStart < objDictAndStream.length && objDictAndStream[relStart] == '\r') relStart++
                    if (relStart < objDictAndStream.length && objDictAndStream[relStart] == '\n') relStart++
                    val absDataStart = objBodyStart + relStart
                    val absStreamEnd = rawLatin1.indexOf("endstream", absDataStart)
                    if (absStreamEnd > absDataStart && absStreamEnd <= objBodyEnd) {
                        var absDataEnd = absStreamEnd
                        while (absDataEnd > absDataStart &&
                            (bytes[absDataEnd - 1] == '\n'.code.toByte() || bytes[absDataEnd - 1] == '\r'.code.toByte())
                        ) {
                            absDataEnd--
                        }
                        if (absDataEnd > absDataStart) {
                            val slice = bytes.copyOfRange(absDataStart, absDataEnd)
                            val decoded = if (isFlate) {
                                decompressFlate(slice)
                            } else {
                                String(slice, StandardCharsets.ISO_8859_1)
                            }
                            if (!decoded.isNullOrBlank()) {
                                extractUriAnnotationsFromText(decoded, uriSet)
                                if (decoded.contains("beginbfchar") || decoded.contains("beginbfrange")) {
                                    val fontMap = mutableMapOf<Int, String>()
                                    parseToUnicodeCMap(decoded, fontMap)
                                    if (fontMap.isNotEmpty()) {
                                        toUnicodeByObjNum[objNum] = fontMap
                                    }
                                } else {
                                    contentStreams += decoded
                                }
                            }
                        }
                    }
                }
                objSearchPos = objBodyEnd
            }
        }

        // Also handle indirect /Font N 0 R resource references from page dictionaries
        FONT_DICT_REF_REGEX.findAll(rawLatin1).forEach { refMatch ->
            val refObjNum = refMatch.groupValues[1].toIntOrNull() ?: return@forEach
            fontResourceDictsByObjNum[refObjNum]?.let { fontResourceMap.putAll(it) }
        }

        // Resolve fontResourceName -> its EXACT own ToUnicode CMap (never merged across fonts!)
        val fontCMapsByName = mutableMapOf<String, Map<Int, String>>()
        fontResourceMap.forEach { (fontName, fontObjNum) ->
            val toUniObjNum = fontToUnicodeRef[fontObjNum]
            val cMap = toUniObjNum?.let { toUnicodeByObjNum[it] }
                ?: toUnicodeByObjNum[fontObjNum]
            if (cMap != null && cMap.isNotEmpty()) {
                fontCMapsByName[fontName] = cMap
            }
        }

        // Also handle fallback content extraction if no obj headers matched
        if (contentStreams.isEmpty() && objSearchPos == 0) {
            contentStreams.addAll(extractLooseStreams(bytes, rawLatin1, uriSet))
        }

        // Extract text from every content stream using TRUE per-font CMap lookup
        val streamTexts = contentStreams.mapNotNull { stream ->
            val textOps = extractTextFromContentStream(stream, fontCMapsByName)
            textOps.takeIf { it.isNotBlank() }
        }

        val combined = streamTexts.joinToString("\n").cleanExtractedText()
        val finalText = if (combined.length >= 40) combined else fallbackUtf8Scan(bytes).cleanExtractedText()
        extractUrisFromText(finalText).forEach { uriSet.add(it) }
        return finalText to uriSet.toList()
    }

    private fun extractLooseStreams(
        bytes: ByteArray,
        rawLatin1: String,
        uriSet: MutableSet<String>
    ): List<String> {
        val out = mutableListOf<String>()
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
                val decoded = if (isFlate) decompressFlate(slice) else String(slice, StandardCharsets.ISO_8859_1)
                if (!decoded.isNullOrBlank()) {
                    extractUriAnnotationsFromText(decoded, uriSet)
                    if (!decoded.contains("beginbfchar") && !decoded.contains("beginbfrange")) {
                        out += decoded
                    }
                }
            }
            cursor = streamEndIdx + 9
        }
        return out
    }

    private fun parseFontResourceEntries(dictBody: String): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        FONT_ENTRY_REGEX.findAll(dictBody).forEach { match ->
            val name = match.groupValues[1].trim()
            val objNum = match.groupValues[2].toIntOrNull()
            if (name.isNotBlank() && objNum != null) {
                map[name] = objNum
            }
        }
        return map
    }

    /**
     * Parses PDF `ToUnicode` CMap `beginbfchar` and `beginbfrange` mappings into [outMap].
     */
    internal fun parseToUnicodeCMap(cMapText: String, outMap: MutableMap<Int, String>) {
        BFCHAR_BLOCK_REGEX.findAll(cMapText).forEach { blockMatch ->
            val block = blockMatch.groupValues[1]
            BFCHAR_ENTRY_REGEX.findAll(block).forEach { entry ->
                val srcHex = entry.groupValues[1].filter { !it.isWhitespace() }
                val src = srcHex.toIntOrNull(16) ?: return@forEach
                val dst = decodeUtf16Hex(entry.groupValues[2])
                if (dst.isNotEmpty()) outMap[src] = dst
            }
        }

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
        URI_PAREN_REGEX.findAll(text).forEach { match ->
            val raw = unescapePdfLiteral(match.groupValues[1]).trim()
            if (raw.isNotBlank()) out.add(raw)
        }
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
        val headerLines = extractHeaderLines(rawText)
        val headerText = headerLines.joinToString("\n")
        val headerUris = extractUrisFromText(headerText)
        val allUris = (uris + extractUrisFromText(rawText))
            .map { it.trim().trimEnd('.', ',', ';', ')') }
            .filter { it.isNotBlank() }

        // 1. Full Name: top header lines (cleanly title-casing ALL-CAPS names like "AKSHAT KUMAR")
        val fullName = extractNameHeuristic(rawText)

        // 2. Email: prefer mailto: URI annotation first, then clean ASCII regex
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

        // 3. Phone: robust Indian + international phone matcher (10..13 normalized digits)
        val phone = extractBestPhone(rawText)

        // 4. LinkedIn: full https://www.linkedin.com/in/<slug> (matching with or without https:// / www.)
        val linkedInUrl = allUris.firstNotNullOfOrNull { normalizeLinkedInUrl(it) }
            ?: LINKEDIN_REGEX.find(rawText)?.value?.let { normalizeLinkedInUrl(it) }
            ?: ""

        // 5. GitHub: ALWAYS prefer exact profile root https://github.com/<username> (zero extra /repo segment!)
        val rawGithubCandidates = allUris.filter { it.contains("github.com/", ignoreCase = true) } +
            GITHUB_REGEX.findAll(rawText).map { it.value }.toList()
        val exactRoots = rawGithubCandidates
            .mapNotNull { normalizeGithubProfileRoot(it, requireRootOnly = true) }
            .distinct()
        val derivedRoots = rawGithubCandidates
            .mapNotNull { normalizeGithubProfileRoot(it, requireRootOnly = false) }
            .distinct()
        val githubUrl = exactRoots.firstOrNull() ?: derivedRoots.firstOrNull().orEmpty()

        // 6. Portfolio: ONLY real personal portfolio links (NEVER project demo links on vercel/netlify/onrender!)
        val portfolioUrl = headerUris.firstOrNull {
            isValidPersonalPortfolioUrl(it, fullName, githubUrl, inHeader = true)
        }?.let { ensureHttps(it) }
            ?: allUris.firstOrNull {
                isValidPersonalPortfolioUrl(it, fullName, githubUrl, inHeader = false)
            }?.let { ensureHttps(it) }
            ?: ""

        // 7. Education & marks regexes
        val college = extractCollege(rawText)
        val degree = DEGREE_REGEX.find(rawText)?.value?.trim().orEmpty()
        val branch = BRANCH_REGEX.find(rawText)?.value?.trim().orEmpty()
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

    private fun extractHeaderLines(rawText: String): List<String> {
        val result = mutableListOf<String>()
        for (line in rawText.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isBlank()) continue
            val lower = trimmed.lowercase(Locale.US)
            if (lower in SECTION_HEADER_STOP_WORDS ||
                lower.startsWith("projects") ||
                lower.startsWith("education") ||
                lower.startsWith("experience") ||
                lower.startsWith("summary")
            ) {
                break
            }
            result += trimmed
            if (result.size >= 8) break
        }
        return result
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
        if (candidate.startsWith("20") && digits.length == 10 && candidate.contains("202")) return ""
        return candidate
    }

    private fun isCleanEmail(value: String): Boolean {
        if (value.isBlank() || value.length > 80) return false
        if (!value.all { it.code in 33..126 }) return false
        return EMAIL_REGEX.matches(value)
    }

    private fun normalizeLinkedInUrl(raw: String): String? {
        val match = LINKEDIN_REGEX.find(raw.trim()) ?: return null
        val slug = match.groupValues[1].trim('/')
        if (slug.isBlank()) return null
        return "https://www.linkedin.com/in/$slug"
    }

    private fun normalizeGithubProfileRoot(raw: String, requireRootOnly: Boolean = false): String? {
        val match = GITHUB_REGEX.find(raw.trim()) ?: return null
        val username = match.groupValues[1].trim('/')
        val rest = match.groupValues[2].trim('/')
        if (username.isBlank()) return null
        if (username.lowercase(Locale.US) in GITHUB_RESERVED_PATHS) return null
        if (requireRootOnly && rest.isNotBlank()) return null
        return "https://github.com/$username"
    }

    private fun isValidPersonalPortfolioUrl(
        raw: String,
        fullName: String,
        githubUrl: String,
        inHeader: Boolean
    ): Boolean {
        val trimmed = raw.trim()
        val lower = trimmed.lowercase(Locale.US)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (lower.contains("mailto:")) return false
        if (lower.contains("linkedin.com") || lower.contains("github.com")) return false
        if (IGNORED_URL_DOMAINS.any { lower.contains(it) }) return false

        val isProjectHost = PROJECT_DEMO_HOSTS.any { lower.contains(it) }
        if (isProjectHost) {
            if (inHeader) return true
            // Allow only if the domain clearly includes the candidate's name or GitHub handle
            val handle = githubUrl.substringAfterLast('/', "").lowercase(Locale.US)
            val nameTokens = fullName.lowercase(Locale.US)
                .split(Regex("\\s+"))
                .filter { it.length >= 4 }
            val host = lower.substringAfter("://").substringBefore('/')
            val matchesOwner = (handle.length >= 4 && host.contains(handle)) ||
                nameTokens.any { host.contains(it) }
            return matchesOwner
        }

        return inHeader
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

    private fun extractNameHeuristic(text: String): String {
        val candidate = text.lineSequence()
            .take(10)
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

        // Convert pure ALL-CAPS name ("AKSHAT KUMAR") to clean Title Case ("Akshat Kumar")
        return if (candidate.isNotBlank() && candidate == candidate.uppercase(Locale.US)) {
            candidate.split(Regex("\\s+"))
                .joinToString(" ") { word ->
                    word.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
                }
        } else {
            candidate
        }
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

    /**
     * Extracts text from a PDF content stream using **strictly per-font** `ToUnicode` CMap lookup.
     * Tracks the active font name whenever encountering `/<fontName> <size> Tf`.
     */
    internal fun extractTextFromContentStream(
        content: String,
        fontCMapsByName: Map<String, Map<Int, String>>
    ): String {
        val out = StringBuilder()
        var i = 0
        val len = content.length
        var inTextBlock = false
        var activeFontName = ""

        while (i < len) {
            // Detect active font switch: /F1 10 Tf
            if (content[i] == '/') {
                val tfMatch = TF_OPERATOR_REGEX.find(content, i)
                if (tfMatch != null && tfMatch.range.first == i) {
                    activeFontName = tfMatch.groupValues[1]
                    i = tfMatch.range.last + 1
                    continue
                }
            }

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

            val activeCMap = fontCMapsByName[activeFontName].orEmpty()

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
                                    out.append(extractTextFromTjArray(content.substring(i + 1, endBracket), activeCMap))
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
                                    out.append(decodePdfHexString(content.substring(i + 1, closeIdx), activeCMap))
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

        if (cMap.isNotEmpty()) {
            // Try 2-byte CID lookup strictly against this font's CMap
            if (padded.length % 4 == 0) {
                val mapped2 = StringBuilder()
                var idx = 0
                var hitCount = 0
                while (idx + 4 <= padded.length) {
                    val cid2 = padded.substring(idx, idx + 4).toIntOrNull(16)
                    val hit = cid2?.let { cMap[it] }
                    if (hit != null) {
                        mapped2.append(hit)
                        hitCount++
                    }
                    idx += 4
                }
                if (hitCount > 0 && hitCount == padded.length / 4) {
                    return mapped2.toString()
                }
            }

            // Try 1-byte glyph lookup strictly against this font's CMap
            val mapped1 = StringBuilder()
            var hitCount1 = 0
            var j = 0
            while (j + 2 <= padded.length) {
                val cid1 = padded.substring(j, j + 2).toIntOrNull(16)
                val hit = cid1?.let { cMap[it] }
                if (hit != null) {
                    mapped1.append(hit)
                    hitCount1++
                }
                j += 2
            }
            if (hitCount1 > 0 && hitCount1 == padded.length / 2) {
                return mapped1.toString()
            }
        }

        // Fallback if this font has no ToUnicode CMap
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

        private val OBJ_START_REGEX = Regex("\\b(\\d+)\\s+\\d+\\s+obj\\b")
        private val TO_UNICODE_REF_REGEX = Regex("/ToUnicode\\s+(\\d+)\\s+\\d+\\s+R\\b")
        private val FONT_DICT_INLINE_REGEX = Regex("/Font\\s*<<(.*?)>>", setOf(RegexOption.DOT_MATCHES_ALL))
        private val FONT_DICT_REF_REGEX = Regex("/Font\\s+(\\d+)\\s+\\d+\\s+R\\b")
        private val FONT_ENTRY_REGEX = Regex("/([A-Za-z0-9_.-]+)\\s+(\\d+)\\s+\\d+\\s+R\\b")
        private val TF_OPERATOR_REGEX = Regex("/([A-Za-z0-9_.-]+)\\s+[0-9.]+\\s+Tf\\b")

        private val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
        private val PHONE_REGEX = Regex("(?:\\+\\d{1,3}[\\s.-]?)?(?:\\(?\\d{3,5}\\)?[\\s.-]?){1,3}\\d{3,5}")
        private val LINKEDIN_REGEX = Regex("(?:https?://)?(?:www\\.)?linkedin\\.com/in/([a-zA-Z0-9_-]+)/?", RegexOption.IGNORE_CASE)
        private val GITHUB_REGEX = Regex("(?:https?://)?(?:www\\.)?github\\.com/([a-zA-Z0-9_.-]+)(?:/([a-zA-Z0-9_.-]+))?", RegexOption.IGNORE_CASE)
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
        private val PROJECT_DEMO_HOSTS = listOf(
            "vercel.app", "netlify.app", "onrender.com", "herokuapp.com",
            "railway.app", "pages.dev", "web.app", "streamlit.app"
        )
        private val GITHUB_RESERVED_PATHS = setOf(
            "features", "topics", "explore", "settings", "notifications", "login", "signup", "orgs", "marketplace"
        )
        /**
         * Detects and repairs PDF subset-font CID-shifted text (commonly shifted by -29 ASCII
         * with single-character spacing, e.g. `"$ . 6 + $ 7"` -> `"AKSHAT"`,
         * `"3 5 2 - ( & 7 6"` -> `"PROJECTS"`). Safe no-op on normal text.
         */
        fun normalizeCidShiftedText(raw: String): String {
            if (raw.length < 40) return raw
            // Quick probe on first 1,200 chars: check if +29 shifting dramatically increases English letters
            // or reveals canonical resume section headers.
            val probe = raw.take(1200)
            val rawLetters = probe.count { it in 'A'..'Z' || it in 'a'..'z' }
            val rawSymbols = probe.count { it in "$&'()*+,-./0123456789:;<=>?@#" }
            val shiftedProbe = buildString(probe.length) {
                for (ch in probe) {
                    val o = ch.code
                    when {
                        ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r' -> append(ch)
                        o in 3..94 -> append((o + 29).toChar())
                        else -> append(ch)
                    }
                }
            }
            val shiftedLetters = shiftedProbe.count { it in 'A'..'Z' || it in 'a'..'z' }
            val collapsedProbe = collapseInterCharSpaces(shiftedProbe).uppercase(Locale.US)
            val hasResumeHeader = listOf("SUMMARY", "EDUCATION", "PROJECTS", "EXPERIENCE", "SKILLS")
                .any { collapsedProbe.contains(it) }
            val looksShifted = (rawSymbols >= rawLetters / 2 && shiftedLetters > rawLetters * 1.4) ||
                (hasResumeHeader && !raw.uppercase(Locale.US).contains("EDUCATION") &&
                    !raw.uppercase(Locale.US).contains("PROJECTS") &&
                    !raw.uppercase(Locale.US).contains("SUMMARY"))
            if (!looksShifted) return raw

            val decoded = buildString(raw.length) {
                for (ch in raw) {
                    val o = ch.code
                    when {
                        ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r' -> append(ch)
                        o in 3..94 -> append((o + 29).toChar())
                        else -> append(ch)
                    }
                }
            }
            return collapseInterCharSpaces(decoded)
                .replace(Regex("[ ]{2,}"), " ")
                .replace(Regex("\\n[ ]+"), "\n")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }

        private fun collapseInterCharSpaces(input: String): String {
            // Process line-by-line so newlines are never swallowed as \s{2,}.
            val sentinel = "\u0001"
            val collapsedLines = input.split('\n', '\r').map { rawLine ->
                val line = rawLine.trim()
                if (line.isBlank()) return@map ""
                val tokens = line.split(Regex(" +")).filter { it.isNotEmpty() }
                val singleCharRatio = if (tokens.isEmpty()) 0.0 else tokens.count { it.length == 1 }.toDouble() / tokens.size
                if (tokens.size >= 4 && singleCharRatio >= 0.55) {
                    line
                        .replace(Regex(" {2,}"), sentinel)
                        .replace(" ", "")
                        .replace(sentinel, " ")
                } else {
                    line
                }
            }
            return collapsedLines.joinToString("\n")
                .replace('\t', '&')
                .replace(Regex("'(?=[A-Z0-9])"), "\n")
                .replace(Regex("=(?=[A-Z0-9])"), "\n")
                .replace(Regex("(?<!\\S)_(?!\\S)"), "|")
                .replace(Regex("\\b(SUMMARY|EDUCATION|PROJECTS|TECHNICAL SKILLS|SKILLS|EXPERIENCE(?:\\s*&\\s*LEADERSHIP)?|CERTIFICATIONS)\\b(?=\\s+\\S)"), "$1\n")
        }

        /**
         * Pure JVM-testable zero-AI parser extracting Projects, Experiences, Skills, Education,
         * and Summary directly from extracted resume text so resumes are NEVER stripped down to
         * just name/phone/education when AI is missing, slow, or skipped during onboarding.
         */
        fun parseStructuredSectionsLocally(
            rawText: String,
            uris: List<String> = emptyList()
        ): ResumeProfileData {
            if (rawText.isBlank()) return ResumeProfileData()
            val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
            val sections = linkedMapOf<String, MutableList<String>>()
            var currentSection = "header"
            sections[currentSection] = mutableListOf()

            val headerMatchers = listOf(
                "projects" to Regex("^(?:selected\\s+|key\\s+|personal\\s+|academic\\s+)?projects?\\b[:\\s-]*$", RegexOption.IGNORE_CASE),
                "experience" to Regex("^(?:work\\s+|professional\\s+|relevant\\s+)?experience\\b[:\\s-]*$", RegexOption.IGNORE_CASE),
                "skills" to Regex("^(?:technical\\s+|core\\s+|key\\s+)?skills?(?:\\s*&\\s*tools)?\\b[:\\s-]*$", RegexOption.IGNORE_CASE),
                "education" to Regex("^education\\b[:\\s-]*$", RegexOption.IGNORE_CASE),
                "summary" to Regex("^(?:professional\\s+)?(?:summary|profile|objective|about)\\b[:\\s-]*$", RegexOption.IGNORE_CASE),
                "certifications" to Regex("^(?:certifications?|achievements?|awards?)\\b[:\\s-]*$", RegexOption.IGNORE_CASE)
            )

            for (line in lines) {
                val matched = headerMatchers.firstOrNull { (_, rx) ->
                    line.length <= 36 && rx.matches(line)
                }?.first
                if (matched != null) {
                    currentSection = matched
                    sections.getOrPut(currentSection) { mutableListOf() }
                } else {
                    sections.getOrPut(currentSection) { mutableListOf() }.add(line)
                }
            }

            // Parse Skills lines ("Category: Kotlin, Python, SQL" or raw comma lists)
            val parsedSkills = sections["skills"].orEmpty().mapNotNull { line ->
                val clean = line.removePrefix("•").removePrefix("-").removePrefix("*").trim()
                if (clean.length < 2) return@mapNotNull null
                if (':' in clean && clean.substringBefore(':').length in 2..28) {
                    com.jobpilot.app.data.model.SkillCategoryLine(
                        category = clean.substringBefore(':').trim(),
                        skills = clean.substringAfter(':').trim()
                    )
                } else {
                    com.jobpilot.app.data.model.SkillCategoryLine(
                        category = "Technical Skills",
                        skills = clean
                    )
                }
            }.filter { it.skills.isNotBlank() }

            // Parse Projects (title | tech stack, followed by bullets)
            val parsedProjects = mutableListOf<com.jobpilot.app.data.model.ProjectEntry>()
            val projLines = sections["projects"].orEmpty()
            var curProjTitle = ""
            var curProjStack = ""
            val curProjBullets = mutableListOf<String>()
            fun flushProject() {
                if (curProjTitle.isNotBlank()) {
                    val matchedLink = uris.firstOrNull { u ->
                        val slug = curProjTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
                        slug.length >= 4 && u.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").contains(slug)
                    }.orEmpty()
                    parsedProjects += com.jobpilot.app.data.model.ProjectEntry(
                        title = curProjTitle.take(80),
                        techStack = curProjStack.take(120),
                        link = matchedLink,
                        bullets = curProjBullets.toList()
                    )
                }
                curProjTitle = ""
                curProjStack = ""
                curProjBullets.clear()
            }
            for (line in projLines) {
                val isBullet = line.startsWith("•") || line.startsWith("-") || line.startsWith("*") || line.startsWith("▪")
                val isContinuation = curProjBullets.isNotEmpty() &&
                    line.first().isLowerCase() &&
                    '|' !in line &&
                    !line.contains(" — ") &&
                    !line.contains(" - ") &&
                    !YEAR_RANGE_END_REGEX.containsMatchIn(line)
                if (isBullet) {
                    val b = line.removePrefix("•").removePrefix("-").removePrefix("*").removePrefix("▪").trim()
                    if (b.isNotBlank()) {
                        if (curProjTitle.isBlank()) curProjTitle = b.take(60)
                        curProjBullets += b
                    }
                } else if (isContinuation) {
                    val lastIdx = curProjBullets.lastIndex
                    curProjBullets[lastIdx] = "${curProjBullets[lastIdx]} $line"
                } else {
                    // Looks like a project header line
                    flushProject()
                    if ('|' in line) {
                        curProjTitle = line.substringBefore('|').trim()
                        curProjStack = line.substringAfter('|').trim()
                    } else if (" — " in line || " - " in line) {
                        val parts = line.split(Regex("\\s+[—–-]\\s+"), limit = 2)
                        curProjTitle = parts[0].trim()
                        curProjStack = parts.getOrNull(1)?.trim().orEmpty()
                    } else {
                        curProjTitle = line.trim()
                    }
                }
            }
            flushProject()

            // Parse Experience blocks (header line + bullets)
            val parsedExperiences = mutableListOf<com.jobpilot.app.data.model.ExperienceEntry>()
            val expLines = sections["experience"].orEmpty()
            var curRole = ""
            var curCompany = ""
            var curDates = ""
            val curExpBullets = mutableListOf<String>()
            fun flushExp() {
                if (curRole.isNotBlank() || curCompany.isNotBlank()) {
                    parsedExperiences += com.jobpilot.app.data.model.ExperienceEntry(
                        role = curRole.take(80),
                        company = curCompany.take(80),
                        dateRange = curDates.take(40),
                        bullets = curExpBullets.toList()
                    )
                }
                curRole = ""
                curCompany = ""
                curDates = ""
                curExpBullets.clear()
            }
            for (line in expLines) {
                val isBullet = line.startsWith("•") || line.startsWith("-") || line.startsWith("*") || line.startsWith("▪")
                val isContinuation = curExpBullets.isNotEmpty() &&
                    line.first().isLowerCase() &&
                    '|' !in line &&
                    !YEAR_RANGE_END_REGEX.containsMatchIn(line)
                if (isBullet) {
                    val b = line.removePrefix("•").removePrefix("-").removePrefix("*").removePrefix("▪").trim()
                    if (b.isNotBlank()) curExpBullets += b
                } else if (isContinuation) {
                    val lastIdx = curExpBullets.lastIndex
                    curExpBullets[lastIdx] = "${curExpBullets[lastIdx]} $line"
                } else {
                    flushExp()
                    val parts = line.split('|').map { it.trim() }.filter { it.isNotBlank() }
                    curRole = parts.getOrNull(0).orEmpty()
                    curCompany = parts.getOrNull(1).orEmpty()
                    curDates = parts.getOrNull(2).orEmpty()
                }
            }
            flushExp()

            // Parse Education lines
            val eduLines = sections["education"].orEmpty()
            val parsedEducation = if (eduLines.isNotEmpty()) {
                listOf(
                    com.jobpilot.app.data.model.EducationEntry(
                        institution = eduLines.firstOrNull().orEmpty(),
                        degree = eduLines.getOrNull(1).orEmpty(),
                        dateRange = Regex("20[1-3]\\d(?:\\s*[-–—]\\s*(?:20[1-3]\\d|Present))?")
                            .find(eduLines.joinToString(" "))?.value.orEmpty(),
                        gpa = Regex("(?:CGPA|GPA)[:\\s]*([0-9]+(?:\\.[0-9]+)?(?:/[0-9]+)?)", RegexOption.IGNORE_CASE)
                            .find(eduLines.joinToString(" "))?.groupValues?.get(1).orEmpty()
                    )
                )
            } else emptyList()

            return ResumeProfileData(
                summary = sections["summary"].orEmpty().joinToString(" ").take(400),
                education = parsedEducation,
                experiences = parsedExperiences,
                projects = parsedProjects,
                skills = parsedSkills
            )
        }

        private val SECTION_HEADER_STOP_WORDS = setOf(
            "education", "experience", "projects", "skills", "summary", "certifications",
            "achievements", "publications", "profile", "contact", "objective", "technical skills"
        )
    }
}
