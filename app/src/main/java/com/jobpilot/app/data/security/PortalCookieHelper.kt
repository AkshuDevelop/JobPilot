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

    /**
     * Pure JVM-testable helper generating cookie expiry headers for host, Secure,
     * and wildcard root domain (`Domain=.naukri.com`) variants so stubborn portal
     * cookies (e.g. Naukri, LinkedIn) actually clear.
     */
    fun buildExpiryCookieHeaders(name: String, domainHost: String): List<String> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return emptyList()
        val host = domainHost.removePrefix("https://").removePrefix("http://").substringBefore('/').trim().lowercase(Locale.US)
        val parts = host.split('.').filter { it.isNotBlank() }
        val rootDomain = if (parts.size >= 2) ".${parts.takeLast(2).joinToString(".")}" else ""
        val exp = "Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT"
        return buildList {
            add("$cleanName=; $exp; Path=/")
            add("$cleanName=; $exp; Path=/; Secure")
            add("$cleanName=; $exp; Path=/; Secure; HttpOnly")
            if (rootDomain.isNotBlank()) {
                add("$cleanName=; $exp; Path=/; Domain=$rootDomain")
                add("$cleanName=; $exp; Path=/; Domain=$rootDomain; Secure")
                add("$cleanName=; $exp; Path=/; Domain=$rootDomain; Secure; HttpOnly")
            }
        }
    }

    /**
     * Parses a user-pasted cookie header (`name=value; ...`) OR bare token value
     * (mapped to the portal's primary auth cookie name).
     */
    fun parseInjectedCookies(rawInput: String, primaryAuthCookieName: String): List<Pair<String, String>> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (!trimmed.contains('=')) {
            return if (primaryAuthCookieName.isNotBlank() && trimmed.length >= 4) {
                listOf(primaryAuthCookieName to trimmed)
            } else {
                emptyList()
            }
        }
        return trimmed.split(';')
            .mapNotNull { entry ->
                val idx = entry.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val name = entry.substring(0, idx).trim()
                val value = entry.substring(idx + 1).trim()
                if (name.isBlank() || value.isBlank()) null else name to value
            }
    }

    fun clearPortalStorageJs(): String =
        "(function(){try{localStorage.clear();sessionStorage.clear();}catch(e){}try{if(window.indexedDB&&indexedDB.databases){indexedDB.databases().then(function(dbs){dbs.forEach(function(db){if(db.name)indexedDB.deleteDatabase(db.name);});});}}catch(e){}return 'ok';})();"

    fun injectSessionCookie(portal: PortalType, rawCookieInput: String): Boolean {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return false
        val primaryName = portal.authCookieNames.firstOrNull().orEmpty()
        val pairs = parseInjectedCookies(rawCookieInput, primaryName)
        if (pairs.isEmpty()) return false
        cm.setAcceptCookie(true)
        portal.cookieDomains.forEach { domain ->
            val url = if (domain.startsWith("http://") || domain.startsWith("https://")) domain else "https://$domain"
            val host = url.removePrefix("https://").removePrefix("http://").substringBefore('/')
            val parts = host.split('.').filter { it.isNotBlank() }
            val rootDomain = if (parts.size >= 2) ".${parts.takeLast(2).joinToString(".")}" else ""
            pairs.forEach { (name, value) ->
                cm.setCookie(url, "$name=$value; Path=/; Secure")
                if (rootDomain.isNotBlank()) {
                    cm.setCookie(url, "$name=$value; Path=/; Domain=$rootDomain; Secure")
                }
            }
        }
        runCatching { cm.flush() }
        return checkPortalSession(portal, false) == PortalSessionStatus.SIGNED_IN
    }

    fun clearGoogleSessionCookies() {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        val googleDomains = listOf(
            "https://accounts.google.com",
            "https://www.google.com",
            "https://google.com",
            "https://myaccount.google.com"
        )
        googleDomains.forEach { url ->
            val raw = runCatching { cm.getCookie(url) }.getOrNull().orEmpty()
            val names = raw.split(';')
                .map { it.substringBefore('=').trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            names.addAll(listOf("SID", "HSID", "SSID", "APISID", "SAPISID", "__Secure-1PSID", "__Secure-3PSID", "LSID"))
            names.forEach { name ->
                buildExpiryCookieHeaders(name, url).forEach { header ->
                    cm.setCookie(url, header)
                }
            }
        }
        runCatching { cm.flush() }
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
            val names = raw.split(';')
                .map { it.substringBefore('=').trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            names.addAll(portal.authCookieNames)
            names.forEach { name ->
                buildExpiryCookieHeaders(name, url).forEach { header ->
                    cm.setCookie(url, header)
                }
            }
        }
        runCatching { cm.flush() }
    }
}
