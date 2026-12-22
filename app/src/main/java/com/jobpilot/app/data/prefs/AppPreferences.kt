package com.jobpilot.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jobpilot.app.data.model.AppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Context.jobPilotDataStore: DataStore<Preferences> by preferencesDataStore(name = "jobpilot_prefs")

data class UserSettings(
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val remoteOnly: Boolean = false,
    val ncrOnly: Boolean = false,
    val dailyEmailCap: Int = DEFAULT_DAILY_EMAIL_CAP,
    val emailsSentToday: Int = 0,
    val lastEmailResetDay: String = currentDayString(),
    val autoScanEnabled: Boolean = true,
    val targetRoles: String = DEFAULT_TARGET_ROLES,
    val minMatchScore: Int = DEFAULT_MIN_MATCH_SCORE
) {
    companion object {
        const val DEFAULT_DAILY_EMAIL_CAP = 25
        const val DEFAULT_TARGET_ROLES = "Android Developer, Software Engineer Intern, AI ML Intern"
        const val DEFAULT_MIN_MATCH_SCORE = 60

        fun currentDayString(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}

class AppPreferences(private val context: Context) {
    private val dataStore: DataStore<Preferences> = context.applicationContext.jobPilotDataStore

    val settings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val today = UserSettings.currentDayString()
            val storedDay = prefs[KEY_LAST_EMAIL_RESET_DAY] ?: today
            val sentToday = if (storedDay == today) {
                prefs[KEY_EMAILS_SENT_TODAY] ?: 0
            } else {
                0
            }

            UserSettings(
                appearanceMode = AppearanceMode.fromString(prefs[KEY_APPEARANCE_MODE]),
                remoteOnly = prefs[KEY_REMOTE_ONLY] ?: false,
                ncrOnly = prefs[KEY_NCR_ONLY] ?: false,
                dailyEmailCap = (prefs[KEY_DAILY_EMAIL_CAP] ?: UserSettings.DEFAULT_DAILY_EMAIL_CAP).coerceIn(1, 200),
                emailsSentToday = sentToday.coerceAtLeast(0),
                lastEmailResetDay = today,
                autoScanEnabled = prefs[KEY_AUTO_SCAN_ENABLED] ?: true,
                targetRoles = prefs[KEY_TARGET_ROLES]?.takeIf { it.isNotBlank() }
                    ?: UserSettings.DEFAULT_TARGET_ROLES,
                minMatchScore = (prefs[KEY_MIN_MATCH_SCORE] ?: UserSettings.DEFAULT_MIN_MATCH_SCORE).coerceIn(0, 100)
            )
        }

    suspend fun getSettingsSnapshot(): UserSettings = settings.first()

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        dataStore.edit { it[KEY_APPEARANCE_MODE] = mode.name }
    }

    suspend fun setRemoteOnly(enabled: Boolean) {
        dataStore.edit { it[KEY_REMOTE_ONLY] = enabled }
    }

    suspend fun setNcrOnly(enabled: Boolean) {
        dataStore.edit { it[KEY_NCR_ONLY] = enabled }
    }

    suspend fun setDailyEmailCap(cap: Int) {
        dataStore.edit { it[KEY_DAILY_EMAIL_CAP] = cap.coerceIn(1, 200) }
    }

    suspend fun setAutoScanEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_SCAN_ENABLED] = enabled }
    }

    suspend fun setTargetRoles(roles: String) {
        dataStore.edit { it[KEY_TARGET_ROLES] = roles.trim() }
    }

    suspend fun setMinMatchScore(score: Int) {
        dataStore.edit { it[KEY_MIN_MATCH_SCORE] = score.coerceIn(0, 100) }
    }

    /**
     * Increments the daily sent email counter, automatically resetting to 1
     * if the local calendar day has rolled over.
     */
    suspend fun incrementEmailsSentToday(): Int {
        var newCount = 0
        val today = UserSettings.currentDayString()
        dataStore.edit { prefs ->
            val storedDay = prefs[KEY_LAST_EMAIL_RESET_DAY]
            val current = if (storedDay == today) prefs[KEY_EMAILS_SENT_TODAY] ?: 0 else 0
            newCount = current + 1
            prefs[KEY_LAST_EMAIL_RESET_DAY] = today
            prefs[KEY_EMAILS_SENT_TODAY] = newCount
        }
        return newCount
    }

    suspend fun resetEmailCounterIfNewDay() {
        val today = UserSettings.currentDayString()
        dataStore.edit { prefs ->
            if (prefs[KEY_LAST_EMAIL_RESET_DAY] != today) {
                prefs[KEY_LAST_EMAIL_RESET_DAY] = today
                prefs[KEY_EMAILS_SENT_TODAY] = 0
            }
        }
    }

    companion object {
        private val KEY_APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        private val KEY_REMOTE_ONLY = booleanPreferencesKey("remote_only")
        private val KEY_NCR_ONLY = booleanPreferencesKey("ncr_only")
        private val KEY_DAILY_EMAIL_CAP = intPreferencesKey("daily_email_cap")
        private val KEY_EMAILS_SENT_TODAY = intPreferencesKey("emails_sent_today")
        private val KEY_LAST_EMAIL_RESET_DAY = stringPreferencesKey("last_email_reset_day")
        private val KEY_AUTO_SCAN_ENABLED = booleanPreferencesKey("auto_scan_enabled")
        private val KEY_TARGET_ROLES = stringPreferencesKey("target_roles")
        private val KEY_MIN_MATCH_SCORE = intPreferencesKey("min_match_score")
    }
}
