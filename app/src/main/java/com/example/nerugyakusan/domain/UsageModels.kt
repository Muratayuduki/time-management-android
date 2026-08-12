package com.example.nerugyakusan.domain

import java.time.LocalDate

const val MIN_USAGE_THRESHOLD_MINUTES = 5
const val MAX_USAGE_THRESHOLD_MINUTES = 240
const val USAGE_THRESHOLD_STEP_MINUTES = 5

data class AppUsageRule(
    val packageName: String,
    val appLabel: String,
    val thresholdMinutes: Int,
    val enabled: Boolean,
) {
    init {
        require(packageName.isNotBlank()) { "パッケージ名を入力してください。" }
        require(appLabel.isNotBlank()) { "アプリ名を入力してください。" }
        require(thresholdMinutes in MIN_USAGE_THRESHOLD_MINUTES..MAX_USAGE_THRESHOLD_MINUTES) {
            "利用上限は5分から240分の範囲で指定してください。"
        }
        require(thresholdMinutes % USAGE_THRESHOLD_STEP_MINUTES == 0) {
            "利用上限は5分単位で指定してください。"
        }
    }
}

data class AppNotificationState(
    val packageName: String,
    val lastNotifiedDate: LocalDate,
) {
    init {
        require(packageName.isNotBlank()) { "パッケージ名を入力してください。" }
    }
}

data class UserSettings(
    val sleep: SleepSettings,
    val usageRules: List<AppUsageRule>,
    val notificationStates: List<AppNotificationState>,
    val bedtimeReminderEnabled: Boolean = false,
) {
    init {
        require(usageRules.distinctBy { it.packageName }.size == usageRules.size) {
            "同じアプリの利用上限を重複して登録できません。"
        }
        require(notificationStates.distinctBy { it.packageName }.size == notificationStates.size) {
            "同じアプリの通知状態を重複して登録できません。"
        }
    }

    companion object {
        fun default(): UserSettings = UserSettings(
            sleep = SleepSettings.default(),
            usageRules = emptyList(),
            notificationStates = emptyList(),
            bedtimeReminderEnabled = false,
        )
    }
}

enum class UsageTransition {
    RESUMED,
    PAUSED,
    STOPPED,
}

data class UsageEventRecord(
    val packageName: String,
    val componentKey: String,
    val transition: UsageTransition,
    val timestampMillis: Long,
)

sealed interface UsageLimitDecision {
    data object NoNotification : UsageLimitDecision

    data class Notify(
        val packageName: String,
        val appLabel: String,
        val usedMinutes: Int,
        val thresholdMinutes: Int,
    ) : UsageLimitDecision
}
