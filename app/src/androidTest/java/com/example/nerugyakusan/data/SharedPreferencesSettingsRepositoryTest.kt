package com.example.nerugyakusan.data

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.example.nerugyakusan.domain.AppNotificationState
import com.example.nerugyakusan.domain.AppUsageRule
import com.example.nerugyakusan.domain.DateWakeTime
import com.example.nerugyakusan.domain.SleepSettings
import com.example.nerugyakusan.domain.UserSettings
import com.example.nerugyakusan.domain.WeeklyWakeTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class SharedPreferencesSettingsRepositoryTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearSettings() {
        assertTrue(preferences().edit().clear().commit())
    }

    @After
    fun cleanupSettings() {
        clearSettings()
    }

    @Test
    fun missingSettingsReturnExplicitDefaults() {
        val result = SharedPreferencesSettingsRepository(context).load()

        assertTrue(result is SettingsLoadResult.Success)
        result as SettingsLoadResult.Success
        assertTrue(result.fromDefaults)
        assertEquals(UserSettings.default(), result.settings)
    }

    @Test
    fun settingsRoundTripKeepsScheduleRulesAndNotificationDates() {
        val expected = UserSettings(
            sleep = SleepSettings(
                targetSleepMinutes = 8 * 60,
                weeklyWakeTimes = listOf(
                    WeeklyWakeTime(DayOfWeek.MONDAY, LocalTime.of(6, 45), true),
                ),
                dateWakeTimes = listOf(
                    DateWakeTime(LocalDate.of(2026, 8, 15), LocalTime.of(5, 30)),
                ),
            ),
            usageRules = listOf(
                AppUsageRule("com.twitter.android", "X", 35, true),
            ),
            notificationStates = listOf(
                AppNotificationState("com.twitter.android", LocalDate.of(2026, 8, 12)),
            ),
        )
        val repository = SharedPreferencesSettingsRepository(context)

        repository.save(expected)
        val restored = SharedPreferencesSettingsRepository(context).load()

        assertEquals(SettingsLoadResult.Success(expected, fromDefaults = false), restored)
    }

    @Test
    fun malformedJsonDoesNotFallBackToDefaults() {
        assertTrue(preferences().edit().putString(SETTINGS_KEY, "{broken").commit())

        val result = SharedPreferencesSettingsRepository(context).load()

        assertTrue(result is SettingsLoadResult.Corrupt)
        assertFalse(result is SettingsLoadResult.Success)
    }

    @Test
    fun unsupportedVersionDoesNotFallBackToDefaults() {
        assertTrue(preferences().edit().putString(SETTINGS_KEY, "{\"version\":999}").commit())

        val result = SharedPreferencesSettingsRepository(context).load()

        assertTrue(result is SettingsLoadResult.Corrupt)
    }

    private fun preferences() = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private companion object {
        const val PREFERENCES_NAME = "neru_gyakusan_settings"
        const val SETTINGS_KEY = "settings_json"
    }
}
