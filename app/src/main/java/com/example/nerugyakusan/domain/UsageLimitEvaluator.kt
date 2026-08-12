package com.example.nerugyakusan.domain

import java.time.LocalDate

class UsageLimitEvaluator {
    fun evaluate(
        rule: AppUsageRule,
        usageMillis: Long,
        today: LocalDate,
        lastNotifiedDate: LocalDate?,
    ): UsageLimitDecision {
        require(usageMillis >= 0L) { "利用時間を負の値にはできません。" }

        val thresholdMillis = rule.thresholdMinutes * MILLIS_PER_MINUTE
        if (!rule.enabled || usageMillis < thresholdMillis || lastNotifiedDate == today) {
            return UsageLimitDecision.NoNotification
        }

        return UsageLimitDecision.Notify(
            packageName = rule.packageName,
            appLabel = rule.appLabel,
            usedMinutes = (usageMillis / MILLIS_PER_MINUTE).toInt(),
            thresholdMinutes = rule.thresholdMinutes,
        )
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
