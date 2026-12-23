package com.jobpilot

import android.content.Context
import com.jobpilot.data.network.GmailOAuthManager
import com.jobpilot.data.preferences.EncryptedPrefsVault
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GmailOAuthManagerTest {

    @Test
    fun `MIME building creates valid email structure`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val masterKeyAlias = androidx.security.crypto.MasterKeys.getOrCreate(androidx.security.crypto.MasterKeys.AES256_GCM_SPEC)
        val encryptedPrefs = androidx.security.crypto.EncryptedSharedPreferences.create(
            "test_prefs",
            masterKeyAlias,
            context,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        val vault = EncryptedPrefsVault(encryptedPrefs)
        vault.putString("gmail_account_email", "test@example.com")

        val gmailManager = spyk(GmailOAuthManager(context, vault))

        // Act - test MIME message creation via reflection
        val mimeMessage = createTestMimeMessage(gmailManager)

        // Assert
        assertEquals("test@example.com", mimeMessage.from[0].toString())
        assertEquals("recipient@example.com", mimeMessage.allRecipients[0].toString())
        assertEquals("Test Subject", mimeMessage.subject)
        assertTrue(mimeMessage.content.toString().contains("Test Body"))
    }

    @Test
    fun `daily cap enforcement`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val masterKeyAlias = androidx.security.crypto.MasterKeys.getOrCreate(androidx.security.crypto.MasterKeys.AES256_GCM_SPEC)
        val encryptedPrefs = androidx.security.crypto.EncryptedSharedPreferences.create(
            "test_prefs_2",
            masterKeyAlias,
            context,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        val vault = EncryptedPrefsVault(encryptedPrefs)
        
        val today = java.time.LocalDate.now().toString()
        // Set count to daily cap
        for (i in 1..GmailOAuthManager.DAILY_SEND_CAP) {
            vault.incrementDailyApplicationCount(today)
        }

        val gmailManager = GmailOAuthManager(context, vault)

        // Act - check remaining sends
        val remaining = gmailManager.getRemainingDailySends()

        // Assert
        assertEquals(0, remaining)
    }

    @Test
    fun `daily cap prevents sending when exceeded`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val masterKeyAlias = androidx.security.crypto.MasterKeys.getOrCreate(androidx.security.crypto.MasterKeys.AES256_GCM_SPEC)
        val encryptedPrefs = androidx.security.crypto.EncryptedSharedPreferences.create(
            "test_prefs_3",
            masterKeyAlias,
            context,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        val vault = EncryptedPrefsVault(encryptedPrefs)
        vault.putString("gmail_account_email", "test@example.com")
        vault.putGmailAccessToken("valid-token")
        
        val today = java.time.LocalDate.now().toString()
        // Set count to daily cap
        for (i in 1..GmailOAuthManager.DAILY_SEND_CAP) {
            vault.incrementDailyApplicationCount(today)
        }

        val gmailManager = GmailOAuthManager(context, vault)

        // Act - try to send when at cap
        val result = gmailManager.sendEmail(
            to = "recipient@example.com",
            subject = "Test",
            body = "Test body"
        )

        // Assert
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("Daily send cap reached") == true)
    }

    @Test
    fun `scope validation includes required Gmail scopes`() {
        // Verify the required scopes are defined
        assertTrue(GmailOAuthManager.SCOPE_GMAIL_SEND.contains("gmail.send"))
        assertTrue(GmailOAuthManager.SCOPE_GMAIL_COMPOSE.contains("gmail.compose"))
        assertTrue(GmailOAuthManager.SCOPE_GMAIL_MODIFY.contains("gmail.modify"))
    }

    @Test
    fun `disconnect clears all Gmail data`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val masterKeyAlias = androidx.security.crypto.MasterKeys.getOrCreate(androidx.security.crypto.MasterKeys.AES256_GCM_SPEC)
        val encryptedPrefs = androidx.security.crypto.EncryptedSharedPreferences.create(
            "test_prefs_4",
            masterKeyAlias,
            context,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        val vault = EncryptedPrefsVault(encryptedPrefs)
        vault.putString("gmail_account_email", "test@example.com")
        vault.putGmailAccessToken("access-token")
        vault.putGmailRefreshToken("refresh-token")
        vault.putGmailTokenExpiry(1234567890L)

        val gmailManager = GmailOAuthManager(context, vault)

        // Act
        gmailManager.disconnect()

        // Assert
        assertFalse(gmailManager.isGmailConnected())
        assertEquals("", vault.getString("gmail_account_email"))
        assertNull(vault.getGmailAccessToken())
        assertNull(vault.getGmailRefreshToken())
        assertEquals(0L, vault.getGmailTokenExpiry())
    }

    @Test
    fun `get daily send count`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val masterKeyAlias = androidx.security.crypto.MasterKeys.getOrCreate(androidx.security.crypto.MasterKeys.AES256_GCM_SPEC)
        val encryptedPrefs = androidx.security.crypto.EncryptedSharedPreferences.create(
            "test_prefs_5",
            masterKeyAlias,
            context,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        val vault = EncryptedPrefsVault(encryptedPrefs)
        
        val today = java.time.LocalDate.now().toString()
        vault.putDailyApplicationCount(today, 5)

        val gmailManager = GmailOAuthManager(context, vault)

        // Act
        val count = gmailManager.getDailySendCount()

        // Assert
        assertEquals(5, count)
    }

    // Helper to create MIME message via reflection
    private fun createTestMimeMessage(gmailManager: GmailOAuthManager): javax.mail.internet.MimeMessage {
        // Use reflection to access private method
        val method = GmailOAuthManager::class.java.getDeclaredMethod("createMimeMessage", 
            String::class.java, String::class.java, String::class.java, String::class.java)
        method.isAccessible = true
        return method.invoke(gmailManager, "recipient@example.com", "Test Subject", "Test Body", "Test Name") as javax.mail.internet.MimeMessage
    }
}