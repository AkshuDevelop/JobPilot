package com.jobpilot.app.automation

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.jobpilot.app.data.model.DiscoveredJob
import com.jobpilot.app.data.model.PortalCrawlReport
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.network.JobUrlFilter
import com.jobpilot.app.data.prefs.UserSettings
import com.jobpilot.app.data.security.PortalCookieHelper
import com.jobpilot.app.data.security.PortalSessionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Authenticated offscreen WebView crawler sharing persistent [CookieManager] sessions
 * established via `PortalLoginsScreen`.
 *
 * Strictly extracts ONLY individual leaf job URLs verified by [JobUrlFilter.isIndividualJobUrl].
 * Never inserts search/directory URLs as fallback!
 */
class PortalCrawler(private val context: Context) {

    suspend fun crawlPortals(
        portals: List<PortalType>,
        settings: UserSettings,
        resumeKeywords: Set<String>
    ): PortalCrawlReport {
        val collected = mutableListOf<DiscoveredJob>()
        val needingLogin = mutableListOf<String>()

        for (portal in portals) {
            val status = PortalCookieHelper.checkPortalSession(portal)
            if (status != PortalSessionStatus.SIGNED_IN) {
                needingLogin += portal.name
                continue
            }

            val searchUrls = buildSearchUrls(portal, settings, resumeKeywords)
            val portalCollected = mutableListOf<DiscoveredJob>()
            for (searchUrl in searchUrls) {
                val jobs = runCatching {
                    extractJobsFromPortal(portal, searchUrl)
                }.getOrDefault(emptyList())
                portalCollected.addAll(jobs)
            }

            // Strictly allow ONLY individual leaf job URLs
            val validJobs = portalCollected
                .distinctBy { it.url.lowercase(Locale.US).trimEnd('/') }
                .filter { job ->
                    job.url.isNotBlank() &&
                        job.title.isNotBlank() &&
                        JobUrlFilter.isIndividualJobUrl(job.url, job.title)
                }
            collected.addAll(validJobs)
            runCatching { CookieManager.getInstance().flush() }
        }

        val deduped = collected.distinctBy { it.url.lowercase(Locale.US).trimEnd('/') }
        return PortalCrawlReport(
            jobs = deduped,
            portalsNeedingLogin = needingLogin.distinct()
        )
    }

    /**
     * Offscreen WebView DOM text extractor used when [com.jobpilot.app.data.network.JdPageFetcher]
     * encounters a JS-rendered shell (`isJsShellOnly == true`).
     */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetchRenderedJdText(url: String): String? = withTimeoutOrNull(JD_TIMEOUT_MS) {
        withContext(Dispatchers.Main) {
            var webView: WebView? = null
            try {
                val wv = createConfiguredWebView()
                webView = wv
                var pageFinished = false
                wv.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        return request?.url?.scheme?.equals("https", ignoreCase = true) != true
                    }

                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        pageFinished = true
                    }
                }
                wv.loadUrl(url)

                // Wait for page load + brief JS hydration
                var elapsed = 0L
                while (!pageFinished && elapsed < 5000L) {
                    delay(250L)
                    elapsed += 250L
                }
                delay(1200L)

                val rawText = evaluateJsAsync(
                    wv,
                    "(function(){return (document.body && document.body.innerText) ? document.body.innerText : '';})();"
                )
                val decoded = decodeJsString(rawText)
                val cleaned = decoded
                    .replace(Regex("[ \\t]{2,}"), " ")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
                if (cleaned.length >= 120) cleaned.take(5000) else null
            } finally {
                teardownWebView(webView)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun extractJobsFromPortal(
        portal: PortalType,
        searchUrl: String
    ): List<DiscoveredJob> = withTimeoutOrNull(PORTAL_TIMEOUT_MS) {
        withContext(Dispatchers.Main) {
            var webView: WebView? = null
            try {
                val wv = createConfiguredWebView()
                webView = wv
                var pageFinished = false
                wv.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        return request?.url?.scheme?.equals("https", ignoreCase = true) != true
                    }

                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        pageFinished = true
                    }
                }
                wv.loadUrl(searchUrl)

                val extractorJs = buildExtractorJs(portal)
                var elapsed = 0L
                var lastParsed: List<DiscoveredJob> = emptyList()

                while (elapsed < PORTAL_POLL_MAX_MS) {
                    delay(600L)
                    elapsed += 600L
                    if (!pageFinished && elapsed < 3500L) continue

                    val rawJson = evaluateJsAsync(wv, extractorJs)
                    val parsed = parseExtractedJobs(portal, rawJson)
                    if (parsed.isNotEmpty()) {
                        lastParsed = parsed
                        break
                    }
                }
                lastParsed.take(MAX_JOBS_PER_PORTAL)
            } finally {
                teardownWebView(webView)
            }
        }
    } ?: emptyList()

    private fun teardownWebView(webView: WebView?) {
        if (webView == null) return
        runCatching { webView.stopLoading() }
        runCatching { webView.loadUrl("about:blank") }
        runCatching { webView.clearHistory() }
        runCatching { webView.removeAllViews() }
        runCatching { webView.destroy() }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(): WebView {
        val wv = WebView(context.applicationContext)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            userAgentString = MOBILE_CHROME_UA
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(wv, true)
        return wv
    }

    private suspend fun evaluateJsAsync(webView: WebView, script: String): String {
        return suspendCancellableCoroutine { cont ->
            webView.evaluateJavascript(script) { result ->
                if (cont.isActive) cont.resume(result.orEmpty())
            }
        }
    }

    private fun decodeJsString(raw: String): String {
        if (raw.isBlank() || raw == "null") return ""
        return if (raw.startsWith("\"")) {
            runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
        } else {
            raw
        }
    }

    private fun parseExtractedJobs(portal: PortalType, rawResult: String): List<DiscoveredJob> {
        val decoded = decodeJsString(rawResult)
        if (decoded.isBlank() || decoded == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(decoded)
            val out = mutableListOf<DiscoveredJob>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val company = obj.optString("company").trim()
                val location = obj.optString("location").trim()
                val salary = obj.optString("salary").trim()
                val url = obj.optString("url").trim()
                if (title.isBlank() || url.isBlank()) continue
                val desc = if (salary.isNotBlank()) "Compensation: $salary" else ""
                val isRemote = location.contains("remote", ignoreCase = true) ||
                    location.contains("work from home", ignoreCase = true) ||
                    title.contains("remote", ignoreCase = true)
                out += DiscoveredJob(
                    title = title,
                    company = company,
                    location = location,
                    source = portal.label,
                    url = url,
                    description = desc,
                    isRemote = isRemote
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun buildSearchUrls(
        portal: PortalType,
        settings: UserSettings,
        resumeKeywords: Set<String>
    ): List<String> {
        val roles = settings.targetRoles.split(',').map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty { listOfNotNull(resumeKeywords.firstOrNull()) }
            .ifEmpty { listOf("software engineer intern") }
            .distinct()
            .take(2)
        return roles.map { role -> buildSearchUrlForRole(portal, role, settings) }.distinct()
    }

    private fun buildSearchUrlForRole(
        portal: PortalType,
        primaryRole: String,
        settings: UserSettings
    ): String {
        val primaryCity = settings.preferredLocations.split(',').map { it.trim() }.firstOrNull { it.isNotBlank() }
            ?: "India"
        val wantsIntern = settings.selectedJobTypes.any { it.contains("intern", ignoreCase = true) } ||
            primaryRole.contains("intern", ignoreCase = true)

        val qRole = URLEncoder.encode(primaryRole, StandardCharsets.UTF_8.name())
        val qCity = URLEncoder.encode(primaryCity, StandardCharsets.UTF_8.name())
        val slugRole = primaryRole.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val slugCity = primaryCity.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-')

        return when (portal) {
            PortalType.LINKEDIN ->
                "https://www.linkedin.com/jobs/search/?keywords=$qRole&location=$qCity&f_TPR=r604800"
            PortalType.NAUKRI ->
                "https://www.naukri.com/$slugRole-jobs-in-$slugCity"
            PortalType.INTERNSHALA ->
                if (wantsIntern) "https://internshala.com/internships/$slugRole-internship/"
                else "https://internshala.com/jobs/$slugRole-jobs/"
            PortalType.WELLFOUND ->
                "https://wellfound.com/jobs"
            PortalType.INSTAHYRE ->
                "https://www.instahyre.com/search-jobs/?job_functions=&location=$qCity&search=$qRole"
            PortalType.UNSTOP ->
                if (wantsIntern) "https://unstop.com/internships?searchTerm=$qRole"
                else "https://unstop.com/jobs?searchTerm=$qRole"
            PortalType.INDEED ->
                "https://in.indeed.com/jobs?q=$qRole&l=$qCity"
        }
    }

    private fun buildExtractorJs(portal: PortalType): String {
        return when (portal) {
            PortalType.LINKEDIN -> """
                (function() {
                  const out = [];
                  const seen = new Set();
                  document.querySelectorAll('a[href*="/jobs/view/"]').forEach(a => {
                    const href = a.href ? a.href.split('?')[0] : '';
                    if (!href || seen.has(href)) return;
                    const card = a.closest('li, .job-card-container, .base-card') || a.parentElement;
                    const title = (a.innerText || (card && card.querySelector('h3, .job-card-list__title')?.innerText) || '').replace(/\s+/g, ' ').trim();
                    const company = (card && card.querySelector('.job-card-container__company-name, .base-search-card__subtitle, h4')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const location = (card && card.querySelector('.job-card-container__metadata-item, .job-search-card__location')?.innerText || '').replace(/\s+/g, ' ').trim();
                    if (title && title.length >= 3) {
                      seen.add(href);
                      out.push({ title, company, location, salary: '', url: href });
                    }
                  });
                  return JSON.stringify(out.slice(0, $MAX_JOBS_PER_PORTAL));
                })();
            """.trimIndent()

            PortalType.NAUKRI -> """
                (function() {
                  const out = [];
                  const seen = new Set();
                  document.querySelectorAll('a[href*="job-listings-"]').forEach(a => {
                    const href = a.href ? a.href.split('?')[0] : '';
                    if (!href || seen.has(href)) return;
                    const card = a.closest('article, .srp-jobtuple-wrapper, .cust-job-tuple') || a.parentElement;
                    const title = (a.innerText || a.title || '').replace(/\s+/g, ' ').trim();
                    const company = (card && card.querySelector('.comp-name, a.subTitle')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const location = (card && card.querySelector('.locWdth, .loc-wrap')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const salary = (card && card.querySelector('.sal-wrap, .sal')?.innerText || '').replace(/\s+/g, ' ').trim();
                    if (title && title.length >= 3) {
                      seen.add(href);
                      out.push({ title, company, location, salary, url: href });
                    }
                  });
                  return JSON.stringify(out.slice(0, $MAX_JOBS_PER_PORTAL));
                })();
            """.trimIndent()

            PortalType.INTERNSHALA -> """
                (function() {
                  const out = [];
                  const seen = new Set();
                  document.querySelectorAll('a[href*="/internship/detail/"], a[href*="/job/detail/"]').forEach(a => {
                    const href = a.href ? a.href.split('?')[0] : '';
                    if (!href || seen.has(href)) return;
                    const card = a.closest('.individual_internship, .internship_meta') || a.parentElement;
                    const title = (card && card.querySelector('h3, .job-internship-name')?.innerText || a.innerText || '').replace(/\s+/g, ' ').trim();
                    const company = (card && card.querySelector('.company-name, .company_name')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const location = (card && card.querySelector('.locations, .location_link')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const salary = (card && card.querySelector('.stipend')?.innerText || '').replace(/\s+/g, ' ').trim();
                    if (title && title.length >= 3) {
                      seen.add(href);
                      out.push({ title, company, location, salary, url: href });
                    }
                  });
                  return JSON.stringify(out.slice(0, $MAX_JOBS_PER_PORTAL));
                })();
            """.trimIndent()

            PortalType.INDEED -> """
                (function() {
                  const out = [];
                  const seen = new Set();
                  document.querySelectorAll('a[data-jk], a[href*="jk="]').forEach(a => {
                    const jk = a.getAttribute('data-jk') || (new URLSearchParams((a.href || '').split('?')[1] || '')).get('jk');
                    if (!jk) return;
                    const href = 'https://in.indeed.com/viewjob?jk=' + jk;
                    if (seen.has(href)) return;
                    const card = a.closest('.job_seen_beacon, .cardOutline, li') || a.parentElement;
                    const title = (a.innerText || (card && card.querySelector('h2.jobTitle')?.innerText) || '').replace(/\s+/g, ' ').trim();
                    const company = (card && card.querySelector('[data-testid="company-name"], .companyName')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const location = (card && card.querySelector('[data-testid="text-location"], .companyLocation')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const salary = (card && card.querySelector('[data-testid="attribute_snippet_testid"], .salary-snippet-container')?.innerText || '').replace(/\s+/g, ' ').trim();
                    if (title && title.length >= 3) {
                      seen.add(href);
                      out.push({ title, company, location, salary, url: href });
                    }
                  });
                  return JSON.stringify(out.slice(0, $MAX_JOBS_PER_PORTAL));
                })();
            """.trimIndent()

            PortalType.WELLFOUND -> """
                (function() {
                  const out = [];
                  const seen = new Set();
                  document.querySelectorAll('a[href*="/jobs/"], a[href*="/l/"]').forEach(a => {
                    const href = a.href ? a.href.split('?')[0] : '';
                    if (!href || seen.has(href)) return;
                    if (!/wellfound\.com\/(jobs\/\d+|l\/[A-Za-z0-9_-]+)/.test(href)) return;
                    const card = a.closest('div[data-test], section, li') || a.parentElement;
                    const title = (a.innerText || '').replace(/\s+/g, ' ').trim();
                    const company = (card && card.querySelector('h2, a[href*="/company/"]')?.innerText || '').replace(/\s+/g, ' ').trim();
                    if (title && title.length >= 3) {
                      seen.add(href);
                      out.push({ title, company, location: '', salary: '', url: href });
                    }
                  });
                  return JSON.stringify(out.slice(0, $MAX_JOBS_PER_PORTAL));
                })();
            """.trimIndent()

            PortalType.INSTAHYRE -> """
                (function() {
                  const out = [];
                  const seen = new Set();
                  document.querySelectorAll('a[href*="/job-"]').forEach(a => {
                    const href = a.href ? a.href.split('?')[0] : '';
                    if (!href || seen.has(href)) return;
                    const card = a.closest('.employer-block, .opportunity-card, li') || a.parentElement;
                    const title = (a.innerText || '').replace(/\s+/g, ' ').trim();
                    const company = (card && card.querySelector('.company-name')?.innerText || '').replace(/\s+/g, ' ').trim();
                    const location = (card && card.querySelector('.job-locations')?.innerText || '').replace(/\s+/g, ' ').trim();
                    if (title && title.length >= 3) {
                      seen.add(href);
                      out.push({ title, company, location, salary: '', url: href });
                    }
                  });
                  return JSON.stringify(out.slice(0, $MAX_JOBS_PER_PORTAL));
                })();
            """.trimIndent()

            PortalType.UNSTOP -> """
                (function() {
                  const out = [];
                  const seen = new Set();
                  document.querySelectorAll('a[href*="/internships/"], a[href*="/jobs/"]').forEach(a => {
                    const href = a.href ? a.href.split('?')[0] : '';
                    if (!href || seen.has(href)) return;
                    if (!/unstop\.com\/(internships|jobs)\/[^/?#]+-\d+/.test(href)) return;
                    const title = (a.querySelector('h2, h3, .title')?.innerText || a.innerText || '').replace(/\s+/g, ' ').trim();
                    const company = (a.querySelector('p, .org-name')?.innerText || '').replace(/\s+/g, ' ').trim();
                    if (title && title.length >= 3) {
                      seen.add(href);
                      out.push({ title, company, location: '', salary: '', url: href });
                    }
                  });
                  return JSON.stringify(out.slice(0, $MAX_JOBS_PER_PORTAL));
                })();
            """.trimIndent()
        }
    }

    companion object {
        private const val MAX_JOBS_PER_PORTAL = 15
        private const val PORTAL_TIMEOUT_MS = 10_000L
        private const val PORTAL_POLL_MAX_MS = 8_000L
        private const val JD_TIMEOUT_MS = 8_500L
        private const val MOBILE_CHROME_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }
}
