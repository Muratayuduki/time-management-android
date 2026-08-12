package com.example.nerugyakusan.domain

import java.time.ZonedDateTime

class SleepScheduleCalculator {
    fun nextWakePlan(
        now: ZonedDateTime,
        settings: SleepSettings,
    ): WakePlan? = candidatePlans(now, settings)
        .firstOrNull { it.wakeAt.isAfter(now) }

    fun nextFutureReminderPlan(
        now: ZonedDateTime,
        settings: SleepSettings,
    ): WakePlan? = candidatePlans(now, settings)
        .firstOrNull { it.bedtimeAt.isAfter(now) }

    private fun candidatePlans(
        now: ZonedDateTime,
        settings: SleepSettings,
    ): Sequence<WakePlan> = sequence {
        val weeklyByDay = settings.weeklyWakeTimes.associateBy { it.dayOfWeek }
        val overridesByDate = settings.dateWakeTimes.associateBy { it.date }

        for (daysFromToday in 0L until SEARCH_DAYS) {
            val date = now.toLocalDate().plusDays(daysFromToday)
            val override = overridesByDate[date]
            val weekly = weeklyByDay[date.dayOfWeek]?.takeIf { it.enabled }
            val wakeTime = override?.time ?: weekly?.time ?: continue
            val source = if (override != null) WakeSource.DATE_OVERRIDE else WakeSource.WEEKLY
            val wakeAt = date.atTime(wakeTime).atZone(now.zone)

            yield(
                WakePlan(
                    wakeAt = wakeAt,
                    bedtimeAt = wakeAt.minusMinutes(settings.targetSleepMinutes.toLong()),
                    targetSleepMinutes = settings.targetSleepMinutes,
                    source = source,
                ),
            )
        }
    }

    private companion object {
        const val SEARCH_DAYS = 15L
    }
}
