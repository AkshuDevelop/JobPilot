package com.jobpilot.app.automation

import android.content.Context
import android.content.Intent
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

/**
 * Manages Gmail OAuth sign-in using strictly the `gmail.send` scope ONLY.
 * No inbox read, delete, or modify permissions are ever requested.
 */
@Suppress("DEPRECATION")
class GmailAuthManager(
    private val context: Context,
    private val keyVault: SecureKeyVault
) {
    private val sendScope = Scope(GMAIL_SEND_SCOPE)

    private fun buildClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(sendScope)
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
            val msg = when (e.statusCode) {
                10 -> "Google OAuth is not configured for this build's SHA-1 fingerprint (DEVELOPER_ERROR 10). Register the app's package name & SHA-1 in Google Cloud Console with Gmail API enabled."
                12500 -> "Google Sign-In failed (12500). Verify Google Cloud OAuth consent screen & SHA-1 setup."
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

    companion object {
        const val GMAIL_SEND_SCOPE = "https://www.googleapis.com/auth/gmail.send"
    }
}
