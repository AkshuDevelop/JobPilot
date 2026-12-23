package com.jobpilot.data.prefs

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import java.security.GeneralSecurityException
import javax.crypto.SecretKey

class EncryptedPrefsVault(private val context: Context) {
    
    private val masterKey: SecretKey by lazy {
        try {
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
        } catch (e: GeneralSecurityException) {
            throw RuntimeException("Failed to create MasterKey", e)
        } catch (e: java.io.IOException) {
            throw RuntimeException("Failed to create MasterKey", e)
        }
    }
    
    private val encryptedPrefs by lazy {
        try {
            EncryptedSharedPreferences.create(
                "jobpilot_secure_prefs",
                masterKey,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: GeneralSecurityException) {
            throw RuntimeException("Failed to create EncryptedSharedPreferences", e)
        } catch (e: java.io.IOException) {
            throw RuntimeException("Failed to create EncryptedSharedPreferences", e)
        }
    }
    
    private val gson = Gson()
    
    // API Keys
    fun putGeminiApiKey(apiKey: String) {
        encryptedPrefs.edit().putString("gemini_api_key", apiKey).apply()
    }
    
    fun getGeminiApiKey(): String? {
        return encryptedPrefs.getString("gemini_api_key", null)
    }
    
    fun putSerperApiKey(apiKey: String) {
        encryptedPrefs.edit().putString("serper_api_key", apiKey).apply()
    }
    
    fun getSerperApiKey(): String? {
        return encryptedPrefs.getString("serper_api_key", null)
    }
    
    // Gmail OAuth Tokens
    fun putGmailRefreshToken(refreshToken: String) {
        encryptedPrefs.edit().putString("gmail_refresh_token", refreshToken).apply()
    }
    
    fun getGmailRefreshToken(): String? {
        return encryptedPrefs.getString("gmail_refresh_token", null)
    }
    
    fun putGmailAccessToken(accessToken: String, expiresIn: Long) {
        val expiry = System.currentTimeMillis() + (expiresIn * 1000) - 60000 // 1 min buffer
        encryptedPrefs.edit()
            .putString("gmail_access_token", accessToken)
            .putLong("gmail_access_token_expiry", expiry)
            .apply()
    }
    
    fun getGmailAccessToken(): String? {
        val expiry = encryptedPrefs.getLong("gmail_access_token_expiry", 0)
        if (System.currentTimeMillis() < expiry) {
            return encryptedPrefs.getString("gmail_access_token", null)
        }
        return null
    }
    
    fun clearGmailAccessToken() {
        encryptedPrefs.edit()
            .remove("gmail_access_token")
            .remove("gmail_access_token_expiry")
            .apply()
    }
    
    // Daily apply cap
    fun putDailyApplyCap(cap: Int) {
        encryptedPrefs.edit().putInt("daily_apply_cap", cap).apply()
    }
    
    fun getDailyApplyCap(): Int {
        return encryptedPrefs.getInt("daily_apply_cap", 25)
    }
    
    fun putDailyApplyCount(count: Int, date: Long) {
        val key = "daily_apply_count_$date"
        encryptedPrefs.edit().putInt(key, count).apply()
    }
    
    fun getDailyApplyCount(date: Long): Int {
        val key = "daily_apply_count_$date"
        return encryptedPrefs.getInt(key, 0)
    }
    
    fun incrementDailyApplyCount(date: Long): Int {
        val current = getDailyApplyCount(date) + 1
        putDailyApplyCount(current, date)
        return current
    }
    
    // Generic secure storage
    fun <T> putObject(key: String, value: T) {
        val json = gson.toJson(value)
        encryptedPrefs.edit().putString(key, json).apply()
    }
    
    fun <T> getObject(key: String, clazz: Class<T>): T? {
        val json = encryptedPrefs.getString(key, null)
        return json?.let { gson.fromJson(it, clazz) }
    }
    
    fun remove(key: String) {
        encryptedPrefs.edit().remove(key).apply()
    }
    
    fun clearAll() {
        encryptedPrefs.edit().clear().apply()
    }
}