package com.example.nerugyakusan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class SleepScheduleCalculatorTest {
    private val calculator = SleepScheduleCalculator()
    private val tokyo = ZoneId.of("Asia/Tokyo")

    @Test
    fun `日付指定予定を通常予定より優先して7時間前を返す`() {
        val settings = SleepSettings(
            targetSleepMinutes = 7 * 60,
            weeklyWakeTimes = listOf(
                WeeklyWakeTime(DayOfWeek.WEDNESDAY, LocalTime.of(7, 0), enabled = true),
            ),
            dateWakeTimes = listOf(
                DateWakeTime(LocalDate.of(2026, 8, 12), LocalTime.of(5, 30)),
            ),
        )
        val now = ZonedDateTime.of(2026, 8, 11, 21, 0, 0, 0, tokyo)

        val plan = calculator.nextWakePlan(now, settings)!!

        assertEquals(
            ZonedDateTime.of(2026, 8, 12, 5, 30, 0, 0, tokyo),
            plan.wakeAt,
        )
        assertEquals(
            ZonedDateTime.of(2026, 8, 11, 22, 30, 0, 0, tokyo),
            plan.bedtimeAt,
        )
        assertEquals(WakeSource.DATE_OVERRIDE, plan.source)
    }

    @Test
    fun `日付指定がない日は曜日の通常予定を使う`() {
        val settings = SleepSettings(
            targetSleepMinutes = 7 * 60,
            weeklyWakeTimes = listOf(
                WeeklyWakeTime(DayOfWeek.THURSDAY, LocalTime.of(7, 0), enabled = true),
            ),
            dateWakeTimes = emptyList(),
        )
        val now = ZonedDateTime.of(2026, 8, 12, 20, 0, 0, 0, tokyo)

        val plan = calculator.nextWakePlan(now, settings)!!

        assertEquals(LocalTime.of(7, 0), plan.wakeAt.toLocalTime())
        assertEquals(LocalTime.MIDNIGHT, plan.bedtimeAt.toLocalTime())
        assertEquals(WakeSource.WEEKLY, plan.source)
    }

    @Test
    fun `当日の就寝目安を過ぎていれば通知予約には次の目安を使う`() {
        val settings = SleepSettings(
            targetSleepMinutes = 7 * 60,
            weeklyWakeTimes = DayOfWeek.entries.map {
                WeeklyWakeTime(it, LocalTime.of(7, 0), enabled = true)
            },
            dateWakeTimes = emptyList(),
        )
        val now = ZonedDateTime.of(2026, 8, 12, 1, 0, 0, 0, tokyo)

        val visiblePlan = calculator.nextWakePlan(now, settings)!!
        val reminderPlan = calculator.nextFutureReminderPlan(now, settings)!!

        assertEquals(LocalDate.of(2026, 8, 12), visiblePlan.wakeAt.toLocalDate())
        assertEquals(LocalDate.of(2026, 8, 13), reminderPlan.wakeAt.toLocalDate())
        assertEquals(LocalDate.of(2026, 8, 13), reminderPlan.bedtimeAt.toLocalDate())
        assertEquals(LocalTime.MIDNIGHT, reminderPlan.bedtimeAt.toLocalTime())
    }

    @Test
    fun `有効な予定がなければ予定なしを返す`() {
        val settings = SleepSettings(
            targetSleepMinutes = 7 * 60,
            weeklyWakeTimes = DayOfWeek.entries.map {
                WeeklyWakeTime(it, LocalTime.of(7, 0), enabled = false)
            },
            dateWakeTimes = emptyList(),
        )
        val now = ZonedDateTime.of(2026, 8, 12, 1, 0, 0, 0, tokyo)

        assertNull(calculator.nextWakePlan(now, settings))
        assertNull(calculator.nextFutureReminderPlan(now, settings))
    }
}
