package com.jobpilot.app.data.security

import android.webkit.CookieManager
import com.jobpilot.app.data.model.PortalType
import java.util.Locale

enum class PortalSessionStatus(val label: String) {
    SIGNED_IN("Signed in"),
    NOT_SIGNED_IN("Not signed in"),
    SESSION_EXPIRED("Session expired")
}

object PortalCookieHelper {
    private val INVALID_COOKIE_VALUES = setOf("", "deleted", "null", "none", "undefined", "false", "0")

    /**
     * Pure JVM-testable parser verifying an exact auth cookie name exists with a
     * non-empty, non-deleted value.
     */
    fun hasValidAuthCookie(
        rawCookieHeader: String?,
        authCookieNames: List<String>
    ): Boolean {
        if (rawCookieHeader.isNullOrBlank() || authCookieNames.isEmpty()) return false
        val targetNames = authCookieNames.map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        val cookies = rawCookieHeader.split(';')
        for (entry in cookies) {
            val idx = entry.indexOf('=')
            if (idx <= 0) continue
            val name = entry.substring(0, idx).trim()
            val value = entry.substring(idx + 1).trim().trim('"')
            if (name in targetNames) {
                val lowerVal = value.lowercase(Locale.US)
                if (lowerVal !in INVALID_COOKIE_VALUES && value.length >= 2) {
                    return true
                }
            }
        }
        return false
    }

    fun resolveSessionStatus(
        hasAuthCookie: Boolean,
        previouslyConnected: Boolean
    ): PortalSessionStatus {
        return when {
            hasAuthCookie -> PortalSessionStatus.SIGNED_IN
            previouslyConnected -> PortalSessionStatus.SESSION_EXPIRED
            else -> PortalSessionStatus.NOT_SIGNED_IN
        }
    }

    fun checkPortalSession(
        portal: PortalType,
        previouslyConnected: Boolean = false
    ): PortalSessionStatus {
        val rawCookies = getCookieHeader(portal)
        val valid = hasValidAuthCookie(rawCookies, portal.authCookieNames)
        return resolveSessionStatus(valid, previouslyConnected)
    }

    /**
     * Uses `portal.cookieDomains` directly (they already include `https://`).
     */
    fun getCookieHeader(portal: PortalType): String {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return ""
        return portal.cookieDomains
            .mapNotNull { domain ->
                val url = if (domain.startsWith("http://") || domain.startsWith("https://")) {
                    domain
                } else {
                    "https://$domain"
                }
                runCatching { cm.getCookie(url) }.getOrNull()?.takeIf { it.isNotBlank() }
            }
            .joinToString("; ")
    }

    fun clearPortalCookies(portal: PortalType) {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        portal.cookieDomains.forEach { domain ->
            val url = if (domain.startsWith("http://") || domain.startsWith("https://")) {
                domain
            } else {
                "https://$domain"
            }
            val raw = runCatching { cm.getCookie(url) }.getOrNull().orEmpty()
            raw.split(';').forEach { entry ->
                val name = entry.substringBefore('=').trim()
                if (name.isNotEmpty()) {
                    cm.setCookie(url, "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/")
                }
            }
        }
        runCatching { cm.flush() }
    }
}
