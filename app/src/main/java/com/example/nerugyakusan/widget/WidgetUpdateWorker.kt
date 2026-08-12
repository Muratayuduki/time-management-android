package com.example.nerugyakusan.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.nerugyakusan.data.SettingsLoadResult
import com.example.nerugyakusan.data.SharedPreferencesSettingsRepository
import com.example.nerugyakusan.usage.AndroidUsageStatsSource
import com.example.nerugyakusan.usage.UsageAccessChecker
import com.example.nerugyakusan.usage.UsageQueryResult
import java.time.ZonedDateTime

class WidgetUpdateWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : Worker(appContext, workerParameters) {
    override fun doWork(): Result {
        val appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(
            ComponentName(applicationContext, NeruGyakusanWidgetProvider::class.java),
        )
        if (appWidgetIds.isEmpty()) return Result.success()

        val loaded = SharedPreferencesSettingsRepository(applicationContext).load()
        if (loaded is SettingsLoadResult.Corrupt) {
            WidgetRenderer.update(
                context = applicationContext,
                appWidgetManager = appWidgetManager,
                appWidgetIds = appWidgetIds,
                model = WidgetDisplayModel(
                    bedtimeText = "--:--",
                    planSummaryText = "設定を読み取れません",
                    usageLines = listOf("アプリを開いて設定を確認してください"),
                    moreAppsText = null,
                    updatedText = "更新停止",
                ),
            )
            return Result.failure(workDataOf(ERROR_MESSAGE_KEY to loaded.message))
        }
        loaded as SettingsLoadResult.Success

        val usageAccessGranted = UsageAccessChecker(applicationContext).hasAccess()
        val enabledPackages = loaded.settings.usageRules
            .filter { it.enabled }
            .mapTo(mutableSetOf()) { it.packageName }
        val usageResult = if (usageAccessGranted && enabledPackages.isNotEmpty()) {
            AndroidUsageStatsSource(applicationContext).queryToday(enabledPackages)
        } else {
            null
        }
        val usageByPackage = (usageResult as? UsageQueryResult.Success)?.usageMillisByPackage
            ?: if (enabledPackages.isEmpty()) emptyMap() else null
        val measuredAt = (usageResult as? UsageQueryResult.Success)?.measuredAt
        val model = WidgetDisplayModelFactory().create(
            settings = loaded.settings,
            now = ZonedDateTime.now(),
            usageAccessGranted = usageAccessGranted,
            usageMillisByPackage = usageByPackage,
            measuredAt = measuredAt,
        )
        WidgetRenderer.update(applicationContext, appWidgetManager, appWidgetIds, model)
        return Result.success()
    }

    private companion object {
        const val ERROR_MESSAGE_KEY = "error_message"
    }
}
