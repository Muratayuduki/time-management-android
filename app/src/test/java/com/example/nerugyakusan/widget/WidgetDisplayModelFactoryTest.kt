package com.example.nerugyakusan.widget

import com.example.nerugyakusan.domain.AppUsageRule
import com.example.nerugyakusan.domain.DateWakeTime
import com.example.nerugyakusan.domain.SleepSettings
import com.example.nerugyakusan.domain.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class WidgetDisplayModelFactoryTest {
    private val zone = ZoneId.of("Asia/Tokyo")
    private val now = ZonedDateTime.of(2026, 8, 12, 21, 0, 0, 0, zone)
    private val factory = WidgetDisplayModelFactory()

    @Test
    fun displaysNextBedtimeAndCurrentUsageAgainstEachLimit() {
        val settings = settingsWithRules(
            AppUsageRule("com.twitter.android", "X", 30, true),
            AppUsageRule("com.zhiliaoapp.musically", "TikTok", 45, true),
        )

        val model = factory.create(
            settings = settings,
            now = now,
            usageAccessGranted = true,
            usageMillisByPackage = mapOf(
                "com.twitter.android" to 18L * 60_000L,
                "com.zhiliaoapp.musically" to 12L * 60_000L,
            ),
            measuredAt = Instant.parse("2026-08-12T12:15:00Z"),
        )

        assertEquals("22:30", model.bedtimeText)
        assertEquals("8/13 起床 05:30", model.planSummaryText)
        assertEquals(listOf("X  18 / 30分", "TikTok  12 / 45分"), model.usageLines)
        assertEquals("21:15更新", model.updatedText)
    }

    @Test
    fun explainsMissingUsageAccessInsteadOfShowingMisleadingZeroes() {
        val model = factory.create(
            settings = settingsWithRules(AppUsageRule("com.twitter.android", "X", 30, true)),
            now = now,
            usageAccessGranted = false,
            usageMillisByPackage = null,
            measuredAt = null,
        )

        assertEquals(listOf("利用状況の許可が必要です"), model.usageLines)
    }

    @Test
    fun displaysAllRegisteredApps() {
        val rules = (1..5).map { index ->
            AppUsageRule("example.app.$index", "アプリ$index", 30, true)
        }

        val model = factory.create(
            settings = settingsWithRules(*rules.toTypedArray()),
            now = now,
            usageAccessGranted = true,
            usageMillisByPackage = emptyMap(),
            measuredAt = now.toInstant(),
        )

        assertEquals(
            listOf(
                "アプリ1  0 / 30分",
                "アプリ2  0 / 30分",
                "アプリ3  0 / 30分",
                "アプリ4  0 / 30分",
                "アプリ5  0 / 30分",
            ),
            model.usageLines,
        )
    }

    @Test
    fun displaysTheNextFutureBedtimeAfterTodaysBedtimeHasPassed() {
        val afterBedtime = ZonedDateTime.of(2026, 8, 12, 1, 0, 0, 0, zone)

        val model = factory.create(
            settings = UserSettings.default(),
            now = afterBedtime,
            usageAccessGranted = true,
            usageMillisByPackage = emptyMap(),
            measuredAt = afterBedtime.toInstant(),
        )

        assertEquals("00:00", model.bedtimeText)
        assertEquals("8/13 起床 07:00", model.planSummaryText)
    }

    @Test
    fun explainsWhenOnlyAnUpcomingWakeWithAPastBedtimeRemains() {
        val afterBedtime = ZonedDateTime.of(2026, 8, 12, 1, 0, 0, 0, zone)
        val sleep = SleepSettings(
            targetSleepMinutes = 7 * 60,
            weeklyWakeTimes = DayOfWeek.entries.map { day ->
                com.example.nerugyakusan.domain.WeeklyWakeTime(
                    dayOfWeek = day,
                    time = LocalTime.of(7, 0),
                    enabled = false,
                )
            },
            dateWakeTimes = listOf(
                DateWakeTime(LocalDate.of(2026, 8, 12), LocalTime.of(7, 0)),
            ),
        )

        val model = factory.create(
            settings = UserSettings(
                sleep = sleep,
                usageRules = emptyList(),
                notificationStates = emptyList(),
            ),
            now = afterBedtime,
            usageAccessGranted = true,
            usageMillisByPackage = emptyMap(),
            measuredAt = afterBedtime.toInstant(),
        )

        assertEquals("経過", model.bedtimeText)
        assertEquals("8/12 起床 07:00", model.planSummaryText)
    }

    private fun settingsWithRules(vararg rules: AppUsageRule): UserSettings {
        val sleep = SleepSettings(
            targetSleepMinutes = 7 * 60,
            weeklyWakeTimes = DayOfWeek.entries.map { day ->
                com.example.nerugyakusan.domain.WeeklyWakeTime(
                    dayOfWeek = day,
                    time = LocalTime.of(7, 0),
                    enabled = false,
                )
            },
            dateWakeTimes = listOf(
                DateWakeTime(LocalDate.of(2026, 8, 13), LocalTime.of(5, 30)),
            ),
        )
        return UserSettings(
            sleep = sleep,
            usageRules = rules.toList(),
            notificationStates = emptyList(),
        )
    }
}
