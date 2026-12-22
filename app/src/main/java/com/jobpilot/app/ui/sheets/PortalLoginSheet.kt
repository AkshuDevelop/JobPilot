package com.jobpilot.app.ui.sheets

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jobpilot.app.data.model.PortalType
import com.jobpilot.app.ui.components.PrimaryPillButton
import com.jobpilot.app.ui.components.SecondaryPillButton
import com.jobpilot.app.ui.components.StatusPill
import com.jobpilot.app.ui.theme.JobPilotTheme

/**
 * Full-screen authenticated portal login WebView.
 * Persists cookies via Android [CookieManager] so Smart Apply and JD enrichment
 * reuse real user-authenticated sessions (never storing raw passwords).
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
    var progress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(targetUrl) }
    var detectedConnected by remember { mutableStateOf(isCurrentlyConnected) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun checkAuthCookies(): Boolean {
        val cm = CookieManager.getInstance()
        return portal.cookieDomains.any { domain ->
            val raw = cm.getCookie("https://$domain").orEmpty()
            if (raw.isBlank()) return@any false
            portal.authCookieNames.any { name ->
                raw.contains("$name=", ignoreCase = true)
            }
        }
    }

    DisposableEffect(portal) {
        onDispose {
            runCatching { CookieManager.getInstance().flush() }
            runCatching { webViewRef?.destroy() }
        }
    }

    Dialog(
        onDismissRequest = {
            runCatching { CookieManager.getInstance().flush() }
            onDismiss(detectedConnected || checkAuthCookies())
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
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
                            onDismiss(detectedConnected || checkAuthCookies())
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
                StatusPill(
                    text = if (detectedConnected) "Connected" else "Sign in",
                    containerColor = if (detectedConnected) colors.emeraldTint else colors.amberTint,
                    contentColor = if (detectedConnected) colors.emerald else colors.amber,
                    dotColor = if (detectedConnected) colors.emerald else colors.amber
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.75.dp, colors.borderStrong, RoundedCornerShape(18.dp))
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)

                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            settings.userAgentString = settings.userAgentString.replace("; wv", "")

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
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    if (!url.isNullOrBlank()) currentUrl = url
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    runCatching { CookieManager.getInstance().flush() }
                                    val nowConnected = checkAuthCookies()
                                    if (nowConnected && !detectedConnected) {
                                        detectedConnected = true
                                        onConnectionChanged(true)
                                    }
                                }
                            }
                            loadUrl(targetUrl)
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryPillButton(
                    text = "Sign out / Clear",
                    leadingIcon = Icons.Outlined.Logout,
                    onClick = {
                        runCatching {
                            val cm = CookieManager.getInstance()
                            portal.cookieDomains.forEach { domain ->
                                val raw = cm.getCookie("https://$domain").orEmpty()
                                raw.split(';').forEach { pair ->
                                    val key = pair.substringBefore('=').trim()
                                    if (key.isNotBlank()) {
                                        cm.setCookie("https://$domain", "$key=; Max-Age=0; path=/")
                                    }
                                }
                            }
                            cm.flush()
                        }
                        detectedConnected = false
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
                        detectedConnected = true
                        onConnectionChanged(true)
                        onDismiss(true)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
