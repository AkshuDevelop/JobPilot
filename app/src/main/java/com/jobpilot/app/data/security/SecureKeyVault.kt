package com.jobpilot.app.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class KeyVaultStatus(
    val hasGeminiKey: Boolean = false,
    val hasNvidiaKey: Boolean = false,
    val hasSerperKey: Boolean = false,
    val hasApolloKey: Boolean = false,
    val hasHunterKey: Boolean = false,
    val gmailConnected: Boolean = false,
    val gmailEmail: String = ""
)

class SecureKeyVault(context: Context) {
    private val prefs: SharedPreferences = createEncryptedPrefs(context.applicationContext)

    private val _status = MutableStateFlow(readStatus())
    val status: StateFlow<KeyVaultStatus> = _status.asStateFlow()

    var geminiApiKey: String
        get() = prefs.getString(KEY_GEMINI_API, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_GEMINI_API, value.trim()).apply()
            refreshStatus()
        }

    var nvidiaApiKey: String
        get() = prefs.getString(KEY_NVIDIA_API, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_NVIDIA_API, value.trim()).apply()
            refreshStatus()
        }

    var serperApiKey: String
        get() = prefs.getString(KEY_SERPER_API, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_SERPER_API, value.trim()).apply()
            refreshStatus()
        }

    var apolloApiKey: String
        get() = prefs.getString(KEY_APOLLO_API, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_APOLLO_API, value.trim()).apply()
            refreshStatus()
        }

    var hunterApiKey: String
        get() = prefs.getString(KEY_HUNTER_API, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_HUNTER_API, value.trim()).apply()
            refreshStatus()
        }

    var gmailClientId: String
        get() = prefs.getString(KEY_GMAIL_CLIENT_ID, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_GMAIL_CLIENT_ID, value.trim()).apply()
            refreshStatus()
        }

    var gmailAccountEmail: String
        get() = prefs.getString(KEY_GMAIL_ACCOUNT_EMAIL, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_GMAIL_ACCOUNT_EMAIL, value.trim()).apply()
            refreshStatus()
        }

    fun hasGeminiKey(): Boolean = geminiApiKey.isNotBlank()

    fun hasNvidiaKey(): Boolean = nvidiaApiKey.isNotBlank()

    fun hasSerperKey(): Boolean = serperApiKey.isNotBlank()

    fun hasApolloKey(): Boolean = apolloApiKey.isNotBlank()

    fun hasHunterKey(): Boolean = hunterApiKey.isNotBlank()

    fun isGmailConnected(): Boolean = gmailAccountEmail.isNotBlank()

    fun clearGmailAccount() {
        prefs.edit().remove(KEY_GMAIL_ACCOUNT_EMAIL).apply()
        refreshStatus()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        refreshStatus()
    }

    private fun readStatus(): KeyVaultStatus {
        val email = prefs.getString(KEY_GMAIL_ACCOUNT_EMAIL, "").orEmpty().trim()
        return KeyVaultStatus(
            hasGeminiKey = !prefs.getString(KEY_GEMINI_API, "").isNullOrBlank(),
            hasNvidiaKey = !prefs.getString(KEY_NVIDIA_API, "").isNullOrBlank(),
            hasSerperKey = !prefs.getString(KEY_SERPER_API, "").isNullOrBlank(),
            hasApolloKey = !prefs.getString(KEY_APOLLO_API, "").isNullOrBlank(),
            hasHunterKey = !prefs.getString(KEY_HUNTER_API, "").isNullOrBlank(),
            gmailConnected = email.isNotBlank(),
            gmailEmail = email
        )
    }

    private fun refreshStatus() {
        _status.value = readStatus()
    }

    companion object {
        private const val PREFS_FILE = "jobpilot_secure_vault"
        private const val KEY_GEMINI_API = "gemini_api_key"
        private const val KEY_NVIDIA_API = "nvidia_api_key"
        private const val KEY_SERPER_API = "serper_api_key"
        private const val KEY_APOLLO_API = "apollo_api_key"
        private const val KEY_HUNTER_API = "hunter_api_key"
        private const val KEY_GMAIL_CLIENT_ID = "gmail_client_id"
        private const val KEY_GMAIL_ACCOUNT_EMAIL = "gmail_account_email"

        private fun createEncryptedPrefs(context: Context): SharedPreferences {
            return runCatching {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()

                EncryptedSharedPreferences.create(
                    context,
                    PREFS_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }.getOrElse {
                // Fallback if Android Keystore gets invalidated after backup/restore on a device.
                context.getSharedPreferences(PREFS_FILE + "_fallback", Context.MODE_PRIVATE)
            }
        }
    }
}
