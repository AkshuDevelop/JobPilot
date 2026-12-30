package com.jobpilot.app.automation

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.jobpilot.app.data.security.SecureKeyVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest

/**
 * Manages Gmail OAuth sign-in using `gmail.send` and `gmail.readonly` scopes.
 * `gmail.send` powers outreach sending; `gmail.readonly` enables local reply and
 * platform alert tracking (Inbox + Spam). No delete or modify permissions are requested.
 */
@Suppress("DEPRECATION")
class GmailAuthManager(
    private val context: Context,
    private val keyVault: SecureKeyVault
) {
    private val sendScope = Scope(GMAIL_SEND_SCOPE)
    private val readonlyScope = Scope(GMAIL_READONLY_SCOPE)

    private fun buildClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(sendScope, readonlyScope)
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    fun getSignInIntent(): Intent = buildClient().signInIntent

    fun handleSignInResult(intent: Intent?): Result<String> {
        return try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(intent)
            val account: GoogleSignInAccount = task.getResult(ApiException::class.java)
            val email = account.email?.trim().orEmpty()
            if (email.isBlank()) {
                return Result.failure(IOException("Google Sign-In succeeded but returned no email address."))
            }
            keyVault.gmailAccountEmail = email
            Result.success(email)
        } catch (e: ApiException) {
            val sha1Hint = getAppSigningSha1()
            val msg = when (e.statusCode) {
                7 -> "Network error during Google Sign-In (code 7). Check your internet connection and retry."
                10 -> "Google OAuth DEVELOPER_ERROR (10): register package '${context.packageName}' with SHA-1 '$sha1Hint' in Google Cloud Console and enable the Gmail API."
                12500 -> "Google Sign-In failed (12500). Verify OAuth consent screen test users, Gmail API enablement, and SHA-1 '$sha1Hint'."
                12501 -> "Google Sign-In was cancelled."
                else -> "Google Sign-In failed (code ${e.statusCode}): ${e.message ?: "unknown error"}"
            }
            Result.failure(IOException(msg, e))
        } catch (e: Exception) {
            Result.failure(IOException("Google Sign-In error: ${e.message ?: e::class.java.simpleName}", e))
        }
    }

    fun signOut() {
        runCatching { buildClient().signOut() }
        keyVault.gmailAccountEmail = ""
    }

    /**
     * Fetches an OAuth2 access token scoped strictly to `gmail.send` on `Dispatchers.IO`.
     */
    suspend fun fetchAccessToken(): Result<String> = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)?.account
            ?: return@withContext Result.failure(
                IllegalStateException("Gmail is not connected. Connect your account in Profile -> BYO Engine -> Gmail OAuth.")
            )

        try {
            val token = GoogleAuthUtil.getToken(context, account, "oauth2:$GMAIL_SEND_SCOPE")
            if (token.isNullOrBlank()) {
                Result.failure(IOException("Received empty OAuth token from Google."))
            } else {
                Result.success(token)
            }
        } catch (e: UserRecoverableAuthException) {
            Result.failure(
                IOException("Gmail send permission needs re-authorization. Disconnect and reconnect Gmail in Profile.", e)
            )
        } catch (e: GoogleAuthException) {
            Result.failure(
                IOException("Google Auth error: ${e.message ?: "check OAuth SHA-1 & Gmail API enablement"}", e)
            )
        } catch (e: IOException) {
            Result.failure(IOException("Network error acquiring Gmail token: ${e.message}", e))
        }
    }

    /**
     * Returns true when the currently signed-in Google account has granted `gmail.readonly`.
     */
    fun hasReadonlyScopeGranted(): Boolean {
        val account = runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull()
            ?: return false
        return runCatching { GoogleSignIn.hasPermissions(account, readonlyScope) }.getOrDefault(false)
    }

    /**
     * Fetches an OAuth2 access token scoped strictly to `gmail.readonly` on `Dispatchers.IO`.
     * Returns actionable re-authorization guidance when the scope has not been granted.
     */
    suspend fun fetchReadonlyAccessToken(): Result<String> = withContext(Dispatchers.IO) {
        val signedIn = GoogleSignIn.getLastSignedInAccount(context)
        val account = signedIn?.account
            ?: return@withContext Result.failure(
                IllegalStateException("Gmail is not connected. Connect your account in Profile -> BYO Engine -> Gmail OAuth to enable reply tracking.")
            )

        if (!GoogleSignIn.hasPermissions(signedIn, readonlyScope)) {
            return@withContext Result.failure(
                IllegalStateException("Gmail readonly permission is not granted yet. Disconnect and reconnect Gmail in Profile -> BYO Engine -> Gmail OAuth to enable reply and platform alert tracking.")
            )
        }

        try {
            val token = GoogleAuthUtil.getToken(context, account, "oauth2:$GMAIL_READONLY_SCOPE")
            if (token.isNullOrBlank()) {
                Result.failure(IOException("Received empty readonly OAuth token from Google. Reconnect Gmail in Profile and retry."))
            } else {
                Result.success(token)
            }
        } catch (e: UserRecoverableAuthException) {
            Result.failure(
                IOException("Gmail readonly permission needs re-authorization. Disconnect and reconnect Gmail in Profile -> BYO Engine -> Gmail OAuth.", e)
            )
        } catch (e: GoogleAuthException) {
            Result.failure(
                IOException("Google Auth readonly error: ${e.message ?: "reconnect Gmail in Profile and verify Gmail API is enabled"}", e)
            )
        } catch (e: IOException) {
            Result.failure(IOException("Network error acquiring Gmail readonly token: ${e.message}", e))
        }
    }

    /**
     * Computes this APK's live signing certificate SHA-1 fingerprint (colon-separated uppercase hex)
     * so users can copy the exact value into Google Cloud Console for Android OAuth setup.
     */
    fun getAppSigningSha1(): String {
        return runCatching {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return "Unavailable"
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrElse { "Unavailable" }
    }

    companion object {
        const val GMAIL_SEND_SCOPE = "https://www.googleapis.com/auth/gmail.send"
        const val GMAIL_READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
    }
}
