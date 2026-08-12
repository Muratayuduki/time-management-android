package com.example.nerugyakusan.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.nerugyakusan.data.SettingsLoadResult
import com.example.nerugyakusan.data.SharedPreferencesSettingsRepository

class BedtimeReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repository = SharedPreferencesSettingsRepository(context)
        val loaded = repository.load()
        if (loaded !is SettingsLoadResult.Success || !loaded.settings.bedtimeReminderEnabled) {
            return
        }

        val wakeAtMillis = intent.getLongExtra(
            BedtimeAlarmScheduler.EXTRA_WAKE_AT_MILLIS,
            INVALID_WAKE_TIME,
        )
        val targetSleepMinutes = intent.getIntExtra(
            BedtimeAlarmScheduler.EXTRA_TARGET_SLEEP_MINUTES,
            INVALID_SLEEP_MINUTES,
        )
        if (wakeAtMillis != INVALID_WAKE_TIME && targetSleepMinutes > 0) {
            NotificationPublisher(context).postBedtime(wakeAtMillis, targetSleepMinutes)
        }
        BedtimeAlarmScheduler(context).schedule(loaded.settings)
    }

    private companion object {
        const val INVALID_WAKE_TIME = -1L
        const val INVALID_SLEEP_MINUTES = -1
    }
}
