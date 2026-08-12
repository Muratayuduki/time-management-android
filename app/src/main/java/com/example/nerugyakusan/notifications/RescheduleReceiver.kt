package com.example.nerugyakusan.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.nerugyakusan.data.SettingsLoadResult
import com.example.nerugyakusan.data.SharedPreferencesSettingsRepository

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in SUPPORTED_ACTIONS) return

        val loaded = SharedPreferencesSettingsRepository(context).load()
        if (loaded is SettingsLoadResult.Success) {
            BedtimeAlarmScheduler(context).schedule(loaded.settings)
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            EXACT_ALARM_PERMISSION_CHANGED_ACTION,
        )

        const val EXACT_ALARM_PERMISSION_CHANGED_ACTION =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }
}
