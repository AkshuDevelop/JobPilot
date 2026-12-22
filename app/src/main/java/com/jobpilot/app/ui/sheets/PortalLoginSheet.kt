package com.jobpilot.app.ui.sheets

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.activity.compose.BackHandler
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.data.security.PortalCookieHelper
import com.jobpilot.app.data.security.PortalSessionStatus
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

/**
 * Full-screen authenticated portal login WebView.
 * Uses [PortalCookieHelper] (no double `https://` prefix bug) and auto-closes
 * smoothly once a real auth cookie is detected after login.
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
    var sessionStatus by remember {
        mutableStateOf(PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected))
    }
    var didAutoClose by remember { mutableStateOf(false) }
    var loadError by remember(portal) { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(portal) {
        onDispose {
            runCatching { CookieManager.getInstance().flush() }
            runCatching { webViewRef?.destroy() }
        }
    }

    BackHandler {
        runCatching { CookieManager.getInstance().flush() }
        val nowSignedIn = PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected) == PortalSessionStatus.SIGNED_IN
        onDismiss(nowSignedIn)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        .clickable {
                            runCatching { CookieManager.getInstance().flush() }
                            val nowSignedIn = PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected) == PortalSessionStatus.SIGNED_IN
                            onDismiss(nowSignedIn)
                        },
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
                val isSignedIn = sessionStatus == PortalSessionStatus.SIGNED_IN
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
                        PortalSessionStatus.NOT_SIGNED_IN -> if (isSignedIn) colors.emerald else colors.textMuted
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

            // Avoid clipping hardware-accelerated WebView with RoundedCornerShape (causes blank white surface on ColorOS / Chromium)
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
                            settings.databaseEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(false)
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            settings.userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

                            setOnTouchListener { v, _ ->
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                                false
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    return scheme != "https" && scheme != "http"
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    loadError = null
                                    if (!url.isNullOrBlank()) currentUrl = url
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
                                    val newStatus = PortalCookieHelper.checkPortalSession(portal, isCurrentlyConnected)
                                    sessionStatus = newStatus
                                    if (newStatus == PortalSessionStatus.SIGNED_IN) {
                                        onConnectionChanged(true)
                                        // Smoothly auto-close after login completes (never close while browsing referrals)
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
                    text = "Sign out / Clear",
                    leadingIcon = Icons.Outlined.Logout,
                    onClick = {
                        PortalCookieHelper.clearPortalCookies(portal)
                        sessionStatus = PortalSessionStatus.NOT_SIGNED_IN
                        onConnectionChanged(false)
                        webViewRef?.loadUrl(portal.loginUrl)
                    },
                    modifier = Modifier.weight(1f)
                )
                PrimaryPillButton(
                    text = "I'm signed in",
                    leadingIcon = Icons.Outlined.CheckCircle,
                    onClick = {
                        runCatching { CookieManager.getInstance().flush() }
                        val checked = PortalCookieHelper.checkPortalSession(portal, true)
                        sessionStatus = checked
                        val signedIn = checked == PortalSessionStatus.SIGNED_IN
                        onConnectionChanged(signedIn)
                        onDismiss(signedIn)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
