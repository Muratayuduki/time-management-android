package com.example.nerugyakusan.widget

import com.example.nerugyakusan.domain.SleepScheduleCalculator
import com.example.nerugyakusan.domain.UserSettings
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class WidgetDisplayModel(
    val bedtimeText: String,
    val planSummaryText: String,
    val usageLines: List<String>,
    val moreAppsText: String?,
    val updatedText: String,
)

class WidgetDisplayModelFactory(
    private val sleepCalculator: SleepScheduleCalculator = SleepScheduleCalculator(),
) {
    fun create(
        settings: UserSettings,
        now: ZonedDateTime,
        usageAccessGranted: Boolean,
        usageMillisByPackage: Map<String, Long>?,
        measuredAt: Instant?,
    ): WidgetDisplayModel {
        val plan = sleepCalculator.nextFutureReminderPlan(now, settings.sleep)
        val upcomingWakeAfterBedtime = if (plan == null) {
            sleepCalculator.nextWakePlan(now, settings.sleep)?.takeIf {
                !it.bedtimeAt.isAfter(now)
            }
        } else {
            null
        }
        val enabledRules = settings.usageRules.filter { it.enabled }
        val usageLines = when {
            enabledRules.isEmpty() -> listOf("監視アプリは未設定です")
            !usageAccessGranted -> listOf("利用状況の許可が必要です")
            usageMillisByPackage == null -> listOf("使用時間を確認できません")
            else -> enabledRules.take(MAX_VISIBLE_APPS).map { rule ->
                val usedMinutes = (usageMillisByPackage[rule.packageName] ?: 0L) / MILLIS_PER_MINUTE
                "${rule.appLabel}  $usedMinutes / ${rule.thresholdMinutes}分"
            }
        }
        val moreAppsText = if (
            usageAccessGranted &&
            usageMillisByPackage != null &&
            enabledRules.size > MAX_VISIBLE_APPS
        ) {
            "ほか${enabledRules.size - MAX_VISIBLE_APPS}件"
        } else {
            null
        }
        val updateTime = (measuredAt ?: now.toInstant()).atZone(now.zone)

        return WidgetDisplayModel(
            bedtimeText = when {
                plan != null -> plan.bedtimeAt.format(TIME_FORMATTER)
                upcomingWakeAfterBedtime != null -> "経過"
                else -> "--:--"
            },
            planSummaryText = (plan ?: upcomingWakeAfterBedtime)?.let {
                "${it.wakeAt.format(DATE_FORMATTER)} 起床 ${it.wakeAt.format(TIME_FORMATTER)}"
            } ?: "起床予定を設定してください",
            usageLines = usageLines,
            moreAppsText = moreAppsText,
            updatedText = "${updateTime.format(TIME_FORMATTER)}更新",
        )
    }

    private companion object {
        const val MAX_VISIBLE_APPS = 3
        const val MILLIS_PER_MINUTE = 60_000L
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")
    }
}
