package com.jobpilot.app.automation

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject

/**
 * Controller exposing safe JS form-field scanning & autofill for [SmartApplyWebView].
 * NEVER auto-clicks Submit — the user always reviews filled fields and taps Submit.
 */
@Stable
class SmartApplyController {
    internal var webView: WebView? = null

    fun loadUrl(url: String) {
        val safeUrl = url.trim().let {
            if (it.startsWith("https://", ignoreCase = true)) it
            else if (it.startsWith("http://", ignoreCase = true)) "https://" + it.removePrefix("http://")
            else "https://$it"
        }
        webView?.loadUrl(safeUrl)
    }

    fun reload() {
        webView?.reload()
    }

    fun goBack(): Boolean {
        val wv = webView ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    /**
     * Scans visible `<input>`, `<textarea>`, and `<select>` fields inside the current page
     * and returns human-readable field keys/labels.
     */
    fun scanFields(onResult: (List<String>) -> Unit) {
        val wv = webView ?: run {
            onResult(emptyList())
            return
        }
        wv.evaluateJavascript(SCAN_FIELDS_JS) { raw ->
            val fields = parseJsStringArray(raw)
            onResult(fields)
        }
    }

    /**
     * Fills matching form fields and dispatches `input` + `change` events (React/Vue/Google Forms friendly).
     * Never triggers form submission or clicks Submit buttons.
     */
    fun autofill(values: Map<String, String>, onDone: (Int) -> Unit) {
        val wv = webView ?: run {
            onDone(0)
            return
        }
        if (values.isEmpty()) {
            onDone(0)
            return
        }
        val jsonPayload = JSONObject(values).toString()
        val script = buildAutofillJs(jsonPayload)
        wv.evaluateJavascript(script) { raw ->
            val count = raw?.trim()?.trim('"')?.toIntOrNull() ?: 0
            onDone(count)
        }
    }

    private fun parseJsStringArray(raw: String?): List<String> {
        if (raw.isNullOrBlank() || raw == "null") return emptyList()
        return runCatching {
            // evaluateJavascript returns a JSON-encoded string when JS returns JSON.stringify(...)
            val decoded = if (raw.startsWith("\"")) JSONObject("{\"v\":$raw}").getString("v") else raw
            val arr = JSONArray(decoded)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun buildAutofillJs(jsonMapLiteral: String): String {
        return """
            (function() {
              const map = $jsonMapLiteral;
              const norm = (s) => (s || '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();
              const entries = Object.entries(map).map(([k, v]) => [norm(k), String(v)]);
              let filled = 0;

              const setNativeValue = (el, val) => {
                const proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
                const desc = Object.getOwnPropertyDescriptor(proto, 'value');
                if (desc && desc.set) desc.set.call(el, val);
                else el.value = val;
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
              };

              const getFieldLabel = (el) => {
                let text = '';
                if (el.id) {
                  const lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                  if (lbl) text += ' ' + lbl.innerText;
                }
                const parentLabel = el.closest('label');
                if (parentLabel) text += ' ' + parentLabel.innerText;
                text += ' ' + (el.getAttribute('aria-label') || '');
                text += ' ' + (el.getAttribute('placeholder') || '');
                text += ' ' + (el.name || '');
                text += ' ' + (el.id || '');
                const formItem = el.closest('[role="listitem"]');
                if (formItem) {
                  const heading = formItem.querySelector('[role="heading"]');
                  if (heading) text += ' ' + heading.innerText;
                }
                return norm(text);
              };

              const els = document.querySelectorAll('input, textarea, select');
              els.forEach((el) => {
                const type = (el.type || '').toLowerCase();
                if (type === 'hidden' || type === 'submit' || type === 'button' || type === 'file' || type === 'password' || el.disabled) {
                  return;
                }
                const label = getFieldLabel(el);
                if (!label) return;
                for (const [k, v] of entries) {
                  if (!k || !v) continue;
                  if (label.includes(k) || k.includes(label)) {
                    if (el.tagName === 'SELECT') {
                      const opts = Array.from(el.options);
                      const match = opts.find(o => norm(o.text).includes(norm(v)) || norm(o.value).includes(norm(v)));
                      if (match) {
                        el.value = match.value;
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        filled++;
                      }
                    } else {
                      setNativeValue(el, v);
                      filled++;
                    }
                    break;
                  }
                }
              });
              return filled;
            })();
        """.trimIndent()
    }

    companion object {
        private val SCAN_FIELDS_JS = """
            (function() {
              const out = [];
              const seen = new Set();
              const els = document.querySelectorAll('input, textarea, select');
              els.forEach((el) => {
                const type = (el.type || '').toLowerCase();
                if (type === 'hidden' || type === 'submit' || type === 'button' || type === 'file' || type === 'password' || el.disabled) {
                  return;
                }
                let label = '';
                if (el.id) {
                  const lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                  if (lbl) label = lbl.innerText;
                }
                if (!label) {
                  const formItem = el.closest('[role="listitem"]');
                  if (formItem) {
                    const heading = formItem.querySelector('[role="heading"]');
                    if (heading) label = heading.innerText;
                  }
                }
                if (!label) label = el.getAttribute('aria-label') || el.getAttribute('placeholder') || el.name || el.id || '';
                const clean = label.replace(/\s+/g, ' ').trim();
                if (clean && !seen.has(clean)) {
                  seen.add(clean);
                  out.push(clean.slice(0, 80));
                }
              });
              return JSON.stringify(out.slice(0, 30));
            })();
        """.trimIndent()
    }
}

@Composable
fun rememberSmartApplyController(): SmartApplyController = remember { SmartApplyController() }

/**
 * In-app HTTPS-only WebView for Smart Apply with progress indicator and manual Submit safeguard.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SmartApplyWebView(
    url: String,
    controller: SmartApplyController,
    modifier: Modifier = Modifier,
    onProgressChange: (Int) -> Unit = {},
    onUrlChange: (String) -> Unit = {},
    showManualSubmitNotice: Boolean = true
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (showManualSubmitNotice) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .background(Color(0xFFFEF3C7), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Smart Apply never auto-submits. Review every filled field and tap Submit yourself.",
                    color = Color(0xFF92400E),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp
                )
            }
        }

        val progressState = remember { androidx.compose.runtime.mutableIntStateOf(0) }
        if (progressState.intValue in 1..99) {
            LinearProgressIndicator(
                progress = { progressState.intValue / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    // Prevent parent bottom sheets/dialogs from intercepting vertical WebView scrolls
                    setOnTouchListener { v, _ ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        false
                    }
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progressState.intValue = newProgress
                            onProgressChange(newProgress)
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val reqUrl = request?.url ?: return false
                            // Enforce HTTPS-only navigation inside Smart Apply WebView
                            return reqUrl.scheme?.equals("https", ignoreCase = true) != true
                        }

                        override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                            if (!pageUrl.isNullOrBlank()) onUrlChange(pageUrl)
                        }

                        override fun onPageFinished(view: WebView?, pageUrl: String?) {
                            if (!pageUrl.isNullOrBlank()) onUrlChange(pageUrl)
                        }
                    }

                    controller.webView = this
                    if (url.isNotBlank()) {
                        controller.loadUrl(url)
                    }
                }
            },
            update = { webView ->
                controller.webView = webView
            },
            onRelease = { webView ->
                if (controller.webView === webView) {
                    controller.webView = null
                }
                webView.destroy()
            }
        )
    }
}
