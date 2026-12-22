package com.jobpilot.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

class DeduplicationAndHashTest {

    private val trackingParams = setOf(
        "ref", "ref_src", "fbclid", "gclid", "mc_cid", "mc_eid",
        "source", "src", "igshid", "si", "trk", "trkinfo", "campaign"
    )

    private fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            val uri = URI(trimmed)
            val scheme = (uri.scheme ?: "https").lowercase(Locale.US)
            val host = (uri.host ?: "").lowercase(Locale.US).removePrefix("www.")
            val path = (uri.path ?: "").trimEnd('/')
            val query = uri.rawQuery
                ?.split('&')
                ?.filter { param ->
                    val key = param.substringBefore('=').lowercase(Locale.US)
                    key.isNotBlank() && !key.startsWith("utm_") && key !in trackingParams
                }
                ?.sorted()
                ?.joinToString("&")
                .orEmpty()
            buildString {
                append(scheme)
                append("://")
                append(host)
                append(path)
                if (query.isNotBlank()) {
                    append('?')
                    append(query)
                }
            }
        }.getOrElse {
            trimmed.lowercase(Locale.US).substringBefore('#').trimEnd('/')
        }
    }

    private fun normalizeText(input: String): String {
        return input.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    private fun normalizeAndHash(url: String, company: String, title: String): String {
        val canonicalKey = normalizeUrl(url).ifBlank {
            "fallback:${normalizeText(company)}|${normalizeText(title)}"
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonicalKey.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    @Test
    fun urlNormalization_stripsTrackingParamsAndWwwAndTrailingSlash() {
        val a = normalizeAndHash(
            url = "https://www.greenhouse.io/acme/jobs/123/?utm_source=linkedin&utm_medium=social&ref=feed&fbclid=abc#apply",
            company = "Acme",
            title = "Android Intern"
        )
        val b = normalizeAndHash(
            url = "https://greenhouse.io/acme/jobs/123?gclid=xyz&trk=public_post",
            company = "Acme Corp",
            title = "Android Developer Intern"
        )
        assertEquals(a, b)
        assertEquals(64, a.length)
        assertTrue(a.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun urlNormalization_preservesFunctionalQueryParamsSorted() {
        val a = normalizeAndHash(
            url = "https://jobs.example.com/view?role=android&id=42&utm_campaign=fall",
            company = "Example",
            title = "Android Dev"
        )
        val b = normalizeAndHash(
            url = "https://jobs.example.com/view?id=42&role=android",
            company = "Example",
            title = "Android Dev"
        )
        val differentId = normalizeAndHash(
            url = "https://jobs.example.com/view?id=99&role=android",
            company = "Example",
            title = "Android Dev"
        )

        assertEquals(a, b)
        assertNotEquals(a, differentId)
    }

    @Test
    fun fallbackHash_usesNormalizedCompanyAndTitleWhenUrlBlank() {
        val a = normalizeAndHash(url = "", company = "Acme Labs!", title = "Android Developer Intern")
        val b = normalizeAndHash(url = "   ", company = "acme   labs", title = "android-developer-intern")
        val c = normalizeAndHash(url = "", company = "Acme Labs", title = "Backend Engineer")

        assertEquals(a, b)
        assertNotEquals(a, c)
    }
}
