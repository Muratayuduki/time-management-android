package com.example.nerugyakusan.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.nerugyakusan.domain.SleepScheduleCalculator
import com.example.nerugyakusan.domain.UserSettings
import com.example.nerugyakusan.domain.WakePlan
import java.time.Clock
import java.time.ZonedDateTime

sealed interface BedtimeScheduleResult {
    data class Scheduled(val plan: WakePlan) : BedtimeScheduleResult
    data object Disabled : BedtimeScheduleResult
    data object PermissionRequired : BedtimeScheduleResult
    data object NoPlan : BedtimeScheduleResult
    data class Failure(val message: String) : BedtimeScheduleResult
}

class BedtimeAlarmScheduler(
    private val context: Context,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val calculator: SleepScheduleCalculator = SleepScheduleCalculator(),
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun hasExactAlarmAccess(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    fun schedule(settings: UserSettings): BedtimeScheduleResult {
        if (!settings.bedtimeReminderEnabled) {
            cancel()
            return BedtimeScheduleResult.Disabled
        }

        val now = ZonedDateTime.now(clock)
        val plan = calculator.nextFutureReminderPlan(now, settings.sleep) ?: run {
            cancel()
            return BedtimeScheduleResult.NoPlan
        }
        if (!hasExactAlarmAccess()) {
            cancel()
            return BedtimeScheduleResult.PermissionRequired
        }

        val pendingIntent = reminderPendingIntent(
            wakeAtMillis = plan.wakeAt.toInstant().toEpochMilli(),
            targetSleepMinutes = plan.targetSleepMinutes,
        )
        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                plan.bedtimeAt.toInstant().toEpochMilli(),
                pendingIntent,
            )
            BedtimeScheduleResult.Scheduled(plan)
        } catch (error: SecurityException) {
            BedtimeScheduleResult.Failure(
                "正確なアラームを予約できませんでした。端末設定を確認してください。",
            )
        }
    }

    fun cancel() {
        alarmManager.cancel(reminderPendingIntent(0L, 0))
    }

    private fun reminderPendingIntent(
        wakeAtMillis: Long,
        targetSleepMinutes: Int,
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, BedtimeReminderReceiver::class.java).apply {
            putExtra(EXTRA_WAKE_AT_MILLIS, wakeAtMillis)
            putExtra(EXTRA_TARGET_SLEEP_MINUTES, targetSleepMinutes)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val EXTRA_WAKE_AT_MILLIS = "wake_at_millis"
        const val EXTRA_TARGET_SLEEP_MINUTES = "target_sleep_minutes"
        private const val REQUEST_CODE = 4101
    }
}
