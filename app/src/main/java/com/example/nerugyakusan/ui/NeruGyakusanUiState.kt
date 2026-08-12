package com.example.nerugyakusan.ui

import com.example.nerugyakusan.domain.UserSettings
import com.example.nerugyakusan.domain.WakePlan
import com.example.nerugyakusan.notifications.BedtimeScheduleResult
import com.example.nerugyakusan.usage.InstalledApp
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class PermissionUiState(
    val notificationGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val usageAccessGranted: Boolean,
)

enum class PermissionPrompt {
    NOTIFICATIONS,
    EXACT_ALARM,
    USAGE_ACCESS,
}

sealed interface UsageUiState {
    data object Loading : UsageUiState
    data object AccessRequired : UsageUiState

    data class Available(
        val usageMillisByPackage: Map<String, Long>,
        val measuredAt: Instant,
    ) : UsageUiState

    data class Unavailable(val message: String) : UsageUiState
}

data class NeruGyakusanUiState(
    val settings: UserSettings,
    val nextPlan: WakePlan?,
    val bedtimePassed: Boolean = false,
    val permissions: PermissionUiState,
    val usage: UsageUiState,
    val installedApps: List<InstalledApp>,
    val bedtimeSchedule: BedtimeScheduleResult,
    val message: String?,
    val storageError: String? = null,
    val permissionPrompt: PermissionPrompt? = null,
)

interface NeruGyakusanActions {
    fun requestNotificationPermission()
    fun openExactAlarmSettings()
    fun openUsageAccessSettings()
    fun continuePermissionOnboarding()
    fun skipPermissionOnboarding()
    fun changeSleepDuration(deltaMinutes: Int)
    fun changeWeeklyTime(dayOfWeek: DayOfWeek, time: LocalTime)
    fun setWeeklyEnabled(dayOfWeek: DayOfWeek, enabled: Boolean)
    fun saveDateWakeTime(date: LocalDate, time: LocalTime)
    fun deleteDateWakeTime(date: LocalDate)
    fun setBedtimeReminderEnabled(enabled: Boolean)
    fun addUsageRule(app: InstalledApp)
    fun changeUsageThreshold(packageName: String, deltaMinutes: Int)
    fun setUsageRuleEnabled(packageName: String, enabled: Boolean)
    fun deleteUsageRule(packageName: String)
    fun refreshUsage()
    fun resetCorruptSettings()
    fun clearMessage()
}

object NoOpNeruGyakusanActions : NeruGyakusanActions {
    override fun requestNotificationPermission() = Unit
    override fun openExactAlarmSettings() = Unit
    override fun openUsageAccessSettings() = Unit
    override fun continuePermissionOnboarding() = Unit
    override fun skipPermissionOnboarding() = Unit
    override fun changeSleepDuration(deltaMinutes: Int) = Unit
    override fun changeWeeklyTime(dayOfWeek: DayOfWeek, time: LocalTime) = Unit
    override fun setWeeklyEnabled(dayOfWeek: DayOfWeek, enabled: Boolean) = Unit
    override fun saveDateWakeTime(date: LocalDate, time: LocalTime) = Unit
    override fun deleteDateWakeTime(date: LocalDate) = Unit
    override fun setBedtimeReminderEnabled(enabled: Boolean) = Unit
    override fun addUsageRule(app: InstalledApp) = Unit
    override fun changeUsageThreshold(packageName: String, deltaMinutes: Int) = Unit
    override fun setUsageRuleEnabled(packageName: String, enabled: Boolean) = Unit
    override fun deleteUsageRule(packageName: String) = Unit
    override fun refreshUsage() = Unit
    override fun resetCorruptSettings() = Unit
    override fun clearMessage() = Unit
}
