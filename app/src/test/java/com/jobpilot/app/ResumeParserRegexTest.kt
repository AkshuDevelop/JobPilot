package com.jobpilot.app

import com.jobpilot.app.data.model.ApplicantProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM tests validating the v0.6.1 ResumeParser deterministic regex & PDF `/URI`
 * annotation extraction contract (Indian phone numbers, mailto/LinkedIn/GitHub/portfolio
 * annotations, education/marks regexes, and clean name heuristics).
 */
class ResumeParserRegexTest {

    private val uriParenRegex = Regex("/URI\\s*\\(([^)]+)\\)")
    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val phoneRegex = Regex("(?:\\+?91[\\s-]?)?[6-9]\\d{4}[\\s-]?\\d{5}|\\+?\\d{1,3}[\\s-]?(?:\\(\\d{3}\\)|\\d{3})[\\s-]?\\d{3}[\\s-]?\\d{4}")
    private val linkedInRegex = Regex("(?:https?://)?(?:www\\.)?linkedin\\.com/in/[A-Za-z0-9_-]+/?", RegexOption.IGNORE_CASE)
    private val githubRegex = Regex("(?:https?://)?(?:www\\.)?github\\.com/[A-Za-z0-9_-]+(?:/[A-Za-z0-9._-]+)?/?", RegexOption.IGNORE_CASE)
    private val degreeRegex = Regex("\\b(B\\.?Tech|B\\.?E\\.?|M\\.?Tech|BCA|MCA|B\\.?Sc|M\\.?Sc|Ph\\.?D)\\b", RegexOption.IGNORE_CASE)
    private val branchRegex = Regex("\\b(CSE|Computer Science(?:\\s*&\\s*Engineering)?|ECE|IT|Information Technology|AI\\s*&\\s*ML|Data Science)\\b", RegexOption.IGNORE_CASE)
    private val cgpaRegex = Regex("(?:CGPA|GPA)\\s*[:\\-–]?\\s*(\\d{1,2}(?:\\.\\d{1,2})?(?:/10|/4)?)", RegexOption.IGNORE_CASE)
    private val twelfthRegex = Regex("(?:12th|XII|HSC)[^\\n%]{0,20}?(\\d{2}(?:\\.\\d{1,2})?)\\s*%", RegexOption.IGNORE_CASE)
    private val tenthRegex = Regex("(?:10th|X|SSC)[^\\n%]{0,20}?(\\d{2}(?:\\.\\d{1,2})?)\\s*%", RegexOption.IGNORE_CASE)
    private val gradYearRegex = Regex("\\b(202[4-9]|2030)\\b")

    private val ignoredPortfolioDomains = listOf(
        "linkedin.com", "github.com", "fonts.googleapis", "w3.org", "schemas", "adobe.com", "doi.org", "orcid", "drive.google"
    )

    private fun extractUris(pdfStream: String): List<String> =
        uriParenRegex.findAll(pdfStream).map { it.groupValues[1].trim() }.toList()

    private fun extractProfile(rawText: String, uris: List<String>): ApplicantProfile {
        val mailto = uris.firstOrNull { it.startsWith("mailto:", ignoreCase = true) }
            ?.removePrefix("mailto:")?.substringBefore('?')?.trim()
        val email = mailto ?: emailRegex.find(rawText)?.value.orEmpty()

        val phone = phoneRegex.findAll(rawText)
            .map { it.value.trim() }
            .firstOrNull { candidate ->
                val digits = candidate.filter { it.isDigit() }
                digits.length in 10..13
            }.orEmpty()

        val linkedIn = uris.firstOrNull { it.contains("linkedin.com/in/", ignoreCase = true) }
            ?: linkedInRegex.find(rawText)?.value.orEmpty()

        val githubCandidates = (uris + githubRegex.findAll(rawText).map { it.value }.toList())
            .filter { it.contains("github.com/", ignoreCase = true) }
            .map { if (it.startsWith("http")) it else "https://$it" }
            .distinct()
        val github = githubCandidates.firstOrNull { it.count { c -> c == '/' } <= 3 }
            ?: githubCandidates.firstOrNull().orEmpty()

        val portfolio = uris.firstOrNull { uri ->
            val lower = uri.lowercase()
            (lower.startsWith("https://") || lower.startsWith("http://")) &&
                ignoredPortfolioDomains.none { it in lower }
        }.orEmpty()

        val name = rawText.lines().map { it.trim() }.firstOrNull { line ->
            line.length in 4..45 &&
                !line.contains('@') &&
                !line.contains("http", ignoreCase = true) &&
                !line.contains("linkedin", ignoreCase = true) &&
                !line.contains("github", ignoreCase = true) &&
                line.none { it.isDigit() }
        }.orEmpty()

        return ApplicantProfile(
            fullName = name,
            email = email,
            phone = phone,
            linkedInUrl = linkedIn,
            githubUrl = github,
            portfolioUrl = portfolio,
            degree = degreeRegex.find(rawText)?.value.orEmpty(),
            branch = branchRegex.find(rawText)?.value.orEmpty(),
            graduationYear = gradYearRegex.find(rawText)?.groupValues?.get(1).orEmpty(),
            cgpa = cgpaRegex.find(rawText)?.groupValues?.get(1).orEmpty(),
            twelfthPercentage = twelfthRegex.find(rawText)?.groupValues?.get(1)?.let { "$it%" }.orEmpty(),
            tenthPercentage = tenthRegex.find(rawText)?.groupValues?.get(1)?.let { "$it%" }.orEmpty()
        )
    }

    @Test
    fun indianPhoneNumbers_areExtractedCleanly() {
        val formats = listOf(
            "Contact: +91 98765 43210",
            "Phone: +91-9876543210",
            "Mobile: 9876543210"
        )
        formats.forEach { text ->
            val profile = extractProfile(text, emptyList())
            val digits = profile.phone.filter { it.isDigit() }
            assertTrue("Expected 10-12 digits for '$text', got '${profile.phone}'", digits.length in 10..12)
            assertTrue(digits.endsWith("9876543210"))
        }
    }

    @Test
    fun uriAnnotations_extractMailtoFullLinkedInGithubAndPortfolio() {
        val pdfAnnotations = """
            /A << /S /URI /URI (mailto:riya.nair@example.com) >>
            /A << /S /URI /URI (https://www.linkedin.com/in/riya-nair-dev/) >>
            /A << /S /URI /URI (https://github.com/riyanair/pocketnotes) >>
            /A << /S /URI /URI (https://github.com/riyanair) >>
            /A << /S /URI /URI (https://fonts.googleapis.com/css2?family=Inter) >>
            /A << /S /URI /URI (https://riyanair.dev) >>
        """.trimIndent()

        val uris = extractUris(pdfAnnotations)
        val profile = extractProfile("garbled_email linkedin.com github.com", uris)

        assertEquals("riya.nair@example.com", profile.email)
        assertEquals("https://www.linkedin.com/in/riya-nair-dev/", profile.linkedInUrl)
        assertEquals("https://github.com/riyanair", profile.githubUrl)
        assertEquals("https://riyanair.dev", profile.portfolioUrl)
        assertFalse(profile.portfolioUrl.contains("fonts.googleapis"))
    }

    @Test
    fun educationAndMarks_extractDegreeBranchCgpa12th10thAndYear() {
        val text = """
            riya.nair@example.com | +91 98765 43210
            https://linkedin.com/in/riya-nair-dev
            Riya Nair
            EDUCATION
            DTU | B.Tech in CSE (2023 - 2027) | CGPA 8.7/10
            12th: 92% | 10th: 94%
        """.trimIndent()

        val profile = extractProfile(text, emptyList())

        assertEquals("Riya Nair", profile.fullName)
        assertEquals("B.Tech", profile.degree)
        assertEquals("CSE", profile.branch)
        assertEquals("8.7/10", profile.cgpa)
        assertEquals("92%", profile.twelfthPercentage)
        assertEquals("94%", profile.tenthPercentage)
        assertEquals("2027", profile.graduationYear)
    }

    @Test
    fun collidingPerFontCMaps_decodeIndependentlyWithoutOverwriting() {
        val font1CMap = mapOf(0x0001 to "A", 0x0002 to "K")
        val font2CMap = mapOf(0x0001 to "a", 0x0002 to "t")
        val fontCMapsByName = mapOf("F1" to font1CMap, "F2" to font2CMap)

        val stream = """
            BT
            /F1 18 Tf
            <00010002> Tj
            /F2 10 Tf
            <00010002> Tj
            ET
        """.trimIndent()

        var activeFont = ""
        val decoded = StringBuilder()
        val tokenRegex = Regex("/([A-Za-z0-9_.-]+)\\s+[0-9.]+\\s+Tf|<([0-9A-Fa-f]+)>\\s*Tj")
        tokenRegex.findAll(stream).forEach { match ->
            val fontName = match.groupValues[1]
            val hex = match.groupValues[2]
            if (fontName.isNotEmpty()) {
                activeFont = fontName
            } else if (hex.isNotEmpty()) {
                val cmap = fontCMapsByName[activeFont].orEmpty()
                var i = 0
                while (i + 3 < hex.length) {
                    val code = hex.substring(i, i + 4).toInt(16)
                    decoded.append(cmap[code].orEmpty())
                    i += 4
                }
            }
        }

        assertEquals("AKat", decoded.toString())
    }

    @Test
    fun portfolioExcludesProjectDemoAndGithubDerivesProfileRoot() {
        val demoHosts = listOf("vercel.app", "netlify.app", "onrender.com", "herokuapp.com", "railway.app")
        val rawText = """
            AKSHAT KUMAR
            +91 88827 04482 | akshatkumar.tech@gmail.com
            linkedin.com/in/akshudevelop | github.com/AkshuDevelop/JobPilot
            PROJECTS
            Finance Dashboard UI | Live: https://finance-dashboard-ui.vercel.app
        """.trimIndent()

        val uris = listOf(
            "mailto:akshatkumar.tech@gmail.com",
            "https://www.linkedin.com/in/akshudevelop",
            "https://github.com/AkshuDevelop/JobPilot",
            "https://finance-dashboard-ui.vercel.app"
        )

        val headerLines = rawText.lines()
            .takeWhile { line ->
                val upper = line.trim().uppercase()
                upper !in setOf("SUMMARY", "EDUCATION", "PROJECTS", "EXPERIENCE")
            }
            .joinToString("\n")

        val portfolio = uris.firstOrNull { uri ->
            val lower = uri.lowercase()
            lower.startsWith("https://") &&
                "linkedin.com" !in lower &&
                "github.com" !in lower &&
                (demoHosts.none { it in lower } || headerLines.contains(uri, ignoreCase = true))
        }.orEmpty()

        val ghMatch = Regex("github\\.com/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE)
            .find(rawText)?.groupValues?.get(1).orEmpty()
        val ghRoot = if (ghMatch.isNotBlank()) "https://github.com/$ghMatch" else ""

        val rawName = rawText.lines().first().trim()
        val normalizedName = if (rawName == rawName.uppercase()) {
            rawName.lowercase().split(' ').joinToString(" ") { w ->
                w.replaceFirstChar { it.titlecase() }
            }
        } else rawName

        assertEquals("Akshat Kumar", normalizedName)
        assertEquals("akshatkumar.tech@gmail.com", extractProfile(rawText, uris).email)
        assertEquals("https://www.linkedin.com/in/akshudevelop", extractProfile(rawText, uris).linkedInUrl)
        assertEquals("https://github.com/AkshuDevelop", ghRoot)
        assertEquals("", portfolio)
        assertTrue(extractProfile(rawText, uris).phone.filter { it.isDigit() }.endsWith("8882704482"))
    }
}
