package com.example.nerugyakusan.usage

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.nerugyakusan.data.SettingsLoadResult
import com.example.nerugyakusan.data.SettingsPersistenceException
import com.example.nerugyakusan.data.SharedPreferencesSettingsRepository
import com.example.nerugyakusan.domain.AppNotificationState
import com.example.nerugyakusan.domain.UsageLimitDecision
import com.example.nerugyakusan.domain.UsageLimitEvaluator
import com.example.nerugyakusan.notifications.NotificationPublisher
import com.example.nerugyakusan.widget.WidgetUpdateScheduler
import java.time.LocalDate

class UsageLimitCheckWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : Worker(appContext, workerParameters) {
    override fun doWork(): Result {
        WidgetUpdateScheduler(applicationContext).enqueue()
        val repository = SharedPreferencesSettingsRepository(applicationContext)
        val loaded = repository.load()
        if (loaded is SettingsLoadResult.Corrupt) {
            return failure(loaded.message)
        }
        loaded as SettingsLoadResult.Success

        val enabledRules = loaded.settings.usageRules.filter { it.enabled }
        if (enabledRules.isEmpty()) return Result.success()

        val usageResult = AndroidUsageStatsSource(applicationContext).queryToday(
            enabledRules.mapTo(mutableSetOf()) { it.packageName },
        )
        if (usageResult !is UsageQueryResult.Success) {
            return Result.success()
        }

        val today = LocalDate.now()
        val notifiedByPackage = loaded.settings.notificationStates
            .associateBy { it.packageName }
            .toMutableMap()
        val evaluator = UsageLimitEvaluator()
        val publisher = NotificationPublisher(applicationContext)
        var settingsChanged = false

        enabledRules.forEach { rule ->
            val decision = evaluator.evaluate(
                rule = rule,
                usageMillis = usageResult.usageMillisByPackage[rule.packageName] ?: 0L,
                today = today,
                lastNotifiedDate = notifiedByPackage[rule.packageName]?.lastNotifiedDate,
            )
            if (decision is UsageLimitDecision.Notify && publisher.postUsage(decision)) {
                notifiedByPackage[rule.packageName] = AppNotificationState(rule.packageName, today)
                settingsChanged = true
            }
        }

        if (settingsChanged) {
            return try {
                repository.save(
                    loaded.settings.copy(notificationStates = notifiedByPackage.values.toList()),
                )
                Result.success()
            } catch (error: SettingsPersistenceException) {
                failure(error.message ?: "通知状態を保存できませんでした。")
            }
        }
        return Result.success()
    }

    private fun failure(message: String): Result =
        Result.failure(workDataOf(ERROR_MESSAGE_KEY to message))

    companion object {
        const val ERROR_MESSAGE_KEY = "error_message"
    }
}
