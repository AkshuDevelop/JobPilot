package com.jobpilot.app.data.network

import com.jobpilot.app.automation.EmailRecipientValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.Locale
import java.util.concurrent.TimeUnit

data class FetchedJobDetails(
    val fullDescription: String,
    val location: String = "",
    val contactEmails: List<String> = emptyList(),
    val yearsRequired: Int? = null,
    val isJsShellOnly: Boolean = false
)

class JdPageFetcher(
    private val httpClient: OkHttpClient
) {
    private val fetchClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun fetchFullJobPage(
        url: String,
        cookieHeader: String = ""
    ): FetchedJobDetails? = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return@withContext null
        }

        val reqBuilder = Request.Builder()
            .url(trimmed)
            .addHeader("Accept", "text/html,application/xhtml+xml")
            .addHeader(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
        if (cookieHeader.isNotBlank()) {
            reqBuilder.addHeader("Cookie", cookieHeader)
        }

        val html = runCatching {
            fetchClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull() ?: return@withContext null

        extractFromHtml(html, trimmed)
    }

    fun extractFromHtml(html: String, url: String = ""): FetchedJobDetails {
        val doc = Jsoup.parse(html, url)
        doc.select("script, style, nav, footer, header, noscript, iframe, svg").remove()

        val mainEl = doc.selectFirst("article, main, [role=main], .job-description, #job-description, .posting")
            ?: doc.body()
        val rawText = mainEl?.text().orEmpty()
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .take(12_000)

        val emails = EMAIL_REGEX.findAll(rawText)
            .map { it.value.trim().lowercase(Locale.US) }
            .filterNot { email ->
                INVALID_EMAIL_SUFFIXES.any { email.endsWith(it) } ||
                    email.contains("example.com") ||
                    email.contains("sentry.io") ||
                    email.contains("wixpress.com") ||
                    EmailRecipientValidator.isBlocked(email)
            }
            .distinct()
            .take(5)
            .toList()

        val yearsRequired = YEARS_REGEX.findAll(rawText)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 0..20 }
            .minOrNull()

        val location = doc.selectFirst("[data-test=location], .location, .posting-categories .location")
            ?.text()
            ?.trim()
            .orEmpty()

        return FetchedJobDetails(
            fullDescription = rawText,
            location = location,
            contactEmails = emails,
            yearsRequired = yearsRequired,
            isJsShellOnly = rawText.length < 180
        )
    }

    companion object {
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val YEARS_REGEX = Regex("\\b(\\d{1,2})\\+?\\s*(?:years?|yrs?)\\b", RegexOption.IGNORE_CASE)
        private val INVALID_EMAIL_SUFFIXES = listOf(".png", ".jpg", ".jpeg", ".gif", ".svg", ".webp")
    }
}
