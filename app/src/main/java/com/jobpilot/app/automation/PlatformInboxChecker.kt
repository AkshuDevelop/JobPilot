package com.jobpilot.app.automation

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.jobpilot.app.data.db.PlatformAlertEntity
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.repo.JobPilotRepository
import com.jobpilot.app.data.security.PortalCookieHelper
import com.jobpilot.app.data.security.PortalSessionStatus
import com.jobpilot.app.data.work.JobNotificationHelper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/**
 * Checks unread message counts and latest snippets on signed-in job portals using a
 * short-lived offscreen headless WebView reusing [PortalCookieHelper] persistent cookies.
 *
 * Unsigned portals are skipped cleanly. Every WebView operation is wrapped in `try/catch`
 * and the WebView is always destroyed in a `finally` block.
 */
object PlatformInboxChecker {

    private data class InboxTarget(
        val portal: PortalType,
        val inboxUrl: String
    )

    internal data class InboxCheckResult(
        val unreadCount: Int,
        val snippet: String
    )

    private val INBOX_TARGETS = listOf(
        InboxTarget(PortalType.INTERNSHALA, "https://internshala.com/chat/"),
        InboxTarget(PortalType.LINKEDIN, "https://www.linkedin.com/messaging/"),
        InboxTarget(PortalType.NAUKRI, "https://www.naukri.com/mnjuser/inbox"),
        InboxTarget(PortalType.WELLFOUND, "https://wellfound.com/jobs/messages"),
        InboxTarget(PortalType.UNSTOP, "https://unstop.com/dashboard"),
        InboxTarget(PortalType.INSTAHYRE, "https://www.instahyre.com/candidate/opportunities/")
    )

    private const val PAGE_TIMEOUT_MS = 12_000L
    private const val HYDRATION_DELAY_MS = 2_200L

    private const val EXTRACT_UNREAD_JS = """
        (function() {
          try {
            var count = 0;
            var badgeSelectors = [
              '[data-test-id*="unread"]',
              '.unread-count',
              '.notification-badge__count',
              '.msg-overlay-bubble-header__unread-count',
              '.badge-unread',
              '.unread_count',
              '[class*="unread"][class*="count"]',
              '[class*="badge"]'
            ];
            for (var i = 0; i < badgeSelectors.length; i++) {
              var els = document.querySelectorAll(badgeSelectors[i]);
              for (var j = 0; j < els.length; j++) {
                var txt = (els[j].innerText || els[j].textContent || '').trim();
                var m = txt.match(/^\d+$/);
                if (m) {
                  var n = parseInt(m[0], 10);
                  if (n > count && n < 1000) count = n;
                }
              }
            }
            var snippet = '';
            var snippetSelectors = [
              '.msg-conversation-listitem__message-snippet',
              '.chat-message-preview',
              '.message-preview',
              '.unread .message-snippet',
              '[class*="unread"] [class*="snippet"]',
              '[class*="message"][class*="preview"]'
            ];
            for (var k = 0; k < snippetSelectors.length; k++) {
              var el = document.querySelector(snippetSelectors[k]);
              if (el) {
                var s = (el.innerText || el.textContent || '').replace(/\s+/g, ' ').trim();
                if (s.length > 0) {
                  snippet = s.slice(0, 180);
                  break;
                }
              }
            }
            var titleText = (document.title || '');
            var titleMatch = titleText.match(/^\((\d+)\)/);
            if (titleMatch) {
              var tn = parseInt(titleMatch[1], 10);
              if (tn > count) count = tn;
            }
            return JSON.stringify({ unreadCount: count, snippet: snippet });
          } catch (e) {
            return JSON.stringify({ unreadCount: 0, snippet: '' });
          }
        })();
    """

    /**
     * Checks all signed-in portals for unread inbox messages, persists new alerts, and posts
     * a grouped notification via [JobNotificationHelper.notifyPlatformMessages] when new
     * unread messages are found.
     */
    suspend fun checkSignedInInboxes(
        context: Context,
        repository: JobPilotRepository
    ): List<PlatformAlertEntity> {
        val signedInTargets = INBOX_TARGETS.filter { target ->
            runCatching {
                PortalCookieHelper.checkPortalSession(target.portal) == PortalSessionStatus.SIGNED_IN
            }.getOrDefault(false)
        }
        if (signedInTargets.isEmpty()) return emptyList()

        val newAlerts = mutableListOf<PlatformAlertEntity>()
        val now = System.currentTimeMillis()

        for (target in signedInTargets) {
            val result = runCatching {
                inspectPortalInbox(context, target.inboxUrl)
            }.getOrNull() ?: continue

            if (result.unreadCount <= 0) continue

            val externalId = "webview-${target.portal.name}-${result.unreadCount}-${result.snippet.hashCode()}"
            val alert = PlatformAlertEntity(
                externalId = externalId,
                platform = target.portal.label,
                source = "WEBVIEW",
                sender = target.portal.label,
                subject = "${result.unreadCount} unread message(s)",
                snippet = result.snippet.ifBlank { "Open ${target.portal.label} to view new messages." },
                unreadCount = result.unreadCount,
                isSpam = false,
                isRead = false,
                receivedAt = now
            )
            if (repository.insertPlatformAlertIfNew(alert)) {
                newAlerts.add(alert)
            }
        }

        if (newAlerts.isNotEmpty()) {
            JobNotificationHelper.ensureReplyChannel(context)
            JobNotificationHelper.notifyPlatformMessages(context, newAlerts)
        }
        return newAlerts
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun inspectPortalInbox(
        context: Context,
        url: String
    ): InboxCheckResult? = withContext(Dispatchers.Main) {
        var webView: WebView? = null
        try {
            val wv = WebView(context.applicationContext)
            webView = wv

            val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull()
            cookieManager?.setAcceptCookie(true)
            runCatching { cookieManager?.setAcceptThirdPartyCookies(wv, true) }

            wv.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = false
                loadsImagesAutomatically = false
                blockNetworkImage = true
                cacheMode = WebSettings.LOAD_DEFAULT
                setSupportMultipleWindows(false)
            }

            val loaded = CompletableDeferred<Boolean>()
            wv.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                    if (!loaded.isCompleted) loaded.complete(true)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true && !loaded.isCompleted) {
                        loaded.complete(false)
                    }
                }
            }

            runCatching { wv.loadUrl(url) }.onFailure { return@withContext null }

            val ok = withTimeoutOrNull(PAGE_TIMEOUT_MS) { loaded.await() } ?: false
            if (!ok) return@withContext null

            delay(HYDRATION_DELAY_MS)

            val evalResult = CompletableDeferred<String>()
            runCatching {
                wv.evaluateJavascript(EXTRACT_UNREAD_JS) { raw ->
                    if (!evalResult.isCompleted) evalResult.complete(raw.orEmpty())
                }
            }.onFailure {
                return@withContext null
            }

            val rawJson = withTimeoutOrNull(4_000L) { evalResult.await() }.orEmpty()
            parseUnreadJson(rawJson)
        } catch (_: Throwable) {
            null
        } finally {
            webView?.let { wv ->
                try { wv.stopLoading() } catch (_: Throwable) {}
                try { wv.loadUrl("about:blank") } catch (_: Throwable) {}
                try { wv.clearHistory() } catch (_: Throwable) {}
                try { wv.removeAllViews() } catch (_: Throwable) {}
                try { wv.destroy() } catch (_: Throwable) {}
            }
        }
    }

    internal fun parseUnreadJson(rawEvaluateResult: String): InboxCheckResult? {
        if (rawEvaluateResult.isBlank() || rawEvaluateResult == "null") return null
        val unquoted = if (rawEvaluateResult.startsWith("\"") && rawEvaluateResult.endsWith("\"")) {
            runCatching {
                org.json.JSONTokener(rawEvaluateResult).nextValue()?.toString().orEmpty()
            }.getOrDefault(rawEvaluateResult)
        } else {
            rawEvaluateResult
        }
        return runCatching {
            val obj = JSONObject(unquoted)
            InboxCheckResult(
                unreadCount = obj.optInt("unreadCount", 0).coerceAtLeast(0),
                snippet = obj.optString("snippet", "").trim()
            )
        }.getOrNull()
    }
}
