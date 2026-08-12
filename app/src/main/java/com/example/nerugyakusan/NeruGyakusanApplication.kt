package com.example.nerugyakusan

import android.app.Application
import com.example.nerugyakusan.data.SettingsLoadResult
import com.example.nerugyakusan.data.SharedPreferencesSettingsRepository
import com.example.nerugyakusan.notifications.BedtimeAlarmScheduler
import com.example.nerugyakusan.notifications.NotificationPublisher
import com.example.nerugyakusan.usage.UsageMonitorScheduler
import com.example.nerugyakusan.widget.WidgetUpdateScheduler

class NeruGyakusanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationPublisher(this).createChannels()
        UsageMonitorScheduler(this).ensureScheduled()
        WidgetUpdateScheduler(this).enqueue()

        val loaded = SharedPreferencesSettingsRepository(this).load()
        if (loaded is SettingsLoadResult.Success) {
            BedtimeAlarmScheduler(this).schedule(loaded.settings)
        }
    }
}
