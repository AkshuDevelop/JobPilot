package com.jobpilot

import android.app.Application
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesKey
import androidx.datastore.preferences.PreferenceDataStore
import androidx.datastore.preferences.PreferenceDataStoreFactory
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.jobpilot.ui.theme.AppearanceMode
import com.jobpilot.ui.theme.AppearanceModeKey
import com.jobpilot.ui.theme.APPEARANCE_MODE_KEY
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class JobPilotApplication : Application() {

    // DataStore for preferences (Appearance Mode, etc.)
    val dataStore: PreferenceDataStore by lazy {
        PreferenceDataStoreFactory.create(this, "jobpilot_prefs")
    }

    // EncryptedSharedPreferences for API Keys
    val encryptedPrefs by lazy {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            "jobpilot_secure_prefs",
            masterKeyAlias,
            this,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    companion object {
        const val GEMINI_API_KEY = "gemini_api_key"
        const val SERPER_API_KEY = "serper_api_key"
        const val GMAIL_OAUTH_TOKEN = "gmail_oauth_token"
        const val GMAIL_REFRESH_TOKEN = "gmail_refresh_token"
    }

    // Initialize DataStore with default appearance mode
    fun initializeDefaults() {
        CoroutineScope(Dispatchers.IO).launch {
            dataStore.edit { prefs ->
                if (!prefs.contains(AppearanceModeKey)) {
                    prefs[AppearanceModeKey] = AppearanceMode.SYSTEM
                }
            }
        }
    }

    // Secure API Key Storage
    fun saveGeminiApiKey(key: String) {
        CoroutineScope(Dispatchers.IO).launch {
            encryptedPrefs.edit().putString(GEMINI_API_KEY, key).apply()
        }
    }

    fun getGeminiApiKey(): String? {
        return encryptedPrefs.getString(GEMINI_API_KEY, null)
    }

    fun saveSerperApiKey(key: String) {
        CoroutineScope(Dispatchers.IO).launch {
            encryptedPrefs.edit().putString(SERPER_API_KEY, key).apply()
        }
    }

    fun getSerperApiKey(): String? {
        return encryptedPrefs.getString(SERPER_API_KEY, null)
    }

    fun saveGmailTokens(accessToken: String, refreshToken: String) {
        CoroutineScope(Dispatchers.IO).launch {
            encryptedPrefs.edit()
                .putString(GMAIL_OAUTH_TOKEN, accessToken)
                .putString(GMAIL_REFRESH_TOKEN, refreshToken)
                .apply()
        }
    }

    fun getGmailAccessToken(): String? {
        return encryptedPrefs.getString(GMAIL_OAUTH_TOKEN, null)
    }

    fun getGmailRefreshToken(): String? {
        return encryptedPrefs.getString(GMAIL_REFRESH_TOKEN, null)
    }

    fun clearGmailTokens() {
        CoroutineScope(Dispatchers.IO).launch {
            encryptedPrefs.edit()
                .remove(GMAIL_OAUTH_TOKEN)
                .remove(GMAIL_REFRESH_TOKEN)
                .apply()
        }
    }

    fun clearAllApiKeys() {
        CoroutineScope(Dispatchers.IO).launch {
            encryptedPrefs.edit().clear().apply()
        }
    }
}