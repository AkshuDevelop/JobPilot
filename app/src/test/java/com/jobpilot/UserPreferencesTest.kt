package com.jobpilot

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.rxjava3.RxDataStore
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder
import com.jobpilot.data.preferences.UserPreferencesRepository
import com.jobpilot.ui.theme.AppearanceMode
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UserPreferencesTest {

    @Test
    fun `DataStore persistence - appearance mode`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val dataStoreBuilder = RxPreferenceDataStoreBuilder(context, "test_prefs")
        val repository = UserPreferencesRepository(dataStoreBuilder)

        // Act
        repository.setAppearanceMode(AppearanceMode.DARK).await()

        // Assert
        val mode = repository.getAppearanceMode().await()
        assertEquals(AppearanceMode.DARK, mode)
    }

    @Test
    fun `DataStore persistence - daily scan enabled`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val dataStoreBuilder = RxPreferenceDataStoreBuilder(context, "test_prefs_2")
        val repository = UserPreferencesRepository(dataStoreBuilder)

        // Act
        repository.setDailyScanEnabled(false).await()

        // Assert
        val enabled = repository.getDailyScanEnabled().await()
        assertEquals(false, enabled)
    }

    @Test
    fun `DataStore persistence - notifications enabled`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val dataStoreBuilder = RxPreferenceDataStoreBuilder(context, "test_prefs_3")
        val repository = UserPreferencesRepository(dataStoreBuilder)

        // Act
        repository.setNotificationsEnabled(false).await()

        // Assert
        val enabled = repository.getNotificationsEnabled().await()
        assertEquals(false, enabled)
    }

    @Test
    fun `DataStore persistence - daily application cap`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val dataStoreBuilder = RxPreferenceDataStoreBuilder(context, "test_prefs_4")
        val repository = UserPreferencesRepository(dataStoreBuilder)

        // Act
        repository.setDailyApplicationCap(15).await()

        // Assert
        val cap = repository.getDailyApplicationCap().await()
        assertEquals(15, cap)
    }

    @Test
    fun `AppearanceMode enum values`() = runBlocking {
        // Verify all enum values exist
        assertEquals(3, AppearanceMode.values().size)
        assertTrue(AppearanceMode.values().contains(AppearanceMode.LIGHT))
        assertTrue(AppearanceMode.values().contains(AppearanceMode.DARK))
        assertTrue(AppearanceMode.values().contains(AppearanceMode.SYSTEM))
    }

    @Test
    fun `AppearanceMode resolve to boolean`() = runBlocking {
        // Test the resolveToBoolean logic
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val dataStoreBuilder = RxPreferenceDataStoreBuilder(context, "test_prefs_5")
        val repository = UserPreferencesRepository(dataStoreBuilder)

        // Set to LIGHT
        repository.setAppearanceMode(AppearanceMode.LIGHT).await()
        var viewModel = com.jobpilot.ui.theme.AppearanceViewModel(dataStoreBuilder.build())
        assertEquals(false, viewModel.resolveToBoolean(true)) // Light overrides system dark
        assertEquals(false, viewModel.resolveToBoolean(false))

        // Set to DARK
        repository.setAppearanceMode(AppearanceMode.DARK).await()
        viewModel = com.jobpilot.ui.theme.AppearanceViewModel(dataStoreBuilder.build())
        assertEquals(true, viewModel.resolveToBoolean(true))
        assertEquals(true, viewModel.resolveToBoolean(false))

        // Set to SYSTEM
        repository.setAppearanceMode(AppearanceMode.SYSTEM).await()
        viewModel = com.jobpilot.ui.theme.AppearanceViewModel(dataStoreBuilder.build())
        assertEquals(true, viewModel.resolveToBoolean(true)) // Follows system
        assertEquals(false, viewModel.resolveToBoolean(false)) // Follows system
    }

    @Test
    fun `default values when not set`() = runBlocking {
        // Arrange
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val dataStoreBuilder = RxPreferenceDataStoreBuilder(context, "test_prefs_6")
        val repository = UserPreferencesRepository(dataStoreBuilder)

        // Act - get values without setting them first
        val appearanceMode = repository.getAppearanceMode().await()
        val dailyScanEnabled = repository.getDailyScanEnabled().await()
        val notificationsEnabled = repository.getNotificationsEnabled().await()
        val dailyCap = repository.getDailyApplicationCap().await()

        // Assert - should return defaults
        assertEquals(AppearanceMode.SYSTEM, appearanceMode)
        assertEquals(true, dailyScanEnabled)
        assertEquals(true, notificationsEnabled)
        assertEquals(20, dailyCap)
    }
}