package com.example.nerugyakusan.domain

import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class SettingsValidationTest {
    @Test
    fun `睡眠時間は4時間から12時間の30分単位だけを許可する`() {
        assertThrows(IllegalArgumentException::class.java) {
            SleepSettings(
                targetSleepMinutes = 421,
                weeklyWakeTimes = emptyList(),
                dateWakeTimes = emptyList(),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            SleepSettings(
                targetSleepMinutes = 13 * 60,
                weeklyWakeTimes = emptyList(),
                dateWakeTimes = emptyList(),
            )
        }
    }

    @Test
    fun `同じ曜日や日付を重複登録できない`() {
        assertThrows(IllegalArgumentException::class.java) {
            SleepSettings(
                targetSleepMinutes = 7 * 60,
                weeklyWakeTimes = listOf(
                    WeeklyWakeTime(DayOfWeek.MONDAY, LocalTime.of(7, 0), true),
                    WeeklyWakeTime(DayOfWeek.MONDAY, LocalTime.of(8, 0), true),
                ),
                dateWakeTimes = emptyList(),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            SleepSettings(
                targetSleepMinutes = 7 * 60,
                weeklyWakeTimes = emptyList(),
                dateWakeTimes = listOf(
                    DateWakeTime(LocalDate.of(2026, 8, 15), LocalTime.of(6, 0)),
                    DateWakeTime(LocalDate.of(2026, 8, 15), LocalTime.of(7, 0)),
                ),
            )
        }
    }

    @Test
    fun `アプリ上限は5分から240分の5分単位だけを許可する`() {
        assertThrows(IllegalArgumentException::class.java) {
            AppUsageRule("package", "App", thresholdMinutes = 31, enabled = true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppUsageRule("package", "App", thresholdMinutes = 245, enabled = true)
        }
    }
}
