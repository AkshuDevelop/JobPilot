package com.jobpilot.app.automation

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.FileProvider
import java.io.File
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
import com.jobpilot.app.data.db.JobEntity
import com.jobpilot.app.data.model.ApplicantProfile
import com.jobpilot.app.data.model.ResumeProfileData
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume

/**
 * Pure Kotlin helpers for Smart Apply modal visibility, Submit detection, and title cleanup.
 */
object SmartApplyModalHelper {

    /**
     * Deduplicates repeated job title phrases such as "AI Engineer Intern AI Engineer Intern".
     */
    fun dedupeJobTitle(title: String): String {
        val collapsed = title.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isBlank()) return ""
        val words = collapsed.split(" ")
        val n = words.size
        // Detect exact repeated half (e.g. "AI Engineer Intern AI Engineer Intern")
        if (n >= 2 && n % 2 == 0) {
            val half = n / 2
            val firstHalf = words.subList(0, half).joinToString(" ")
            val secondHalf = words.subList(half, n).joinToString(" ")
            if (firstHalf.equals(secondHalf, ignoreCase = true)) {
                return firstHalf
            }
        }
        // Detect trailing repeated 2–4 word suffix
        for (len in 4 downTo 2) {
            if (n >= len * 2) {
                val tail = words.subList(n - len, n).joinToString(" ")
                val before = words.subList(0, n - len).joinToString(" ")
                if (before.contains(tail, ignoreCase = true)) {
                    return before.trim()
                }
            }
        }
        return collapsed
    }

    /**
     * JS helper that makes transparent/clipped SPA modals (LinkedIn Easy Apply, Wellfound,
     * Internshala, Greenhouse, etc.) opaque, scrollable, elevated in z-index, and scrolls
     * any visible Submit / Next button cleanly into center view with a crisp outline.
     */
    fun buildModalVisibilityJs(): String = """
        (function() {
          const selectors = '[role="dialog"], .artdeco-modal, .jobs-easy-apply-modal, [aria-modal="true"]';
          const applyFix = () => {
            const modals = Array.from(document.querySelectorAll(selectors)).filter(m => {
              const r = m.getBoundingClientRect();
              return r.width > 80 && r.height > 80;
            });
            let scrolled = false;
            modals.forEach(m => {
              const cs = window.getComputedStyle(m);
              const bg = cs.backgroundColor || '';
              if (!bg || bg === 'transparent' || bg === 'rgba(0, 0, 0, 0)') {
                m.style.setProperty('background-color', '#FFFFFF', 'important');
              }
              m.style.setProperty('opacity', '1', 'important');
              m.style.setProperty('z-index', '9999', 'important');
              m.style.setProperty('overflow-y', 'auto', 'important');
              m.style.setProperty('max-height', '100dvh', 'important');
              const bodies = m.querySelectorAll('.artdeco-modal__content, .jobs-easy-apply-modal__content, [data-test-modal-container]');
              bodies.forEach(b => {
                b.style.setProperty('overflow-y', 'auto', 'important');
                b.style.setProperty('max-height', '78vh', 'important');
              });
            });
            const root = modals.length ? modals[modals.length - 1] : document;
            const btnPattern = /\b(submit application|submit|next|review|continue)\b/i;
            const buttons = Array.from(root.querySelectorAll('button, input[type="submit"], [role="button"]'));
            for (const b of buttons) {
              const r = b.getBoundingClientRect();
              const txt = (b.innerText || b.value || b.getAttribute('aria-label') || '').trim();
              if (r.width > 20 && r.height > 20 && btnPattern.test(txt)) {
                if (!scrolled) {
                  b.scrollIntoView({ behavior: 'smooth', block: 'center' });
                  b.style.setProperty('outline', '2px solid #15803D', 'important');
                  b.style.setProperty('outline-offset', '2px', 'important');
                  scrolled = true;
                }
              }
            }
            return scrolled || modals.length > 0;
          };
          if (!window.__jpModalObsInstalled && document.body && typeof MutationObserver !== 'undefined') {
            window.__jpModalObsInstalled = true;
            const obs = new MutationObserver(() => {
              if (document.querySelector(selectors)) {
                try { applyFix(); } catch (_) {}
              }
            });
            obs.observe(document.body, { childList: true, subtree: true });
          }
          return applyFix();
        })();
    """.trimIndent()

    /**
     * Validates a popup (`target="_blank"` / `window.open`) URL before forwarding it into
     * the parent WebView. Allows only `http` / `https` URLs to prevent custom-scheme crashes.
     */
    /**
     * Pure Kotlin JS helper injecting a PDF directly into `<input type="file">` via
     * `Uint8Array` + `File` + `DataTransfer`, dispatching `input` and `change` events.
     */
    private fun jsQuote(raw: String): String =
        "\"" + raw
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r") + "\""

    fun buildDataTransferUploadJs(
        base64Pdf: String,
        fileName: String,
        jpIdx: Int = -1
    ): String {
        val safeName = jsQuote(fileName.ifBlank { "resume.pdf" })
        val safeB64 = jsQuote(base64Pdf)
        val selector = if (jpIdx >= 0) {
            "document.querySelector('[data-jp-idx=\"$jpIdx\"]')"
        } else {
            "document.querySelector('input[type=\"file\"]')"
        }
        return """
            (function() {
              try {
                const input = $selector || document.querySelector('input[type="file"]');
                if (!input) return false;
                const b64 = $safeB64;
                const bin = atob(b64);
                const bytes = new Uint8Array(bin.length);
                for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
                const file = new File([bytes], $safeName, { type: 'application/pdf' });
                const dt = new DataTransfer();
                dt.items.add(file);
                input.files = dt.files;
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
                return input.files && input.files.length > 0;
              } catch (_) {
                return false;
              }
            })();
        """.trimIndent()
    }

    fun sanitizePopupUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        return if (
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            null
        }
    }

    /**
     * JS helper returning true ONLY when an actual Submit / Submit application button is
     * rendered and visible (non-zero bounding rect), never relying on hidden DOM presence.
     */
    fun buildVisibleSubmitCheckJs(): String = """
        (function() {
          const pattern = /\b(submit application|submit|send application|apply now)\b/i;
          const btns = document.querySelectorAll('button, input[type="submit"], [role="button"]');
          for (const b of btns) {
            if (b.disabled) continue;
            const cs = window.getComputedStyle(b);
            if (cs.display === 'none' || cs.visibility === 'hidden' || cs.opacity === '0') continue;
            const r = b.getBoundingClientRect();
            const txt = (b.innerText || b.value || b.getAttribute('aria-label') || '').trim();
            if (r.width >= 24 && r.height >= 20 && pattern.test(txt)) {
              return true;
            }
          }
          return false;
        })();
    """.trimIndent()
}

/**
 * Pure Kotlin helper that builds a rich, synonym-dense field map from [ApplicantProfile]
 * and [ResumeProfileData] for Smart Apply autofill. Never outputs placeholder `"Your Name"`.
 */
object SmartApplyAutofillHelper {

    fun buildRichFieldMap(
        profile: ApplicantProfile,
        resume: ResumeProfileData?,
        job: JobEntity?
    ): Map<String, String> {
        val map = linkedMapOf<String, String>()

        fun putAll(value: String, vararg keys: String) {
            val clean = value.trim()
            if (clean.isBlank() || clean.equals("Your Name", ignoreCase = true)) return
            keys.forEach { key -> map[key] = clean }
        }

        val fullName = EmailDraftBuilder.resolveRealName(
            resume = resume,
            fallbackName = "",
            fallbackEmail = profile.email.ifBlank { resume?.email.orEmpty() },
            applicantProfile = profile
        ).takeUnless { it == "Candidate" }.orEmpty()

        val nameParts = fullName.split(Regex("\\s+")).filter { it.isNotBlank() }
        val firstName = profile.firstName.trim().ifBlank { nameParts.firstOrNull().orEmpty() }
        val lastName = profile.lastName.trim().ifBlank {
            if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else ""
        }

        val email = profile.email.trim().ifBlank { resume?.email.orEmpty().trim() }
        val phone = profile.phone.trim().ifBlank { resume?.phone.orEmpty().trim() }
        val location = profile.currentLocation.trim().ifBlank { resume?.location.orEmpty().trim() }
        val linkedIn = profile.linkedInUrl.trim().ifBlank { resume?.linkedIn.orEmpty().trim() }
        val github = profile.githubUrl.trim().ifBlank { resume?.github.orEmpty().trim() }
        val portfolio = profile.portfolioUrl.trim().ifBlank { resume?.portfolio.orEmpty().trim() }

        val firstEdu = resume?.education?.firstOrNull()
        val college = profile.college.trim().ifBlank { firstEdu?.institution.orEmpty().trim() }
        val degree = profile.degree.trim().ifBlank { firstEdu?.degree.orEmpty().trim() }
        val branch = profile.branch.trim()
        val gradYear = profile.graduationYear.trim().ifBlank { firstEdu?.dateRange.orEmpty().trim() }
        val cgpa = profile.cgpa.trim().ifBlank { firstEdu?.gpa.orEmpty().trim() }

        val skills = profile.skillsSummary.trim().ifBlank {
            resume?.skills.orEmpty().joinToString(", ") { it.skills }.trim()
        }

        val bioPitch = profile.bioPitch.trim().ifBlank {
            resume?.summary.orEmpty().trim()
        }.ifBlank {
            if (job != null && skills.isNotBlank()) {
                "Building software with $skills and excited to contribute to ${job.title} at ${job.company.ifBlank { "your team" }}."
            } else {
                ""
            }
        }

        putAll(fullName, "full name", "fullname", "name", "candidate name", "applicant name", "legal name")
        putAll(firstName, "first name", "firstname", "given name", "fname")
        putAll(lastName, "last name", "lastname", "surname", "family name", "lname")
        putAll(email, "email", "email address", "e mail", "mail", "contact email")
        putAll(phone, "phone", "phone number", "mobile", "mobile number", "contact number", "whatsapp", "tel")
        putAll(location, "location", "city", "current location", "current city", "address", "residing")

        putAll(linkedIn, "linkedin", "linkedin url", "linkedin profile", "linked in")
        putAll(github, "github", "github url", "github profile", "git hub", "code profile")
        putAll(portfolio, "portfolio", "website", "personal website", "portfolio url", "blog", "personal link")

        putAll(college, "college", "college name", "university", "institute", "institution", "school name", "alma mater")
        putAll(degree, "degree", "qualification", "education", "course", "program")
        putAll(branch, "branch", "major", "specialization", "stream", "department", "field of study")
        putAll(gradYear, "graduation year", "grad year", "year of passing", "passing year", "batch", "expected graduation")
        putAll(cgpa, "cgpa", "gpa", "college gpa", "cumulative gpa", "current cgpa", "aggregate", "score")

        putAll(profile.twelfthSchool, "12th school", "hsc school", "class xii school", "high school", "senior secondary school")
        putAll(profile.twelfthPercentage, "12th percentage", "12th marks", "12th", "hsc", "class xii", "class 12", "intermediate", "higher secondary")
        putAll(profile.tenthSchool, "10th school", "ssc school", "class x school", "secondary school")
        putAll(profile.tenthPercentage, "10th percentage", "10th marks", "10th", "ssc", "class x", "class 10", "matriculation")

        putAll(profile.currentRole, "current role", "current title", "headline", "designation", "occupation", "job title")
        putAll(profile.yearsExperience, "years of experience", "experience", "total experience", "yoe", "work experience")
        putAll(profile.availability, "availability", "notice period", "when can you join", "start date", "joining")
        putAll(profile.willingToRelocate, "relocate", "willing to relocate", "relocation", "open to relocate")
        putAll(profile.workAuthorization, "work authorization", "authorized to work", "citizen", "citizenship", "visa", "sponsorship")
        putAll(profile.expectedCtcOrStipend, "expected ctc", "expected stipend", "expected salary", "compensation", "ctc", "stipend", "salary expectation")
        putAll(skills, "skills", "technical skills", "tech stack", "programming languages", "key skills")
        putAll(bioPitch, "bio", "about", "about you", "summary", "pitch", "cover letter", "why should we hire", "tell us about yourself", "why do you want")

        return map
    }
}

/**
 * Compact execution diff returned by [SmartApplyController.executeBatchedPlan].
 */
data class BatchExecutionDiff(
    val filled: Int = 0,
    val selected: Int = 0,
    val checked: Int = 0,
    val clicked: Int = 0,
    val uploaded: Int = 0,
    val missed: Int = 0
) {
    val totalSucceeded: Int
        get() = filled + selected + checked + clicked + uploaded

    /**
     * Returns a crisp 3-5 line diff summarizing the executed batch.
     */
    fun toSummary(): String = buildString {
        appendLine("Applied: $totalSucceeded | Missed: $missed")
        appendLine("Inputs: filled=$filled, selected=$selected, checked=$checked")
        append("Actions: uploaded=$uploaded, clicked=$clicked")
        if (missed > 0) {
            appendLine()
            append("Status: partial ($missed target not found)")
        }
    }
}

/**
 * Full Chromium WebView teardown sequence safe against detached or already-destroyed views.
 */
fun disposeWebView(wv: WebView?) {
    if (wv == null) return
    try {
        runCatching { wv.stopLoading() }
        runCatching { wv.loadUrl("about:blank") }
        runCatching { wv.clearHistory() }
        runCatching { wv.removeAllViews() }
        runCatching { wv.destroy() }
    } catch (_: Throwable) {
        // Safe teardown guard for Chromium lifecycle edge cases.
    }
}

/**
 * Controller exposing safe JS form-field scanning & autofill for [SmartApplyWebView].
 * Walks both `document` and open `shadowRoot`s, supports React/Next.js/Vue/Google Forms,
 * `<select>`, `contenteditable`, and radio buttons (Yes/No questions).
 * NEVER auto-clicks Submit — the user always reviews filled fields and taps Submit.
 */
@Stable
class SmartApplyController {
    internal var webView: WebView? = null
    @Volatile
    internal var activePdfFile: File? = null

    fun loadUrl(url: String) {
        val safeUrl = url.trim().let {
            if (it.startsWith("https://", ignoreCase = true)) it
            else if (it.startsWith("http://", ignoreCase = true)) "https://" + it.removePrefix("http://")
            else "https://$it"
        }
        runCatching { webView?.loadUrl(safeUrl) }
    }

    fun reload() {
        runCatching { webView?.reload() }
    }

    fun goBack(): Boolean {
        val wv = webView ?: return false
        return runCatching {
            if (wv.canGoBack()) {
                wv.goBack()
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun safeEvalJs(wv: WebView, script: String, onResult: (String?) -> Unit) {
        try {
            wv.evaluateJavascript(script) { raw ->
                onResult(raw)
            }
        } catch (_: Throwable) {
            onResult(null)
        }
    }

    /**
     * Fixes transparent/clipped SPA modals (LinkedIn Easy Apply, Wellfound, Internshala, etc.)
     * and smoothly scrolls the visible Submit/Next button into center view.
     */
    fun ensureModalVisibleAndScrollSubmit(onDone: (Boolean) -> Unit = {}) {
        val wv = webView ?: run {
            onDone(false)
            return
        }
        safeEvalJs(wv, SmartApplyModalHelper.buildModalVisibilityJs()) { raw ->
            onDone(raw?.trim()?.equals("true", ignoreCase = true) == true)
        }
    }

    /**
     * Checks via `getBoundingClientRect()` whether a real Submit button is currently visible.
     */
    fun hasVisibleSubmitButton(onResult: (Boolean) -> Unit) {
        val wv = webView ?: run {
            onResult(false)
            return
        }
        safeEvalJs(wv, SmartApplyModalHelper.buildVisibleSubmitCheckJs()) { raw ->
            onResult(raw?.trim()?.equals("true", ignoreCase = true) == true)
        }
    }

    /**
     * Scans visible `<input>`, `<textarea>`, `<select>`, `contenteditable`, and radio fields
     * across both light DOM and open shadow DOMs.
     */
    fun scanFields(onResult: (List<String>) -> Unit) {
        val wv = webView ?: run {
            onResult(emptyList())
            return
        }
        safeEvalJs(wv, SCAN_FIELDS_JS) { raw ->
            val fields = parseJsStringArray(raw)
            onResult(fields)
        }
    }

    /**
     * Scans visible controls and returns compact JSON array `[{id, label, type, options}]`
     * for AI field mapping across Google Forms, Internshala, Wellfound, Greenhouse, Lever, Ashby, LinkedIn, etc.
     */
    fun scanStructuredFields(onResult: (String) -> Unit) {
        val wv = webView ?: run {
            onResult("[]")
            return
        }
        safeEvalJs(wv, SCAN_STRUCTURED_FIELDS_JS) { raw ->
            val decoded = if (raw != null && raw.startsWith("\"")) {
                runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("[]")
            } else {
                raw ?: "[]"
            }
            onResult(if (decoded == "null") "[]" else decoded)
        }
    }

    /**
     * Captures a compact interactive DOM snapshot (`{url, title, pageHash, hasVisibleNextOrApply,
     * hasLoginOrCaptcha, hasVisibleFinalSubmit, validationErrors, visibleTextSnippet,
     * formHtmlSummary, interactiveElements}`) and assigns stable `data-jp-idx` attributes so
     * [SmartApplyAgent] can understand the full page and click/fill/select accurately.
     */
    suspend fun capturePageSnapshot(): String {
        val wv = webView ?: return """{"url":"","title":"","pageHash":"","hasVisibleNextOrApply":false,"hasLoginOrCaptcha":false,"hasVisibleFinalSubmit":false,"validationErrors":[],"visibleTextSnippet":"","formHtmlSummary":"","interactiveElements":[]}"""
        return suspendCancellableCoroutine { cont ->
            safeEvalJs(wv, CAPTURE_SNAPSHOT_JS) { raw ->
                val decoded = if (raw != null && raw.startsWith("\"")) {
                    runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("{}")
                } else {
                    raw ?: "{}"
                }
                if (cont.isActive) cont.resume(if (decoded == "null") "{}" else decoded)
            }
        }
    }

    /**
     * Code-Mode Compact Indexed DOM Map: strips `<script>`, `<style>`, `<svg>`, base64 blobs,
     * and hidden nodes, returning ONLY a compact numbered array of visible interactive controls
     * (`id, tag, role, label, type, val, req, opts`) plus `url`, `pageHash`, `validationErrors`,
     * `hasLoginOrCaptcha`, `hasVisibleFinalSubmit`, and `hasVisibleNextOrApply` — well under 4,000 chars.
     */
    suspend fun captureCompactDomMap(): String {
        val wv = webView ?: return ""
        return suspendCancellableCoroutine { cont ->
            safeEvalJs(wv, CAPTURE_COMPACT_DOM_JS) { raw ->
                val decoded = if (raw != null && raw.startsWith("\"")) {
                    runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
                } else {
                    raw.orEmpty()
                }
                if (cont.isActive) {
                    cont.resume(if (decoded == "null") "" else decoded.trim())
                }
            }
        }
    }

    /**
     * Actively waits after clicking a button (`Apply`, `Easy Apply`, `Next`, `Continue`, `Review`)
     * until the URL, visible DOM/modal, or inline validation errors change (or [timeoutMs] expires).
     */
    suspend fun waitForPageChange(
        previousHash: String,
        previousUrl: String,
        timeoutMs: Long = 7500L,
        previousValidationErrors: List<String> = emptyList()
    ): Boolean {
        val started = System.currentTimeMillis()
        // Initial short yield so JS click handlers can fire & start navigation/modal animation.
        delay(550L)
        while (System.currentTimeMillis() - started < timeoutMs) {
            val snap = captureCompactDomMap().ifBlank { capturePageSnapshot() }
            val obj = runCatching { JSONObject(snap) }.getOrNull()
            val curHash = obj?.optString("pageHash", "").orEmpty()
            val curUrl = obj?.optString("url", "").orEmpty()
            val curErrors = obj?.optJSONArray("validationErrors")?.let { arr ->
                List(arr.length()) { i -> arr.optString(i).trim() }.filter { it.isNotBlank() }
            }.orEmpty()
            if ((curUrl.isNotBlank() && curUrl != previousUrl) ||
                (curHash.isNotBlank() && curHash != previousHash) ||
                (curErrors.isNotEmpty() && curErrors != previousValidationErrors)
            ) {
                delay(450L)
                return true
            }
            delay(450L)
        }
        return false
    }

    /**
     * Executes a batch of [AgentAction] items (`fill`, `select_option`, `check`, `attach_pdf`, `click`)
     * sequentially inside the WebView with React/Vue/Angular native setters, `input`/`change`/`blur`
     * events, and same-origin `iframe`/`shadowRoot` traversal.
     */
    suspend fun executeBatchedPlan(actions: List<AgentAction>): BatchExecutionDiff {
        var filled = 0
        var selected = 0
        var checked = 0
        var clicked = 0
        var uploaded = 0
        var missed = 0
        for (action in actions) {
            val type = when (action.type.lowercase().trim()) {
                "type" -> "fill"
                "upload_resume", "attach_resume" -> "attach_pdf"
                "checkbox", "toggle" -> "check"
                else -> action.type.lowercase().trim()
            }
            val ok = executeAgentAction(action.copy(type = type))
            if (!ok) {
                missed++
                continue
            }
            when (type) {
                "fill" -> filled++
                "select_option" -> {
                    selected++
                    delay(200L)
                }
                "check" -> checked++
                "attach_pdf" -> uploaded++
                "click" -> clicked++
                else -> missed++
            }
        }
        return BatchExecutionDiff(
            filled = filled,
            selected = selected,
            checked = checked,
            clicked = clicked,
            uploaded = uploaded,
            missed = missed
        )
    }

    /**
     * Executes a single [AgentAction] (`click`, `fill`, `select_option`, `check`, `attach_pdf`) against
     * the element marked with `data-jp-idx` across light DOM, open `shadowRoot`s, and same-origin `iframe`s.
     */
    suspend fun executeAgentAction(action: AgentAction): Boolean {
        val wv = webView ?: return false
        val type = when (action.type.lowercase().trim()) {
            "type" -> "fill"
            "upload_resume", "attach_resume" -> "attach_pdf"
            "checkbox", "toggle" -> "check"
            else -> action.type.lowercase().trim()
        }
        val escapedVal = JSONObject.quote(action.value)

        return when (type) {
            "attach_pdf" -> {
                val pdf = activePdfFile
                if (pdf != null && pdf.exists() && pdf.length() > 0L) {
                    val uploaded = suspendCancellableCoroutine { cont ->
                        uploadResumeViaDataTransfer(pdf, action.idx) { ok ->
                            if (cont.isActive) cont.resume(ok)
                        }
                    }
                    if (uploaded) return true
                }
                val script = """
                    (function() {
                      $FIND_BY_JP_IDX_JS
                      const el = findByJpIdx(document, "${action.idx}");
                      if (!el) return false;
                      el.scrollIntoView({ behavior: 'instant', block: 'center' });
                      el.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true }));
                      el.dispatchEvent(new MouseEvent('mousedown', { bubbles: true }));
                      el.dispatchEvent(new MouseEvent('mouseup', { bubbles: true }));
                      el.dispatchEvent(new MouseEvent('click', { bubbles: true }));
                      if (typeof el.click === 'function') el.click();
                      return true;
                    })();
                """.trimIndent()
                evalBoolJs(wv, script)
            }

            "click" -> {
                val script = """
                    (function() {
                      $FIND_BY_JP_IDX_JS
                      const el = findByJpIdx(document, "${action.idx}");
                      if (!el) return false;
                      el.scrollIntoView({ behavior: 'instant', block: 'center' });
                      el.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true }));
                      el.dispatchEvent(new MouseEvent('mousedown', { bubbles: true }));
                      el.dispatchEvent(new MouseEvent('mouseup', { bubbles: true }));
                      el.dispatchEvent(new MouseEvent('click', { bubbles: true }));
                      if (typeof el.click === 'function') el.click();
                      return true;
                    })();
                """.trimIndent()
                evalBoolJs(wv, script)
            }

            "fill" -> {
                val script = """
                    (function() {
                      $FIND_BY_JP_IDX_JS
                      const el = findByJpIdx(document, "${action.idx}");
                      if (!el) return false;
                      const win = (el.ownerDocument && el.ownerDocument.defaultView) || window;
                      const val = $escapedVal;
                      el.scrollIntoView({ behavior: 'instant', block: 'center' });
                      el.focus();
                      if (el.getAttribute && el.getAttribute('contenteditable') === 'true') {
                        el.innerText = val;
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        el.dispatchEvent(new Event('blur', { bubbles: true }));
                        return true;
                      }
                      const lastVal = el.value;
                      const proto = el.tagName === 'TEXTAREA' ? win.HTMLTextAreaElement.prototype : win.HTMLInputElement.prototype;
                      const desc = Object.getOwnPropertyDescriptor(proto, 'value');
                      if (desc && desc.set) desc.set.call(el, val);
                      else el.value = val;
                      if (el._valueTracker) el._valueTracker.setValue(lastVal);
                      el.dispatchEvent(new Event('input', { bubbles: true }));
                      el.dispatchEvent(new Event('change', { bubbles: true }));
                      el.dispatchEvent(new Event('blur', { bubbles: true }));
                      return true;
                    })();
                """.trimIndent()
                evalBoolJs(wv, script)
            }

            "check" -> {
                val script = """
                    (function() {
                      $FIND_BY_JP_IDX_JS
                      const el = findByJpIdx(document, "${action.idx}");
                      if (!el) return false;
                      const win = (el.ownerDocument && el.ownerDocument.defaultView) || window;
                      const raw = String($escapedVal || '').trim().toLowerCase();
                      const wantChecked = !(raw === 'false' || raw === '0' || raw === 'uncheck' || raw === 'no');
                      el.scrollIntoView({ behavior: 'instant', block: 'center' });
                      if (el.tagName === 'INPUT' && (el.type === 'checkbox' || el.type === 'radio')) {
                        if (Boolean(el.checked) !== wantChecked) {
                          if (typeof el.click === 'function') el.click();
                          if (Boolean(el.checked) !== wantChecked) {
                            const desc = Object.getOwnPropertyDescriptor(win.HTMLInputElement.prototype, 'checked');
                            if (desc && desc.set) desc.set.call(el, wantChecked);
                            else el.checked = wantChecked;
                          }
                        }
                      } else if (el.getAttribute && (el.getAttribute('role') === 'checkbox' || el.getAttribute('role') === 'radio')) {
                        const isChecked = el.getAttribute('aria-checked') === 'true';
                        if (isChecked !== wantChecked) el.click();
                      } else if (typeof el.click === 'function') {
                        el.click();
                      }
                      el.dispatchEvent(new Event('input', { bubbles: true }));
                      el.dispatchEvent(new Event('change', { bubbles: true }));
                      el.dispatchEvent(new Event('blur', { bubbles: true }));
                      return true;
                    })();
                """.trimIndent()
                evalBoolJs(wv, script)
            }

            "select_option" -> {
                val nativeOrOpen = """
                    (function() {
                      $FIND_BY_JP_IDX_JS
                      const el = findByJpIdx(document, "${action.idx}");
                      if (!el) return 'miss';
                      const win = (el.ownerDocument && el.ownerDocument.defaultView) || window;
                      const norm = (s) => (s || '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();
                      const target = norm($escapedVal);
                      el.scrollIntoView({ behavior: 'instant', block: 'center' });
                      if (el.tagName === 'SELECT') {
                        const opts = Array.from(el.options || []);
                        const match = opts.find(o => norm(o.text) === target || norm(o.value) === target) ||
                                      opts.find(o => norm(o.text).includes(target) || norm(o.value).includes(target));
                        if (!match) return 'miss';
                        const desc = Object.getOwnPropertyDescriptor(win.HTMLSelectElement.prototype, 'value');
                        if (desc && desc.set) desc.set.call(el, match.value);
                        else el.value = match.value;
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        el.dispatchEvent(new Event('blur', { bubbles: true }));
                        return 'done';
                      }
                      el.click();
                      return 'opened';
                    })();
                """.trimIndent()
                val outcome = evalStringJs(wv, nativeOrOpen)
                if (outcome == "done") return true
                if (outcome == "opened") {
                    delay(350L)
                    val pickOptionJs = """
                        (function() {
                          const collectOpts = (root, out) => {
                            if (!root || !root.querySelectorAll) return;
                            root.querySelectorAll('[role="option"], [role="listbox"] li, li[data-value]').forEach(o => out.push(o));
                            root.querySelectorAll('*').forEach(node => {
                              if (node.shadowRoot) collectOpts(node.shadowRoot, out);
                            });
                            root.querySelectorAll('iframe').forEach(fr => {
                              try {
                                if (fr.contentDocument) collectOpts(fr.contentDocument, out);
                              } catch (_) {}
                            });
                          };
                          const norm = (s) => (s || '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();
                          const target = norm($escapedVal);
                          const opts = [];
                          collectOpts(document, opts);
                          const match = opts.find(o => norm(o.innerText || o.textContent) === target) ||
                                        opts.find(o => norm(o.innerText || o.textContent).includes(target));
                          if (!match) return false;
                          match.click();
                          return true;
                        })();
                    """.trimIndent()
                    return evalBoolJs(wv, pickOptionJs)
                }
                false
            }

            else -> false
        }
    }

    internal suspend fun evaluateJsRaw(script: String): String? {
        val wv = webView ?: return null
        return suspendCancellableCoroutine { cont ->
            safeEvalJs(wv, script) { raw ->
                val decoded = if (raw != null && raw.startsWith("\"")) {
                    runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault(raw)
                } else {
                    raw
                }
                if (cont.isActive) cont.resume(if (decoded == "null") null else decoded)
            }
        }
    }

    internal fun currentPageUrl(): String = runCatching { webView?.url.orEmpty() }.getOrDefault("")

    private suspend fun evalBoolJs(wv: WebView, script: String): Boolean =
        suspendCancellableCoroutine { cont ->
            safeEvalJs(wv, script) { raw ->
                if (cont.isActive) cont.resume(raw?.trim()?.equals("true", ignoreCase = true) == true)
            }
        }

    private suspend fun evalStringJs(wv: WebView, script: String): String =
        suspendCancellableCoroutine { cont ->
            safeEvalJs(wv, script) { raw ->
                val clean = raw?.trim()?.trim('"').orEmpty()
                if (cont.isActive) cont.resume(clean)
            }
        }

    /**
     * Directly attaches a tailored PDF file into `<input type="file">` via JS `DataTransfer`
     * (no Android picker crash across Internshala, Wellfound, Instahyre, Greenhouse, Lever, Ashby, Workday).
     */
    fun uploadResumeViaDataTransfer(
        pdfFile: File,
        jpIdx: Int = -1,
        onResult: (Boolean) -> Unit
    ) {
        val wv = webView ?: run {
            onResult(false)
            return
        }
        if (!pdfFile.exists() || pdfFile.length() == 0L) {
            onResult(false)
            return
        }
        val b64 = runCatching {
            android.util.Base64.encodeToString(pdfFile.readBytes(), android.util.Base64.NO_WRAP)
        }.getOrNull() ?: run {
            onResult(false)
            return
        }
        val script = SmartApplyModalHelper.buildDataTransferUploadJs(b64, pdfFile.name, jpIdx)
        safeEvalJs(wv, script) { raw ->
            onResult(raw?.trim()?.equals("true", ignoreCase = true) == true)
        }
    }

    /**
     * Clicks a non-submit multi-step button (`Next`, `Continue`, `Save & Continue`).
     * Strictly refuses to click final `Submit`, `Apply Now`, or `Send Application` buttons.
     */
    fun clickNextStep(onResult: (Boolean) -> Unit) {
        val wv = webView ?: run {
            onResult(false)
            return
        }
        safeEvalJs(wv, CLICK_NEXT_STEP_JS) { raw ->
            onResult(raw?.trim()?.equals("true", ignoreCase = true) == true)
        }
    }

    suspend fun clickNextStepSuspend(): Boolean =
        suspendCancellableCoroutine { cont ->
            clickNextStep { clicked ->
                if (cont.isActive) cont.resume(clicked)
            }
        }

    /**
     * Fills matching form fields, resets React `_valueTracker`, and dispatches
     * `input`, `change`, and `blur` events. Never triggers form submission.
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
        safeEvalJs(wv, script) { raw ->
            val count = raw?.trim()?.trim('"')?.toIntOrNull() ?: 0
            onDone(count)
        }
    }

    suspend fun autofillSuspend(values: Map<String, String>): Int =
        suspendCancellableCoroutine { cont ->
            autofill(values) { count ->
                if (cont.isActive) cont.resume(count)
            }
        }

    private fun parseJsStringArray(raw: String?): List<String> {
        if (raw.isNullOrBlank() || raw == "null") return emptyList()
        return runCatching {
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
              const entries = Object.entries(map)
                .map(([k, v]) => [norm(k), String(v).trim()])
                .filter(([k, v]) => k && v)
                .sort((a, b) => b[0].length - a[0].length);
              let filled = 0;

              const collectEls = (root, selector, out) => {
                if (!root || !root.querySelectorAll) return;
                root.querySelectorAll(selector).forEach(el => out.push(el));
                root.querySelectorAll('*').forEach(node => {
                  if (node.shadowRoot) collectEls(node.shadowRoot, selector, out);
                });
              };

              const getFieldLabel = (el) => {
                const parts = [];
                if (el.id) {
                  const lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                  if (lbl) parts.push(lbl.innerText || lbl.textContent);
                }
                const parentLabel = el.closest && el.closest('label');
                if (parentLabel) parts.push(parentLabel.innerText || parentLabel.textContent);
                const labelledBy = el.getAttribute && el.getAttribute('aria-labelledby');
                if (labelledBy) {
                  labelledBy.split(/\s+/).forEach(id => {
                    const node = document.getElementById(id);
                    if (node) parts.push(node.innerText || node.textContent);
                  });
                }
                const formItem = el.closest && el.closest('[role="listitem"], .freebirdFormviewerViewNumberedItemContainer, [data-params]');
                if (formItem) {
                  const heading = formItem.querySelector('[role="heading"]');
                  if (heading) parts.push(heading.innerText || heading.textContent);
                  const dp = formItem.getAttribute && formItem.getAttribute('data-params');
                  if (dp) parts.push(dp);
                }
                if (el.getAttribute) {
                  parts.push(el.getAttribute('aria-label') || '');
                  parts.push(el.getAttribute('placeholder') || '');
                  parts.push(el.getAttribute('autocomplete') || '');
                  parts.push(el.getAttribute('data-testid') || '');
                }
                parts.push(el.name || '');
                parts.push(el.id || '');
                return norm(parts.join(' '));
              };

              const setNativeValue = (el, val) => {
                const lastVal = el.value;
                const proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
                const desc = Object.getOwnPropertyDescriptor(proto, 'value');
                if (desc && desc.set) desc.set.call(el, val);
                else el.value = val;
                const tracker = el._valueTracker;
                if (tracker) tracker.setValue(lastVal);
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
                el.dispatchEvent(new Event('blur', { bubbles: true }));
              };

              const scoreMatch = (label, key) => {
                if (!label || !key) return 0;
                if (label === key) return 100 + key.length;
                if (label.split(' ').includes(key)) return 80 + key.length;
                if (label.includes(key)) return 60 + key.length;
                if (key.length >= 4 && key.includes(label) && label.length >= 4) return 40 + label.length;
                return 0;
              };

              const findBestValue = (label) => {
                let bestScore = 0;
                let bestVal = null;
                for (const [k, v] of entries) {
                  const s = scoreMatch(label, k);
                  if (s > bestScore) {
                    bestScore = s;
                    bestVal = v;
                  }
                }
                return bestScore >= 44 ? bestVal : null;
              };

              const els = [];
              collectEls(document, 'input, textarea, select, [contenteditable="true"], [role="radio"]', els);

              els.forEach((el) => {
                const role = (el.getAttribute && el.getAttribute('role') || '').toLowerCase();
                const type = (el.type || '').toLowerCase();
                if (type === 'hidden' || type === 'submit' || type === 'button' || type === 'file' || type === 'password' || el.disabled) {
                  return;
                }
                if (role === 'radio' || type === 'radio') {
                  const qLabel = getFieldLabel(el);
                  const optText = norm((el.getAttribute && el.getAttribute('aria-label')) || el.value || el.innerText || '');
                  const target = findBestValue(qLabel);
                  if (target && optText && (optText === norm(target) || optText.startsWith(norm(target)))) {
                    if (el.getAttribute && el.getAttribute('aria-checked') !== 'true') {
                      el.click();
                      filled++;
                    } else if (type === 'radio' && !el.checked) {
                      el.click();
                      filled++;
                    }
                  }
                  return;
                }

                const label = getFieldLabel(el);
                const val = findBestValue(label);
                if (!val) return;

                if (el.tagName === 'SELECT') {
                  const nv = norm(val);
                  const opts = Array.from(el.options || []);
                  const match = opts.find(o => norm(o.text) === nv || norm(o.value) === nv) ||
                                opts.find(o => norm(o.text).includes(nv) || norm(o.value).includes(nv));
                  if (match) {
                    el.value = match.value;
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                    el.dispatchEvent(new Event('blur', { bubbles: true }));
                    filled++;
                  }
                } else if (el.getAttribute && el.getAttribute('contenteditable') === 'true') {
                  el.focus();
                  el.innerText = val;
                  el.dispatchEvent(new Event('input', { bubbles: true }));
                  el.dispatchEvent(new Event('change', { bubbles: true }));
                  el.dispatchEvent(new Event('blur', { bubbles: true }));
                  filled++;
                } else {
                  setNativeValue(el, val);
                  filled++;
                }
              });
              return filled;
            })();
        """.trimIndent()
    }

    companion object {
        private const val FIND_BY_JP_IDX_JS = """
            const findByJpIdx = (root, targetIdx) => {
              if (!root || !root.querySelector) return null;
              const hit = root.querySelector('[data-jp-idx="' + targetIdx + '"]');
              if (hit) return hit;
              const all = root.querySelectorAll('*');
              for (const node of all) {
                if (node.shadowRoot) {
                  const sHit = findByJpIdx(node.shadowRoot, targetIdx);
                  if (sHit) return sHit;
                }
              }
              const frames = root.querySelectorAll('iframe');
              for (const fr of frames) {
                try {
                  if (fr.contentDocument) {
                    const fHit = findByJpIdx(fr.contentDocument, targetIdx);
                    if (fHit) return fHit;
                  }
                } catch (_) {}
              }
              return null;
            };
        """

        internal val CAPTURE_COMPACT_DOM_JS = """
            (function() {
              const stripNoise = (s) => String(s || '')
                .replace(/<script[\s\S]*?<\/script>/gi, ' ')
                .replace(/<style[\s\S]*?<\/style>/gi, ' ')
                .replace(/<svg[\s\S]*?<\/svg>/gi, ' ')
                .replace(/data:image\/[^"'\s)]+/gi, '')
                .replace(/\s+/g, ' ')
                .trim();
              const isVis = (el) => {
                if (!el || el.hidden) return false;
                if (el.getAttribute && el.getAttribute('aria-hidden') === 'true') return false;
                const tag = (el.tagName || '').toLowerCase();
                const type = (el.type || '').toLowerCase();
                if (type === 'hidden' || type === 'password') return false;
                const win = (el.ownerDocument && el.ownerDocument.defaultView) || window;
                const st = win.getComputedStyle ? win.getComputedStyle(el) : null;
                if (st && (st.display === 'none' || st.visibility === 'hidden')) return false;
                // Allow custom-styled inputs/radios/checkboxes/files/selects even with opacity:0 overlay.
                const isFormCtrl = tag === 'input' || tag === 'textarea' || tag === 'select' || el.getAttribute('contenteditable') === 'true';
                if (type === 'file' || type === 'radio' || type === 'checkbox') return true;
                if (st && st.opacity === '0' && !isFormCtrl) return false;
                const r = el.getBoundingClientRect ? el.getBoundingClientRect() : { width: 0, height: 0 };
                return r.width > 0 && r.height > 0;
              };
              const collectRoots = (root, selector, out) => {
                if (!root || !root.querySelectorAll) return;
                root.querySelectorAll(selector).forEach(el => out.push(el));
                root.querySelectorAll('*').forEach(node => {
                  if (node.shadowRoot) collectRoots(node.shadowRoot, selector, out);
                });
                root.querySelectorAll('iframe').forEach(fr => {
                  try {
                    if (fr.contentDocument) collectRoots(fr.contentDocument, selector, out);
                  } catch (_) {}
                });
              };
              const old = [];
              collectRoots(document, '[data-jp-idx]', old);
              old.forEach(e => e.removeAttribute('data-jp-idx'));
              // Prioritize active modal/form controls FIRST so header/footer nav links NEVER crowd out fields!
              const primaryRoot = document.querySelector('[role="dialog"], .artdeco-modal, .jobs-easy-apply-modal, [aria-modal="true"], form') || document;
              const fieldSel = 'input, textarea, select, [role="textbox"], [role="combobox"], [role="radio"], [role="checkbox"], [aria-haspopup="listbox"], [contenteditable="true"]';
              const btnSel = 'button, [role="button"], a';
              const seenEls = new Set();
              const els = [];
              const addUnique = (arr) => { for (const x of arr) { if (!seenEls.has(x)) { seenEls.add(x); els.push(x); } } };
              const f1 = []; collectRoots(primaryRoot, fieldSel, f1); addUnique(f1);
              const f2 = []; collectRoots(document, fieldSel, f2); addUnique(f2);
              const b1 = []; collectRoots(primaryRoot, btnSel, b1); addUnique(b1);
              const b2 = []; collectRoots(document, 'button, [role="button"]', b2); addUnique(b2);
              const b3 = []; collectRoots(document, 'a', b3); addUnique(b3);
              const controls = [];
              let id = 0;
              for (const el of els) {
                if (id >= 90) break;
                if (el.disabled) continue;
                const type = (el.type || '').toLowerCase();
                if (type === 'hidden' || type === 'password') continue;
                if (!isVis(el)) continue;
                el.setAttribute('data-jp-idx', String(id));
                const doc = el.ownerDocument || document;
                let label = '';
                if (el.id) {
                  const lbl = doc.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                  if (lbl) label = lbl.innerText || lbl.textContent;
                }
                if (!label && el.closest) {
                  const item = el.closest('label, [role="listitem"], [data-params], .fb-dash-form-element, .form-group, fieldset');
                  if (item) {
                    const h = item.querySelector('[role="heading"], legend, label, .fb-dash-form-element__label');
                    if (h) label = h.innerText || h.textContent;
                    else if (item.tagName === 'LABEL') label = item.innerText || item.textContent;
                  }
                }
                if (!label && el.getAttribute) {
                  label = el.getAttribute('aria-label') || el.getAttribute('placeholder') || el.name || '';
                }
                if (!label) {
                  label = el.innerText || el.value || '';
                }
                const entry = {
                  id: id,
                  tag: el.tagName.toLowerCase(),
                  role: (el.getAttribute && el.getAttribute('role')) || '',
                  label: stripNoise(label).slice(0, 52),
                  type: type || ''
                };
                if (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA' || el.tagName === 'SELECT') {
                  const v = stripNoise(el.value || '').slice(0, 48);
                  if (v) entry.val = v;
                }
                if (type === 'checkbox' || type === 'radio') {
                  entry.chk = !!el.checked;
                }
                if (el.required || (el.getAttribute && el.getAttribute('aria-required') === 'true')) {
                  entry.req = true;
                }
                if (el.tagName === 'SELECT') {
                  const opts = Array.from(el.options || []).slice(0, 8).map(o => stripNoise(o.text || o.value || '').slice(0, 28)).filter(Boolean);
                  if (opts.length) entry.opts = opts;
                }
                controls.push(entry);
                id++;
              }
              const nextOrApplyPattern = /\b(easy apply|apply now|apply|next|next step|continue|review|save & continue|save and continue|proceed)\b/i;
              const hasVisibleNextOrApply = controls.some(it =>
                (it.tag === 'button' || it.tag === 'a' || it.role === 'button') &&
                nextOrApplyPattern.test(it.label || '')
              );
              const validationErrors = [];
              const seenErr = new Set();
              const addErr = (raw) => {
                if (validationErrors.length >= 6) return;
                const clean = stripNoise(raw).slice(0, 110);
                if (clean && !seenErr.has(clean)) {
                  seenErr.add(clean);
                  validationErrors.push(clean);
                }
              };
              const errEls = [];
              collectRoots(document, '[role="alert"], .error, .invalid-feedback, .artdeco-inline-feedback--error', errEls);
              for (const errEl of errEls) {
                if (validationErrors.length >= 6) break;
                if (!isVis(errEl)) continue;
                addErr(errEl.innerText || errEl.textContent);
              }
              const invalidEls = [];
              collectRoots(document, '[aria-invalid="true"]', invalidEls);
              for (const inv of invalidEls) {
                if (validationErrors.length >= 6) break;
                if (!isVis(inv)) continue;
                const doc = inv.ownerDocument || document;
                const msgId = (inv.getAttribute && (inv.getAttribute('aria-errormessage') || inv.getAttribute('aria-describedby'))) || '';
                let foundMsg = '';
                if (msgId) {
                  for (const mid of msgId.split(/\s+/)) {
                    const node = doc.getElementById(mid);
                    if (node && isVis(node)) {
                      const t = stripNoise(node.innerText || node.textContent);
                      if (t) { foundMsg = t; break; }
                    }
                  }
                }
                if (foundMsg) addErr(foundMsg);
                else addErr('Invalid field: ' + stripNoise((inv.getAttribute && (inv.getAttribute('aria-label') || inv.getAttribute('placeholder'))) || inv.name || 'Required'));
              }
              const authEls = [];
              collectRoots(document, 'input[type="password"], input[autocomplete="one-time-code"], input[name*="otp" i], input[id*="otp" i], input[placeholder*="otp" i], input[placeholder*="verification code" i], input[aria-label*="one-time" i]', authEls);
              const captchaEls = [];
              collectRoots(document, 'iframe[src*="recaptcha" i]:not([src*="size=invisible" i]), iframe[src*="hcaptcha" i]:not([src*="invisible" i]), iframe[src*="turnstile" i], iframe[title*="recaptcha challenge" i], .g-recaptcha:not(.grecaptcha-badge), .h-captcha, .cf-turnstile', captchaEls);
              const hasLoginOrCaptcha = authEls.some(e => !e.disabled && isVis(e)) || captchaEls.some(e => {
                if (!isVis(e)) return false;
                if (e.closest && e.closest('.grecaptcha-badge')) return false;
                const r = e.getBoundingClientRect ? e.getBoundingClientRect() : { width: 0, height: 0 };
                return r.width >= 60 && r.height >= 40;
              });
              const finalSubmitPattern = /\b(submit application|submit|send application)\b/i;
              const submitBtns = [];
              collectRoots(document, 'button, input[type="submit"], [role="button"]', submitBtns);
              const hasVisibleFinalSubmit = submitBtns.some(b => {
                if (b.disabled || (b.getAttribute && b.getAttribute('aria-disabled') === 'true')) return false;
                if (!isVis(b)) return false;
                const r = b.getBoundingClientRect ? b.getBoundingClientRect() : { width: 0, height: 0 };
                const txt = stripNoise(b.innerText || b.value || (b.getAttribute && b.getAttribute('aria-label')) || '');
                return r.width >= 24 && r.height >= 20 && finalSubmitPattern.test(txt);
              });
              const cleanBody = stripNoise(document.body && document.body.innerText ? document.body.innerText : '').slice(0, 600);
              const confirmed = /(thank you for applying|application submitted|application has been sent|application received|your application was sent|successfully applied)/i.test(cleanBody);
              const pageHash = (location.href || '') + '|' + controls.length + '|' + cleanBody.slice(0, 80);
              const payload = {
                url: location.href || '',
                pageHash: pageHash,
                validationErrors: validationErrors,
                hasLoginOrCaptcha: hasLoginOrCaptcha,
                hasVisibleFinalSubmit: hasVisibleFinalSubmit,
                hasVisibleNextOrApply: hasVisibleNextOrApply,
                controls: controls
              };
              if (confirmed) payload.confirmed = true;
              let serialized = JSON.stringify(payload);
              const MAX_CHARS = 3850;
              if (serialized.length > MAX_CHARS) {
                for (const c of payload.controls) {
                  if (c.opts && c.opts.length > 4) c.opts = c.opts.slice(0, 4);
                }
                serialized = JSON.stringify(payload);
              }
              while (serialized.length > MAX_CHARS && payload.controls.length > 0) {
                payload.controls.pop();
                serialized = JSON.stringify(payload);
              }
              return serialized;
            })();
        """.trimIndent()

        private val SCAN_FIELDS_JS = """
            (function() {
              const out = [];
              const seen = new Set();
              const collectEls = (root, selector, arr) => {
                if (!root || !root.querySelectorAll) return;
                root.querySelectorAll(selector).forEach(el => arr.push(el));
                root.querySelectorAll('*').forEach(node => {
                  if (node.shadowRoot) collectEls(node.shadowRoot, selector, arr);
                });
              };
              const els = [];
              collectEls(document, 'input, textarea, select, [contenteditable="true"]', els);
              els.forEach((el) => {
                const type = (el.type || '').toLowerCase();
                if (type === 'hidden' || type === 'submit' || type === 'button' || type === 'file' || type === 'password' || el.disabled) {
                  return;
                }
                let label = '';
                if (el.id) {
                  const lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                  if (lbl) label = lbl.innerText || lbl.textContent;
                }
                if (!label) {
                  const labelledBy = el.getAttribute && el.getAttribute('aria-labelledby');
                  if (labelledBy) {
                    const first = document.getElementById(labelledBy.split(/\s+/)[0]);
                    if (first) label = first.innerText || first.textContent;
                  }
                }
                if (!label) {
                  const formItem = el.closest && el.closest('[role="listitem"], [data-params]');
                  if (formItem) {
                    const heading = formItem.querySelector('[role="heading"]');
                    if (heading) label = heading.innerText || heading.textContent;
                  }
                }
                if (!label) {
                  label = (el.getAttribute && (el.getAttribute('aria-label') || el.getAttribute('placeholder') || el.getAttribute('autocomplete'))) || el.name || el.id || '';
                }
                const clean = (label || '').replace(/\s+/g, ' ').trim();
                if (clean && !seen.has(clean)) {
                  seen.add(clean);
                  out.push(clean.slice(0, 80));
                }
              });
              return JSON.stringify(out.slice(0, 35));
            })();
        """.trimIndent()

        private val SCAN_STRUCTURED_FIELDS_JS = """
            (function() {
              const out = [];
              const collectEls = (root, selector, arr) => {
                if (!root || !root.querySelectorAll) return;
                root.querySelectorAll(selector).forEach(el => arr.push(el));
                root.querySelectorAll('*').forEach(node => {
                  if (node.shadowRoot) collectEls(node.shadowRoot, selector, arr);
                });
              };
              const getLabel = (el) => {
                let label = '';
                if (el.id) {
                  const lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                  if (lbl) label = lbl.innerText || lbl.textContent;
                }
                if (!label) {
                  const item = el.closest && el.closest('[role="listitem"], [data-params]');
                  if (item) {
                    const h = item.querySelector('[role="heading"]');
                    if (h) label = h.innerText || h.textContent;
                  }
                }
                if (!label) label = (el.getAttribute && (el.getAttribute('aria-label') || el.getAttribute('placeholder'))) || el.name || el.id || '';
                return (label || '').replace(/\s+/g, ' ').trim().slice(0, 80);
              };
              const els = [];
              collectEls(document, 'input, textarea, select, [role="textbox"], [contenteditable="true"]', els);
              els.forEach((el, idx) => {
                const type = (el.type || el.tagName || 'text').toLowerCase();
                if (type === 'hidden' || type === 'submit' || type === 'button' || type === 'password' || el.disabled) return;
                const label = getLabel(el);
                const id = el.id || el.name || ('field_' + idx);
                let options = [];
                if (el.tagName === 'SELECT') {
                  options = Array.from(el.options || []).slice(0, 10).map(o => (o.text || o.value || '').trim()).filter(Boolean);
                }
                if (label || type === 'file') {
                  out.push({ id: id, label: label || 'Resume Upload', type: type, options: options });
                }
              });
              return JSON.stringify(out.slice(0, 30));
            })();
        """.trimIndent()

        private val CLICK_NEXT_STEP_JS = """
            (function() {
              const btns = Array.from(document.querySelectorAll('button, [role="button"], input[type="button"]'));
              const allow = /^(next|next step|continue|save & continue|save and continue|proceed)$/i;
              const block = /(submit|apply now|send application|finish|confirm application)/i;
              for (const b of btns) {
                const txt = ((b.innerText || b.value || b.getAttribute('aria-label') || '') + '').replace(/\s+/g, ' ').trim();
                if (!txt || b.disabled) continue;
                if (block.test(txt)) continue;
                if (allow.test(txt)) {
                  b.click();
                  return true;
                }
              }
              return false;
            })();
        """.trimIndent()

        private val CAPTURE_SNAPSHOT_JS = """
            (function() {
              const collectRoots = (root, selector, out) => {
                if (!root || !root.querySelectorAll) return;
                root.querySelectorAll(selector).forEach(el => out.push(el));
                root.querySelectorAll('*').forEach(node => {
                  if (node.shadowRoot) collectRoots(node.shadowRoot, selector, out);
                });
                root.querySelectorAll('iframe').forEach(fr => {
                  try {
                    if (fr.contentDocument) collectRoots(fr.contentDocument, selector, out);
                  } catch (_) {}
                });
              };
              const old = [];
              collectRoots(document, '[data-jp-idx]', old);
              old.forEach(e => e.removeAttribute('data-jp-idx'));
              const selector = 'button, a, input, textarea, select, [role="button"], [role="combobox"], [role="textbox"], [role="radio"], [role="checkbox"], [aria-haspopup="listbox"], [contenteditable="true"]';
              const els = [];
              collectRoots(document, selector, els);
              const items = [];
              let idx = 0;
              for (const el of els) {
                if (idx >= 90) break;
                const rect = el.getBoundingClientRect ? el.getBoundingClientRect() : { width: 1, height: 1 };
                const style = window.getComputedStyle ? window.getComputedStyle(el) : null;
                if (el.disabled || (style && (style.display === 'none' || style.visibility === 'hidden'))) continue;
                const type = (el.type || '').toLowerCase();
                if (type === 'hidden' || type === 'password') continue;
                const isCheckOrFile = type === 'file' || type === 'radio' || type === 'checkbox';
                if (!isCheckOrFile && rect.width === 0 && rect.height === 0) continue;

                el.setAttribute('data-jp-idx', String(idx));
                let label = '';
                if (el.id) {
                  const lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                  if (lbl) label = lbl.innerText || lbl.textContent;
                }
                if (!label) {
                  const item = el.closest && el.closest('label, [role="listitem"], [data-params], .fb-dash-form-element, .form-group, fieldset');
                  if (item) {
                    const h = item.querySelector('[role="heading"], legend, label, .fb-dash-form-element__label');
                    if (h) label = h.innerText || h.textContent;
                    else if (item.tagName === 'LABEL') label = item.innerText || item.textContent;
                  }
                }
                if (!label) {
                  label = (el.getAttribute && (el.getAttribute('aria-label') || el.getAttribute('placeholder'))) || el.name || '';
                }
                const text = (el.innerText || el.value || '').replace(/\s+/g, ' ').trim().slice(0, 70);
                const curVal = (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA' || el.tagName === 'SELECT')
                  ? String(el.value || '').trim().slice(0, 80) : '';
                const entry = {
                  idx: idx,
                  tag: el.tagName.toLowerCase(),
                  type: type || '',
                  role: (el.getAttribute && el.getAttribute('role')) || '',
                  label: (label || '').replace(/\s+/g, ' ').trim().slice(0, 80),
                  text: text
                };
                if (curVal) entry.value = curVal;
                if (type === 'checkbox' || type === 'radio') entry.checked = !!el.checked;
                if (el.required || (el.getAttribute && el.getAttribute('aria-required') === 'true')) entry.required = true;
                if (el.tagName === 'SELECT') {
                  entry.options = Array.from(el.options || []).slice(0, 12).map(o => (o.text || o.value || '').trim()).filter(Boolean);
                }
                items.push(entry);
                idx++;
              }
              const nextOrApplyPattern = /\b(easy apply|apply now|apply|next|next step|continue|review|save & continue|save and continue|proceed)\b/i;
              const hasVisibleNextOrApply = items.some(it =>
                (it.tag === 'button' || it.tag === 'a' || it.role === 'button') &&
                nextOrApplyPattern.test((it.text || '') + ' ' + (it.label || ''))
              );
              const isVis = (el) => {
                if (!el) return false;
                const st = window.getComputedStyle ? window.getComputedStyle(el) : null;
                if (st && (st.display === 'none' || st.visibility === 'hidden' || st.opacity === '0')) return false;
                const r = el.getBoundingClientRect ? el.getBoundingClientRect() : { width: 0, height: 0 };
                return r.width > 0 && r.height > 0;
              };
              const validationErrors = [];
              const seenErr = new Set();
              const addErr = (raw) => {
                if (validationErrors.length >= 8) return;
                const clean = String(raw || '').replace(/\s+/g, ' ').trim().slice(0, 140);
                if (clean && !seenErr.has(clean)) {
                  seenErr.add(clean);
                  validationErrors.push(clean);
                }
              };
              const errEls = [];
              collectRoots(document, '[role="alert"], .error, .invalid-feedback, .artdeco-inline-feedback--error', errEls);
              for (const errEl of errEls) {
                if (validationErrors.length >= 8) break;
                if (!isVis(errEl)) continue;
                addErr(errEl.innerText || errEl.textContent);
              }
              const invalidEls = [];
              collectRoots(document, '[aria-invalid="true"]', invalidEls);
              for (const inv of invalidEls) {
                if (validationErrors.length >= 8) break;
                if (!isVis(inv)) continue;
                const msgId = (inv.getAttribute && (inv.getAttribute('aria-errormessage') || inv.getAttribute('aria-describedby'))) || '';
                let foundMsg = '';
                if (msgId) {
                  for (const id of msgId.split(/\s+/)) {
                    const node = document.getElementById(id);
                    if (node && isVis(node)) {
                      const t = (node.innerText || node.textContent || '').replace(/\s+/g, ' ').trim();
                      if (t) { foundMsg = t; break; }
                    }
                  }
                }
                if (!foundMsg && inv.closest) {
                  const wrap = inv.closest('.form-group, .fb-dash-form-element, [role="listitem"], fieldset, div');
                  if (wrap) {
                    const nearby = wrap.querySelector('[role="alert"], .error, .invalid-feedback, .artdeco-inline-feedback--error, small');
                    if (nearby && isVis(nearby)) foundMsg = nearby.innerText || nearby.textContent || '';
                  }
                }
                if (foundMsg) {
                  addErr(foundMsg);
                } else {
                  const fldName = (inv.getAttribute && (inv.getAttribute('aria-label') || inv.getAttribute('placeholder'))) || inv.name || 'Required field';
                  addErr('Invalid field: ' + fldName);
                }
              }
              const authEls = [];
              collectRoots(document, 'input[type="password"], input[autocomplete="one-time-code"], input[name*="otp" i], input[id*="otp" i], input[placeholder*="otp" i], input[placeholder*="verification code" i], input[aria-label*="one-time" i]', authEls);
              const captchaEls = [];
              collectRoots(document, 'iframe[src*="recaptcha" i]:not([src*="size=invisible" i]), iframe[src*="hcaptcha" i]:not([src*="invisible" i]), iframe[src*="turnstile" i], iframe[title*="recaptcha challenge" i], .g-recaptcha:not(.grecaptcha-badge), .h-captcha, .cf-turnstile', captchaEls);
              const hasLoginOrCaptcha = authEls.some(e => !e.disabled && isVis(e)) || captchaEls.some(e => {
                if (!isVis(e)) return false;
                if (e.closest && e.closest('.grecaptcha-badge')) return false;
                const r = e.getBoundingClientRect ? e.getBoundingClientRect() : { width: 0, height: 0 };
                return r.width >= 60 && r.height >= 40;
              });
              const finalSubmitPattern = /\b(submit application|submit|send application)\b/i;
              const submitBtns = [];
              collectRoots(document, 'button, input[type="submit"], [role="button"]', submitBtns);
              const hasVisibleFinalSubmit = submitBtns.some(b => {
                if (b.disabled || (b.getAttribute && b.getAttribute('aria-disabled') === 'true')) return false;
                if (!isVis(b)) return false;
                const r = b.getBoundingClientRect ? b.getBoundingClientRect() : { width: 0, height: 0 };
                const txt = (b.innerText || b.value || (b.getAttribute && b.getAttribute('aria-label')) || '').replace(/\s+/g, ' ').trim();
                return r.width >= 24 && r.height >= 20 && finalSubmitPattern.test(txt);
              });
              const rootContainer = document.querySelector('[role="dialog"], .artdeco-modal, .jobs-easy-apply-modal, [aria-modal="true"], form, main') || document.body;
              let formHtmlSummary = '';
              try {
                if (rootContainer) {
                  const clone = rootContainer.cloneNode(true);
                  clone.querySelectorAll('script, style, svg, path, noscript, img, video, iframe').forEach(n => n.remove());
                  formHtmlSummary = (clone.innerHTML || '')
                    .replace(/<!--[\s\S]*?-->/g, '')
                    .replace(/\s+/g, ' ')
                    .trim()
                    .slice(0, 4500);
                }
              } catch (_) {}
              const snippet = (document.body && document.body.innerText ? document.body.innerText : '')
                .replace(/\s+/g, ' ').trim().slice(0, 900);
              const pageHash = (location.href || '') + '|' + items.length + '|' + snippet.slice(0, 120);
              return JSON.stringify({
                url: location.href || '',
                title: document.title || '',
                pageHash: pageHash,
                hasVisibleNextOrApply: hasVisibleNextOrApply,
                hasLoginOrCaptcha: hasLoginOrCaptcha,
                hasVisibleFinalSubmit: hasVisibleFinalSubmit,
                validationErrors: validationErrors,
                visibleTextSnippet: snippet,
                formHtmlSummary: formHtmlSummary,
                interactiveElements: items
              });
            })();
        """.trimIndent()
    }
}

@Composable
fun rememberSmartApplyController(): SmartApplyController = remember { SmartApplyController() }

/**
 * In-app HTTPS-only WebView for Smart Apply with persistent cookies, automatic
 * tailored PDF attachment via `onShowFileChooser`, progress indicator, and manual Submit safeguard.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SmartApplyWebView(
    url: String,
    controller: SmartApplyController,
    modifier: Modifier = Modifier,
    onProgressChange: (Int) -> Unit = {},
    onUrlChange: (String) -> Unit = {},
    showManualSubmitNotice: Boolean = true,
    tailoredPdfFile: File? = null,
    onPdfAttached: (String) -> Unit = {}
) {
    val pendingCallback = remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val cb = pendingCallback.value
        pendingCallback.value = null
        if (uri != null) {
            runCatching { cb?.onReceiveValue(arrayOf(uri)) }
            onPdfAttached(uri.lastPathSegment?.substringAfterLast('/') ?: "resume.pdf")
        } else {
            runCatching { cb?.onReceiveValue(null) }
        }
    }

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
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    setBackgroundColor(android.graphics.Color.WHITE)

                    // Prevent parent bottom sheets/dialogs from intercepting vertical WebView scrolls
                    setOnTouchListener { v, _ ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        false
                    }
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(true)
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.allowFileAccess = false
                    settings.allowContentAccess = true

                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progressState.intValue = newProgress
                            onProgressChange(newProgress)
                        }

                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?
                        ): Boolean {
                            val parentWebView = view ?: return false
                            val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                            // Never assign transport.webView = parentWebView (crashes on Chromium/Android).
                            // Use a throwaway temp WebView to capture the target URL, forward into parent, then destroy.
                            return try {
                                var tempWebView: WebView? = null
                                var forwarded = false
                                fun forwardAndDispose(targetUrl: String?) {
                                    if (forwarded) return
                                    val safeUrl = SmartApplyModalHelper.sanitizePopupUrl(targetUrl) ?: return
                                    forwarded = true
                                    runCatching { parentWebView.loadUrl(safeUrl) }
                                    val toDestroy = tempWebView
                                    tempWebView = null
                                    disposeWebView(toDestroy)
                                }

                                val popup = WebView(parentWebView.context).apply {
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            popupView: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val candidate = request?.url?.toString()
                                            forwardAndDispose(candidate)
                                            return true
                                        }

                                        override fun onPageStarted(
                                            popupView: WebView?,
                                            popupUrl: String?,
                                            favicon: Bitmap?
                                        ) {
                                            forwardAndDispose(popupUrl)
                                        }
                                    }
                                }
                                tempWebView = popup
                                transport.webView = popup
                                resultMsg.sendToTarget()
                                // Prevent about:blank popup leaks if neither callback fires within 6s
                                parentWebView.postDelayed({
                                    val leftover = tempWebView
                                    tempWebView = null
                                    disposeWebView(leftover)
                                }, 6000L)
                                true
                            } catch (_: Throwable) {
                                false
                            }
                        }

                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            val pdf = tailoredPdfFile
                            if (pdf != null && pdf.exists() && pdf.isFile) {
                                val uri = runCatching {
                                    FileProvider.getUriForFile(
                                        ctx,
                                        "${ctx.packageName}.fileprovider",
                                        pdf
                                    )
                                }.getOrNull()
                                if (uri != null) {
                                    runCatching {
                                        ctx.grantUriPermission(
                                            ctx.packageName,
                                            uri,
                                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        )
                                    }
                                    val delivered = runCatching {
                                        filePathCallback?.onReceiveValue(arrayOf(uri))
                                        true
                                    }.getOrDefault(false)
                                    if (delivered) {
                                        onPdfAttached(pdf.name)
                                        return true
                                    }
                                }
                            }
                            return try {
                                runCatching { pendingCallback.value?.onReceiveValue(null) }
                                pendingCallback.value = filePathCallback
                                docPickerLauncher.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/msword",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                    )
                                )
                                true
                            } catch (_: Throwable) {
                                pendingCallback.value = null
                                runCatching { filePathCallback?.onReceiveValue(null) }
                                false
                            }
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val reqUrl = request?.url ?: return false
                            val scheme = reqUrl.scheme?.lowercase().orEmpty()
                            // Allow https/http inside same WebView; block custom schemes that blank out the screen
                            return scheme != "https" && scheme != "http"
                        }

                        override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                            if (!pageUrl.isNullOrBlank()) onUrlChange(pageUrl)
                        }

                        override fun onPageFinished(view: WebView?, pageUrl: String?) {
                            runCatching { CookieManager.getInstance().flush() }
                            if (!pageUrl.isNullOrBlank()) onUrlChange(pageUrl)
                            // Fix transparent/clipped SPA modals and scroll Submit/Next into view
                            runCatching {
                                view?.evaluateJavascript(SmartApplyModalHelper.buildModalVisibilityJs(), null)
                            }
                        }
                    }

                    controller.webView = this
                    controller.activePdfFile = tailoredPdfFile
                    if (url.isNotBlank()) {
                        controller.loadUrl(url)
                    }
                }
            },
            update = { webView ->
                controller.webView = webView
            },
            onRelease = { webView ->
                runCatching { pendingCallback.value?.onReceiveValue(null) }
                pendingCallback.value = null
                if (controller.webView === webView) {
                    controller.webView = null
                }
                disposeWebView(webView)
            }
        )
    }
}
