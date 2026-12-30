package com.jobpilot.app.ui.sheets

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.security.PortalCookieHelper
import com.jobpilot.app.data.security.PortalSessionStatus
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

private const val LOGIN_WEBVIEW_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

private fun teardownWebViewSafely(webView: WebView?) {
    if (webView == null) return
    try {
        webView.stopLoading()
    } catch (_: Throwable) {
    }
    try {
        webView.loadUrl("about:blank")
    } catch (_: Throwable) {
    }
    try {
        webView.clearHistory()
    } catch (_: Throwable) {
    }
    try {
        webView.removeAllViews()
    } catch (_: Throwable) {
    }
    try {
        webView.destroy()
    } catch (_: Throwable) {
    }
}

/**
 * Full-screen in-window authenticated portal login WebView overlay.
 *
 * - Uses a direct Compose Box overlay (never a transparent Dialog + RoundedCornerShape clip)
 *   to avoid blank white compositor surfaces on ColorOS / Realme / Chromium 159.
 * - Supports in-app SSO popups (`onCreateWindow` / `onCloseWindow`).
 * - Detects Google `disallowed_useragent` blocks and offers email/password guidance + Cookie Paste.
 * - Full per-portal logout: clears localStorage/sessionStorage/IndexedDB, expires wildcard domain
 *   + Secure cookies, deletes WebStorage origins, visits `portal.logoutUrl`, then reloads login.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortalLoginSheet(
    portal: PortalType,
    initialUrl: String? = null,
    isCurrentlyConnected: Boolean,
    onDismiss: (detectedConnected: Boolean) -> Unit,
    onConnectionChanged: (Boolean) -> Unit
) {
    val colors = JobPilotTheme.colors
    val targetUrl = initialUrl?.takeIf { it.isNotBlank() } ?: portal.loginUrl
    val isCustomBrowseMode = !initialUrl.isNullOrBlank() && initialUrl != portal.loginUrl
    var progress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(targetUrl) }
    var sessionStatus by remember(portal, isCurrentlyConnected) {
        mutableStateOf(PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected))
    }
    var didAutoClose by remember(portal) { mutableStateOf(false) }
    var isLoggingOut by remember(portal) { mutableStateOf(false) }
    var loadError by remember(portal) { mutableStateOf<String?>(null) }
    var showGoogleWarning by remember(portal) { mutableStateOf(false) }
    var showPasteCookieDialog by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var popupWebView by remember { mutableStateOf<WebView?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val cb = pendingFileCallback
        pendingFileCallback = null
        runCatching {
            cb?.onReceiveValue(if (uris.isNullOrEmpty()) null else uris.toTypedArray())
        }
    }

    fun openFilePicker(callback: ValueCallback<Array<Uri>>?) {
        runCatching { pendingFileCallback?.onReceiveValue(null) }
        pendingFileCallback = callback
        runCatching {
            fileChooserLauncher.launch(
                arrayOf(
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "image/*",
                    "*/*"
                )
            )
        }.onFailure {
            runCatching { pendingFileCallback?.onReceiveValue(null) }
            pendingFileCallback = null
        }
    }

    fun finishAndCheck() {
        runCatching { CookieManager.getInstance().flush() }
        val nowSignedIn = PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected) == PortalSessionStatus.SIGNED_IN
        onDismiss(nowSignedIn)
    }

    fun performFullLogout() {
        isLoggingOut = true
        showGoogleWarning = false
        loadError = null
        runCatching { popupWebView?.destroy() }
        popupWebView = null

        val wv = webViewRef
        runCatching {
            wv?.evaluateJavascript(PortalCookieHelper.clearPortalStorageJs(), null)
        }
        PortalCookieHelper.clearPortalCookies(portal)
        PortalCookieHelper.clearGoogleSessionCookies()
        val ws = runCatching { WebStorage.getInstance() }.getOrNull()
        portal.cookieDomains.forEach { domain ->
            runCatching { ws?.deleteOrigin(domain) }
        }
        sessionStatus = PortalSessionStatus.NOT_SIGNED_IN
        onConnectionChanged(false)
        runCatching { wv?.loadUrl(portal.logoutUrl) }
    }

    DisposableEffect(portal) {
        onDispose {
            runCatching { pendingFileCallback?.onReceiveValue(null) }
            pendingFileCallback = null
            runCatching { CookieManager.getInstance().flush() }
            val popup = popupWebView
            popupWebView = null
            val main = webViewRef
            webViewRef = null
            teardownWebViewSafely(popup)
            teardownWebViewSafely(main)
        }
    }

    BackHandler {
        if (popupWebView != null) {
            runCatching { popupWebView?.destroy() }
            popupWebView = null
        } else if (runCatching { webViewRef?.canGoBack() == true }.getOrDefault(false)) {
            runCatching { webViewRef?.goBack() }
        } else {
            finishAndCheck()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(colors.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.tile)
                        .border(0.75.dp, colors.borderHairline, CircleShape)
                        .clickable { finishAndCheck() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = portal.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = currentUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.tile)
                        .clickable { showPasteCookieDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = "Paste cookie",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                StatusPill(
                    text = sessionStatus.label,
                    containerColor = when (sessionStatus) {
                        PortalSessionStatus.SIGNED_IN -> colors.emeraldTint
                        PortalSessionStatus.SESSION_EXPIRED -> colors.amberTint
                        PortalSessionStatus.NOT_SIGNED_IN -> colors.tile
                    },
                    contentColor = when (sessionStatus) {
                        PortalSessionStatus.SIGNED_IN -> colors.emerald
                        PortalSessionStatus.SESSION_EXPIRED -> colors.amber
                        PortalSessionStatus.NOT_SIGNED_IN -> colors.textSecondary
                    },
                    dotColor = when (sessionStatus) {
                        PortalSessionStatus.SIGNED_IN -> colors.emerald
                        PortalSessionStatus.SESSION_EXPIRED -> colors.amber
                        PortalSessionStatus.NOT_SIGNED_IN -> colors.textMuted
                    }
                )
            }

            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.cta,
                    trackColor = colors.tile
                )
            }

            if (showGoogleWarning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.amberTint)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Google blocks OAuth inside embedded browsers. Use Email & Password directly on ${portal.label} (or tap the key icon to paste a cookie).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.amber,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            PortalCookieHelper.clearGoogleSessionCookies()
                            showGoogleWarning = false
                            webViewRef?.loadUrl(portal.loginUrl)
                        }
                    ) {
                        Text("Switch Google", color = colors.amber)
                    }
                    TextButton(onClick = { showPasteCookieDialog = true }) {
                        Text("Paste", color = colors.amber)
                    }
                }
            }

            // No RoundedCornerShape clip on hardware-accelerated WebView (prevents blank surface on ColorOS/Chromium)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(0.75.dp, colors.borderStrong)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            setBackgroundColor(android.graphics.Color.WHITE)

                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)

                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(true)
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            settings.userAgentString = LOGIN_WEBVIEW_UA

                            setOnTouchListener { v, _ ->
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                                false
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }

                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallback: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    openFilePicker(filePathCallback)
                                    return true
                                }

                                override fun onCreateWindow(
                                    view: WebView?,
                                    isDialog: Boolean,
                                    isUserGesture: Boolean,
                                    resultMsg: Message?
                                ): Boolean {
                                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                    val child = WebView(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                        setBackgroundColor(android.graphics.Color.WHITE)
                                        val childCm = CookieManager.getInstance()
                                        childCm.setAcceptCookie(true)
                                        childCm.setAcceptThirdPartyCookies(this, true)
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.loadWithOverviewMode = true
                                        settings.useWideViewPort = true
                                        settings.userAgentString = LOGIN_WEBVIEW_UA
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                childView: WebView?,
                                                request: WebResourceRequest?
                                            ): Boolean {
                                                val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                                return scheme != "https" && scheme != "http"
                                            }

                                            override fun onPageStarted(
                                                childView: WebView?,
                                                url: String?,
                                                favicon: Bitmap?
                                            ) {
                                                if (url?.contains("accounts.google.com", ignoreCase = true) == true) {
                                                    showGoogleWarning = true
                                                }
                                            }

                                            override fun onPageFinished(childView: WebView?, url: String?) {
                                                runCatching { CookieManager.getInstance().flush() }
                                                val status = PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected)
                                                sessionStatus = status
                                                if (status == PortalSessionStatus.SIGNED_IN) {
                                                    onConnectionChanged(true)
                                                    popupWebView = null
                                                    runCatching { childView?.destroy() }
                                                    if (!isCustomBrowseMode && !didAutoClose) {
                                                        didAutoClose = true
                                                        onDismiss(true)
                                                    }
                                                }
                                            }
                                        }
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onCloseWindow(window: WebView?) {
                                                popupWebView = null
                                                runCatching { window?.destroy() }
                                            }

                                            override fun onShowFileChooser(
                                                webView: WebView?,
                                                filePathCallback: ValueCallback<Array<Uri>>?,
                                                fileChooserParams: FileChooserParams?
                                            ): Boolean {
                                                openFilePicker(filePathCallback)
                                                return true
                                            }
                                        }
                                    }
                                    return try {
                                        popupWebView = child
                                        transport.webView = child
                                        resultMsg.sendToTarget()
                                        true
                                    } catch (_: Throwable) {
                                        popupWebView = null
                                        runCatching { child.destroy() }
                                        false
                                    }
                                }

                                override fun onCloseWindow(window: WebView?) {
                                    if (window == popupWebView) {
                                        popupWebView = null
                                        runCatching { window?.destroy() }
                                    }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val urlStr = request?.url?.toString().orEmpty()
                                    if (urlStr.contains("accounts.google.com", ignoreCase = true)) {
                                        showGoogleWarning = true
                                    }
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    return scheme != "https" && scheme != "http"
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    loadError = null
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                        if (url.contains("accounts.google.com", ignoreCase = true) ||
                                            url.contains("disallowed_useragent", ignoreCase = true)
                                        ) {
                                            showGoogleWarning = true
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        loadError = error?.description?.toString()?.ifBlank { "Unable to load login page" }
                                            ?: "Unable to load login page"
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    runCatching { CookieManager.getInstance().flush() }

                                    if (isLoggingOut) {
                                        isLoggingOut = false
                                        PortalCookieHelper.clearPortalCookies(portal)
                                        runCatching {
                                            view?.evaluateJavascript(PortalCookieHelper.clearPortalStorageJs(), null)
                                        }
                                        sessionStatus = PortalSessionStatus.NOT_SIGNED_IN
                                        onConnectionChanged(false)
                                        view?.loadUrl(portal.loginUrl)
                                        return
                                    }

                                    val newStatus = PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected)
                                    sessionStatus = newStatus
                                    val stillOnAuthPage = url?.let {
                                        val lower = it.lowercase()
                                        lower.contains("/login") || lower.contains("/nlogin") ||
                                            lower.contains("/auth") || lower.contains("accounts.google.com")
                                    } ?: true
                                    if (newStatus == PortalSessionStatus.SIGNED_IN && !stillOnAuthPage) {
                                        onConnectionChanged(true)
                                        if (!isCustomBrowseMode && !didAutoClose) {
                                            didAutoClose = true
                                            onDismiss(true)
                                        }
                                    }
                                }
                            }
                            loadUrl(targetUrl)
                        }
                    }
                )

                // Child SSO popup WebView overlay (e.g. Google/Apple/LinkedIn OAuth popup windows)
                popupWebView?.let { activePopup ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.canvas)
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { activePopup }
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.cta)
                                .clickable {
                                    runCatching { activePopup.destroy() }
                                    popupWebView = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close popup",
                                tint = colors.ctaText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            loadError?.let { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.amberTint)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.amber,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reload",
                        tint = colors.amber,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                loadError = null
                                webViewRef?.loadUrl(targetUrl)
                            }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryPillButton(
                    text = "Sign out",
                    leadingIcon = Icons.Outlined.Logout,
                    onClick = { performFullLogout() },
                    modifier = Modifier.weight(1f)
                )
                SecondaryPillButton(
                    text = "Switch Google",
                    onClick = {
                        PortalCookieHelper.clearGoogleSessionCookies()
                        showGoogleWarning = false
                        webViewRef?.loadUrl(portal.loginUrl)
                    },
                    modifier = Modifier.weight(1f)
                )
                PrimaryPillButton(
                    text = "I'm signed in",
                    leadingIcon = Icons.Outlined.CheckCircle,
                    onClick = {
                        runCatching { CookieManager.getInstance().flush() }
                        // Trust explicit user confirmation even when portals rotate HttpOnly/subdomain cookie names
                        sessionStatus = PortalSessionStatus.SIGNED_IN
                        onConnectionChanged(true)
                        onDismiss(true)
                    },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }

    if (showPasteCookieDialog) {
        var cookieText by remember { mutableStateOf("") }
        var pasteError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPasteCookieDialog = false },
            containerColor = colors.canvas,
            title = {
                Text(
                    text = "Paste ${portal.label} Session Cookie",
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Useful when a site only allows Google SSO. Paste the full Cookie header or the ${portal.authCookieNames.firstOrNull().orEmpty()} value from your browser.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = cookieText,
                        onValueChange = {
                            cookieText = it
                            pasteError = null
                        },
                        placeholder = { Text("${portal.authCookieNames.firstOrNull().orEmpty()}=...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    pasteError?.let {
                        Spacer(Modifier.height(2.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.amber)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ok = PortalCookieHelper.injectSessionCookie(portal, cookieText)
                        if (ok) {
                            sessionStatus = PortalSessionStatus.SIGNED_IN
                            onConnectionChanged(true)
                            showPasteCookieDialog = false
                            if (!isCustomBrowseMode) onDismiss(true)
                        } else {
                            pasteError = "Could not verify a valid ${portal.label} auth cookie."
                        }
                    }
                ) {
                    Text("Save & Verify", color = colors.cta)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteCookieDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
