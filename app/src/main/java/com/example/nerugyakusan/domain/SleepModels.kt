package com.example.nerugyakusan.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

const val MIN_SLEEP_MINUTES = 4 * 60
const val MAX_SLEEP_MINUTES = 12 * 60
const val SLEEP_STEP_MINUTES = 30

data class WeeklyWakeTime(
    val dayOfWeek: DayOfWeek,
    val time: LocalTime,
    val enabled: Boolean,
)

data class DateWakeTime(
    val date: LocalDate,
    val time: LocalTime,
)

data class SleepSettings(
    val targetSleepMinutes: Int,
    val weeklyWakeTimes: List<WeeklyWakeTime>,
    val dateWakeTimes: List<DateWakeTime>,
) {
    init {
        require(targetSleepMinutes in MIN_SLEEP_MINUTES..MAX_SLEEP_MINUTES) {
            "目標睡眠時間は4時間から12時間の範囲で指定してください。"
        }
        require(targetSleepMinutes % SLEEP_STEP_MINUTES == 0) {
            "目標睡眠時間は30分単位で指定してください。"
        }
        require(weeklyWakeTimes.distinctBy { it.dayOfWeek }.size == weeklyWakeTimes.size) {
            "同じ曜日の通常予定を重複して登録できません。"
        }
        require(dateWakeTimes.distinctBy { it.date }.size == dateWakeTimes.size) {
            "同じ日付の予定を重複して登録できません。"
        }
    }

    companion object {
        fun default(): SleepSettings = SleepSettings(
            targetSleepMinutes = 7 * 60,
            weeklyWakeTimes = DayOfWeek.entries.map { day ->
                val isWeekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
                WeeklyWakeTime(
                    dayOfWeek = day,
                    time = if (isWeekend) LocalTime.of(8, 0) else LocalTime.of(7, 0),
                    enabled = true,
                )
            },
            dateWakeTimes = emptyList(),
        )
    }
}

enum class WakeSource {
    WEEKLY,
    DATE_OVERRIDE,
}

data class WakePlan(
    val wakeAt: ZonedDateTime,
    val bedtimeAt: ZonedDateTime,
    val targetSleepMinutes: Int,
    val source: WakeSource,
)
