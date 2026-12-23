package com.jobpilot.automation.gmail

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential
import com.google.api.client.googleapis.auth.oauth2.GoogleRefreshTokenRequest
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.gmail.Gmail
import com.google.api.services.gmail.model.Message
import com.jobpilot.data.prefs.EncryptedPrefsVault
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.Properties
import java.util.concurrent.TimeUnit
import javax.activation.DataHandler
import javax.activation.DataSource
import javax.mail.Session
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart
import javax.mail.util.ByteArrayDataSource

class GmailOAuthManager(
    private val context: Context,
    private val activity: Activity
) {
    
    private val vault = EncryptedPrefsVault(context)
    private val gson = com.google.gson.Gson()
    
    private val SCOPES = listOf("https://www.googleapis.com/auth/gmail.send")
    private val TOKEN_URL = "https://oauth2.googleapis.com/token"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
    
    private var googleSignInClient: GoogleSignInClient? = null
    private var signInCallback: ((Result<GoogleSignInAccount>) -> Unit)? = null
    
    init {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestScopes(*SCOPES.toTypedArray())
            .requestServerAuthCode(getClientId(), true)
            .build()
        googleSignInClient = GoogleSignIn.getClient(activity, gso)
    }
    
    private fun getClientId(): String {
        // In production, load from secure config
        return context.getString(context.resources.getIdentifier("google_client_id", "string", context.packageName))
    }
    
    private fun getClientSecret(): String {
        return context.getString(context.resources.getIdentifier("google_client_secret", "string", context.packageName))
    }
    
    fun isSignedIn(): Boolean {
        val account = GoogleSignIn.getLastSignedInAccount(activity)
        return account != null && vault.getGmailRefreshToken() != null
    }
    
    fun signIn(callback: (Result<GoogleSignInAccount>) -> Unit) {
        signInCallback = callback
        val signInIntent = googleSignInClient?.signInIntent
        if (signInIntent != null) {
            activity.startActivityForResult(signInIntent, RC_SIGN_IN)
        }
    }
    
    fun handleSignInResult(data: Intent?): Boolean {
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        return try {
            val account = task.getResult(ApiException::class.java)
            exchangeAuthCodeForTokens(account.serverAuthCode!!)
            signInCallback?.invoke(Result.success(account))
            true
        } catch (e: ApiException) {
            signInCallback?.invoke(Result.failure(e))
            false
        }
    }
    
    private fun exchangeAuthCodeForTokens(authCode: String) {
        try {
            val transport = NetHttpTransport()
            val jsonFactory = GsonFactory.getDefaultInstance()
            
            val tokenResponse = GoogleAuthorizationCodeTokenRequest(transport, jsonFactory, getClientId(), getClientSecret(), authCode, "")
                .execute()
            
            val accessToken = tokenResponse.accessToken
            val refreshToken = tokenResponse.refreshToken
            val expiresIn = tokenResponse.expiresInSeconds?.toLong() ?: 3600
            
            if (refreshToken != null) {
                vault.putGmailRefreshToken(refreshToken)
            }
            vault.putGmailAccessToken(accessToken, expiresIn)
            
        } catch (e: Exception) {
            throw RuntimeException("Failed to exchange auth code for tokens", e)
        }
    }
    
    private fun refreshAccessToken(): String {
        val refreshToken = vault.getGmailRefreshToken()
            ?: throw IllegalStateException("No refresh token available. User must sign in again.")
        
        try {
            val transport = NetHttpTransport()
            val jsonFactory = GsonFactory.getDefaultInstance()
            
            val tokenResponse = GoogleRefreshTokenRequest(transport, jsonFactory, refreshToken, getClientId(), getClientSecret())
                .execute()
            
            val accessToken = tokenResponse.accessToken
            val expiresIn = tokenResponse.expiresInSeconds?.toLong() ?: 3600
            
            vault.putGmailAccessToken(accessToken, expiresIn)
            return accessToken
            
        } catch (e: Exception) {
            vault.clearGmailAccessToken()
            throw RuntimeException("Failed to refresh access token. User must sign in again.", e)
        }
    }
    
    fun getValidAccessToken(): String {
        val cached = vault.getGmailAccessToken()
        return cached ?: refreshAccessToken()
    }
    
    @Throws(Exception::class)
    fun sendEmail(
        to: String,
        subject: String,
        bodyText: String,
        bodyHtml: String? = null,
        attachment: Attachment? = null,
        isReferral: Boolean = false
    ): String {
        // Check daily cap
        val today = System.currentTimeMillis() / (24 * 60 * 60 * 1000)
        val dailyCap = vault.getDailyApplyCap()
        val currentCount = vault.getDailyApplyCount(today)
        
        if (currentCount >= dailyCap) {
            throw DailyCapExceededException("Daily apply cap ($dailyCap) exceeded")
        }
        
        // For referral emails, require explicit approval (handled by caller)
        if (isReferral) {
            // Caller must have obtained user approval before calling this
        }
        
        val accessToken = getValidAccessToken()
        
        val mimeMessage = buildMimeMessage(to, subject, bodyText, bodyHtml, attachment)
        val rawMessage = encodeMimeMessage(mimeMessage)
        
        val gmailMessage = Message().setRaw(rawMessage)
        
        // Send via Gmail API
        val transport = NetHttpTransport()
        val jsonFactory = GsonFactory.getDefaultInstance()
        val credential = GoogleCredential().setAccessToken(accessToken)
        val gmailService = Gmail.Builder(transport, jsonFactory, credential)
            .setApplicationName("JobPilot")
            .build()
        
        val sentMessage = gmailService.users().messages().send("me", gmailMessage).execute()
        
        // Increment daily count
        vault.incrementDailyApplyCount(today)
        
        return sentMessage.id!!
    }
    
    private fun buildMimeMessage(
        to: String,
        subject: String,
        bodyText: String,
        bodyHtml: String?,
        attachment: Attachment?
    ): MimeMessage {
        val session = Session.getInstance(Properties())
        val message = MimeMessage(session)
        
        message.setFrom(InternetAddress("me"))
        message.setRecipients(javax.mail.Message.RecipientType.TO, to)
        message.setSubject(subject, "UTF-8")
        
        val multipart = MimeMultipart("mixed")
        
        // Text/HTML body
        val bodyPart = MimeBodyPart()
        if (bodyHtml != null && bodyHtml.isNotBlank()) {
            val altMultipart = MimeMultipart("alternative")
            val textPart = MimeBodyPart()
            textPart.setText(bodyText, "UTF-8")
            val htmlPart = MimeBodyPart()
            htmlPart.setContent(bodyHtml, "text/html; charset=UTF-8")
            altMultipart.addBodyPart(textPart)
            altMultipart.addBodyPart(htmlPart)
            bodyPart.setContent(altMultipart)
        } else {
            bodyPart.setText(bodyText, "UTF-8")
        }
        multipart.addBodyPart(bodyPart)
        
        // Attachment
        attachment?.let { att ->
            val attPart = MimeBodyPart()
            val dataSource = ByteArrayDataSource(att.data, att.mimeType)
            attPart.setDataHandler(DataHandler(dataSource))
            attPart.setFileName(att.fileName)
            attPart.setDisposition(javax.mail.Part.ATTACHMENT)
            multipart.addBodyPart(attPart)
        }
        
        message.setContent(multipart)
        return message
    }
    
    private fun encodeMimeMessage(mimeMessage: MimeMessage): String {
        val baos = ByteArrayOutputStream()
        mimeMessage.writeTo(baos)
        val bytes = baos.toByteArray()
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
    
    fun signOut() {
        googleSignInClient?.signOut()
        vault.remove("gmail_refresh_token")
        vault.clearGmailAccessToken()
    }
    
    fun getDailyApplyCount(): Int {
        val today = System.currentTimeMillis() / (24 * 60 * 60 * 1000)
        return vault.getDailyApplyCount(today)
    }
    
    fun getDailyApplyCap(): Int {
        return vault.getDailyApplyCap()
    }
    
    fun setDailyApplyCap(cap: Int) {
        vault.putDailyApplyCap(cap)
    }
    
    companion object {
        const val RC_SIGN_IN = 9001
    }
    
    data class Attachment(
        val data: ByteArray,
        val mimeType: String,
        val fileName: String
    )
    
    class DailyCapExceededException(message: String) : Exception(message)
    
    sealed class Result<out T> {
        data class Success<out T>(val value: T) : Result<T>()
        data class Failure(val exception: Exception) : Result<Nothing>()
    }
}