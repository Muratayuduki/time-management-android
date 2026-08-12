package com.example.nerugyakusan

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.example.nerugyakusan.data.SettingsLoadResult
import com.example.nerugyakusan.data.SettingsPersistenceException
import com.example.nerugyakusan.data.SharedPreferencesSettingsRepository
import com.example.nerugyakusan.domain.AppUsageRule
import com.example.nerugyakusan.domain.DateWakeTime
import com.example.nerugyakusan.domain.MAX_SLEEP_MINUTES
import com.example.nerugyakusan.domain.MAX_USAGE_THRESHOLD_MINUTES
import com.example.nerugyakusan.domain.MIN_SLEEP_MINUTES
import com.example.nerugyakusan.domain.MIN_USAGE_THRESHOLD_MINUTES
import com.example.nerugyakusan.domain.SleepScheduleCalculator
import com.example.nerugyakusan.domain.UserSettings
import com.example.nerugyakusan.notifications.BedtimeAlarmScheduler
import com.example.nerugyakusan.notifications.BedtimeScheduleResult
import com.example.nerugyakusan.notifications.NotificationPublisher
import com.example.nerugyakusan.ui.NeruGyakusanActions
import com.example.nerugyakusan.ui.NeruGyakusanApp
import com.example.nerugyakusan.ui.NeruGyakusanUiState
import com.example.nerugyakusan.ui.PermissionUiState
import com.example.nerugyakusan.ui.PermissionPrompt
import com.example.nerugyakusan.ui.UsageUiState
import com.example.nerugyakusan.ui.theme.NeruGyakusanTheme
import com.example.nerugyakusan.usage.AndroidUsageStatsSource
import com.example.nerugyakusan.usage.InstalledApp
import com.example.nerugyakusan.usage.InstalledAppProvider
import com.example.nerugyakusan.usage.UsageAccessChecker
import com.example.nerugyakusan.usage.UsageMonitorScheduler
import com.example.nerugyakusan.usage.UsageQueryResult
import com.example.nerugyakusan.widget.WidgetUpdateScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class MainActivity : ComponentActivity(), NeruGyakusanActions {
    private lateinit var repository: SharedPreferencesSettingsRepository
    private lateinit var notificationPublisher: NotificationPublisher
    private lateinit var bedtimeAlarmScheduler: BedtimeAlarmScheduler
    private lateinit var usageAccessChecker: UsageAccessChecker
    private lateinit var usageStatsSource: AndroidUsageStatsSource
    private lateinit var usageMonitorScheduler: UsageMonitorScheduler
    private lateinit var installedAppProvider: InstalledAppProvider
    private lateinit var widgetUpdateScheduler: WidgetUpdateScheduler
    private val sleepCalculator = SleepScheduleCalculator()
    private val skippedPermissionPrompts = mutableSetOf<PermissionPrompt>()
    private var permissionOnboardingStarted = false

    private var uiState by mutableStateOf(
        NeruGyakusanUiState(
            settings = UserSettings.default(),
            nextPlan = null,
            permissions = PermissionUiState(
                notificationGranted = false,
                exactAlarmGranted = false,
                usageAccessGranted = false,
            ),
            usage = UsageUiState.Loading,
            installedApps = emptyList(),
            bedtimeSchedule = BedtimeScheduleResult.Disabled,
            message = null,
            permissionPrompt = null,
        ),
    )

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshPermissionsAndSchedule()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = SharedPreferencesSettingsRepository(applicationContext)
        notificationPublisher = NotificationPublisher(applicationContext)
        bedtimeAlarmScheduler = BedtimeAlarmScheduler(applicationContext)
        usageAccessChecker = UsageAccessChecker(applicationContext)
        usageStatsSource = AndroidUsageStatsSource(applicationContext)
        usageMonitorScheduler = UsageMonitorScheduler(applicationContext)
        installedAppProvider = InstalledAppProvider(applicationContext)
        widgetUpdateScheduler = WidgetUpdateScheduler(applicationContext)

        permissionOnboardingStarted = savedInstanceState?.getBoolean(
            STATE_PERMISSION_ONBOARDING_STARTED,
        ) ?: false
        savedInstanceState?.getStringArrayList(STATE_SKIPPED_PERMISSION_PROMPTS)
            ?.mapNotNullTo(skippedPermissionPrompts) { saved ->
                PermissionPrompt.entries.firstOrNull { it.name == saved }
            }

        loadSettings()
        setContent {
            NeruGyakusanTheme {
                NeruGyakusanApp(state = uiState, actions = this)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized) {
            permissionOnboardingStarted = true
            refreshPermissionsAndSchedule()
            refreshInstalledApps()
            refreshUsage()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_PERMISSION_ONBOARDING_STARTED, permissionOnboardingStarted)
        outState.putStringArrayList(
            STATE_SKIPPED_PERMISSION_PROMPTS,
            ArrayList(skippedPermissionPrompts.map { it.name }),
        )
        super.onSaveInstanceState(outState)
    }

    override fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            refreshPermissionsAndSchedule()
        }
    }

    override fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            refreshPermissionsAndSchedule()
            return
        }
        openSettings(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = "package:$packageName".toUri()
            },
            fallback = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM),
            failureMessage = "アラームとリマインダーの設定画面を開けませんでした。",
        )
    }

    override fun openUsageAccessSettings() {
        openSettings(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                data = "package:$packageName".toUri()
            },
            fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
            failureMessage = "利用状況アクセスの設定画面を開けませんでした。",
        )
    }

    override fun continuePermissionOnboarding() {
        when (uiState.permissionPrompt) {
            PermissionPrompt.NOTIFICATIONS -> requestNotificationPermission()
            PermissionPrompt.EXACT_ALARM -> openExactAlarmSettings()
            PermissionPrompt.USAGE_ACCESS -> openUsageAccessSettings()
            null -> Unit
        }
    }

    override fun skipPermissionOnboarding() {
        val current = uiState.permissionPrompt ?: return
        skippedPermissionPrompts += current
        advancePermissionOnboarding()
    }

    override fun changeSleepDuration(deltaMinutes: Int) {
        mutateSettings { settings ->
            val changed = (settings.sleep.targetSleepMinutes + deltaMinutes)
                .coerceIn(MIN_SLEEP_MINUTES, MAX_SLEEP_MINUTES)
            settings.copy(sleep = settings.sleep.copy(targetSleepMinutes = changed))
        }
    }

    override fun changeWeeklyTime(dayOfWeek: DayOfWeek, time: LocalTime) {
        mutateSettings { settings ->
            settings.copy(
                sleep = settings.sleep.copy(
                    weeklyWakeTimes = settings.sleep.weeklyWakeTimes.map { schedule ->
                        if (schedule.dayOfWeek == dayOfWeek) schedule.copy(time = time) else schedule
                    },
                ),
            )
        }
    }

    override fun setWeeklyEnabled(dayOfWeek: DayOfWeek, enabled: Boolean) {
        mutateSettings { settings ->
            settings.copy(
                sleep = settings.sleep.copy(
                    weeklyWakeTimes = settings.sleep.weeklyWakeTimes.map { schedule ->
                        if (schedule.dayOfWeek == dayOfWeek) schedule.copy(enabled = enabled) else schedule
                    },
                ),
            )
        }
    }

    override fun saveDateWakeTime(date: LocalDate, time: LocalTime) {
        if (date.isBefore(LocalDate.now())) {
            uiState = uiState.copy(message = "今日以降の日付を選んでください。")
            return
        }
        mutateSettings { settings ->
            val remaining = settings.sleep.dateWakeTimes.filterNot { it.date == date }
            settings.copy(
                sleep = settings.sleep.copy(
                    dateWakeTimes = remaining + DateWakeTime(date, time),
                ),
            )
        }
    }

    override fun deleteDateWakeTime(date: LocalDate) {
        mutateSettings { settings ->
            settings.copy(
                sleep = settings.sleep.copy(
                    dateWakeTimes = settings.sleep.dateWakeTimes.filterNot { it.date == date },
                ),
            )
        }
    }

    override fun setBedtimeReminderEnabled(enabled: Boolean) {
        mutateSettings { it.copy(bedtimeReminderEnabled = enabled) }
    }

    override fun addUsageRule(app: InstalledApp) {
        if (uiState.settings.usageRules.any { it.packageName == app.packageName }) {
            uiState = uiState.copy(message = "${app.label}はすでに追加されています。")
            return
        }
        mutateSettings(refreshUsageAfterSave = true) { settings ->
            settings.copy(
                usageRules = settings.usageRules + AppUsageRule(
                    packageName = app.packageName,
                    appLabel = app.label,
                    thresholdMinutes = DEFAULT_USAGE_THRESHOLD_MINUTES,
                    enabled = true,
                ),
            )
        }
    }

    override fun changeUsageThreshold(packageName: String, deltaMinutes: Int) {
        mutateSettings(refreshUsageAfterSave = true) { settings ->
            settings.copy(
                usageRules = settings.usageRules.map { rule ->
                    if (rule.packageName == packageName) {
                        rule.copy(
                            thresholdMinutes = (rule.thresholdMinutes + deltaMinutes)
                                .coerceIn(
                                    MIN_USAGE_THRESHOLD_MINUTES,
                                    MAX_USAGE_THRESHOLD_MINUTES,
                                ),
                        )
                    } else {
                        rule
                    }
                },
            )
        }
    }

    override fun setUsageRuleEnabled(packageName: String, enabled: Boolean) {
        mutateSettings(refreshUsageAfterSave = true) { settings ->
            settings.copy(
                usageRules = settings.usageRules.map { rule ->
                    if (rule.packageName == packageName) rule.copy(enabled = enabled) else rule
                },
            )
        }
    }

    override fun deleteUsageRule(packageName: String) {
        mutateSettings(refreshUsageAfterSave = true) { settings ->
            settings.copy(
                usageRules = settings.usageRules.filterNot { it.packageName == packageName },
                notificationStates = settings.notificationStates.filterNot {
                    it.packageName == packageName
                },
            )
        }
    }

    override fun refreshUsage() {
        if (!::usageAccessChecker.isInitialized) return
        val packageNames = uiState.settings.usageRules
            .filter { it.enabled }
            .mapTo(mutableSetOf()) { it.packageName }
        if (!usageAccessChecker.hasAccess()) {
            uiState = uiState.copy(usage = UsageUiState.AccessRequired)
            widgetUpdateScheduler.enqueue()
            return
        }

        uiState = uiState.copy(usage = UsageUiState.Loading)
        lifecycleScope.launch {
            val result = withContext(Dispatchers.Default) {
                usageStatsSource.queryToday(packageNames)
            }
            uiState = uiState.copy(
                usage = when (result) {
                    UsageQueryResult.AccessRequired -> UsageUiState.AccessRequired
                    is UsageQueryResult.Unavailable -> UsageUiState.Unavailable(result.message)
                    is UsageQueryResult.Success -> UsageUiState.Available(
                        usageMillisByPackage = result.usageMillisByPackage,
                        measuredAt = result.measuredAt,
                    )
                },
            )
            widgetUpdateScheduler.enqueue()
        }
        usageMonitorScheduler.checkNow()
    }

    override fun resetCorruptSettings() {
        try {
            val defaults = repository.reset()
            uiState = uiState.copy(
                settings = defaults,
                storageError = null,
                message = "設定を初期化しました。",
            )
            refreshDerivedState()
            widgetUpdateScheduler.enqueue()
        } catch (error: SettingsPersistenceException) {
            uiState = uiState.copy(storageError = error.message)
        }
    }

    override fun clearMessage() {
        uiState = uiState.copy(message = null)
    }

    private fun loadSettings() {
        when (val result = repository.load()) {
            is SettingsLoadResult.Corrupt -> {
                uiState = uiState.copy(storageError = result.message, usage = UsageUiState.Unavailable(result.message))
            }
            is SettingsLoadResult.Success -> {
                uiState = uiState.copy(settings = result.settings, storageError = null)
                refreshDerivedState()
                refreshInstalledApps()
                refreshUsage()
            }
        }
    }

    private fun mutateSettings(
        refreshUsageAfterSave: Boolean = false,
        transform: (UserSettings) -> UserSettings,
    ) {
        if (uiState.storageError != null) return
        val original = uiState.settings
        try {
            val changed = transform(original)
            repository.save(changed)
            uiState = uiState.copy(settings = changed, message = "設定を保存しました。")
            refreshDerivedState()
            widgetUpdateScheduler.enqueue()
            if (refreshUsageAfterSave) refreshUsage()
        } catch (error: IllegalArgumentException) {
            uiState = uiState.copy(settings = original, message = error.message)
        } catch (error: SettingsPersistenceException) {
            uiState = uiState.copy(settings = original, message = error.message)
        }
    }

    private fun refreshDerivedState() {
        val now = ZonedDateTime.now()
        val nextPlan = sleepCalculator.nextWakePlan(now, uiState.settings.sleep)
        val permissions = currentPermissions()
        val bedtimeResult = bedtimeAlarmScheduler.schedule(uiState.settings)
        uiState = uiState.copy(
            nextPlan = nextPlan,
            bedtimePassed = nextPlan?.bedtimeAt?.isBefore(now) == true,
            permissions = permissions,
            bedtimeSchedule = bedtimeResult,
        )
    }

    private fun refreshPermissionsAndSchedule() {
        if (uiState.storageError != null) return
        refreshDerivedState()
        widgetUpdateScheduler.enqueue()
        advancePermissionOnboarding()
    }

    private fun advancePermissionOnboarding() {
        if (!permissionOnboardingStarted) return
        val current = uiState.permissionPrompt
        if (current != null &&
            current !in skippedPermissionPrompts &&
            !isPermissionGranted(current)
        ) {
            return
        }
        uiState = uiState.copy(
            permissionPrompt = PermissionPrompt.entries.firstOrNull { prompt ->
                prompt !in skippedPermissionPrompts && !isPermissionGranted(prompt)
            },
        )
    }

    private fun isPermissionGranted(prompt: PermissionPrompt): Boolean = when (prompt) {
        PermissionPrompt.NOTIFICATIONS -> uiState.permissions.notificationGranted
        PermissionPrompt.EXACT_ALARM -> uiState.permissions.exactAlarmGranted
        PermissionPrompt.USAGE_ACCESS -> uiState.permissions.usageAccessGranted
    }

    private fun currentPermissions(): PermissionUiState = PermissionUiState(
        notificationGranted = notificationPublisher.hasPermission(),
        exactAlarmGranted = bedtimeAlarmScheduler.hasExactAlarmAccess(),
        usageAccessGranted = usageAccessChecker.hasAccess(),
    )

    private fun refreshInstalledApps() {
        lifecycleScope.launch {
            val apps = withContext(Dispatchers.Default) {
                installedAppProvider.launchableApps()
            }
            uiState = uiState.copy(installedApps = apps)
        }
    }

    private fun openSettings(
        primary: Intent,
        fallback: Intent,
        failureMessage: String,
    ) {
        try {
            startActivity(primary)
        } catch (primaryError: ActivityNotFoundException) {
            try {
                startActivity(fallback)
            } catch (fallbackError: ActivityNotFoundException) {
                uiState = uiState.copy(message = failureMessage)
            }
        }
    }

    private companion object {
        const val DEFAULT_USAGE_THRESHOLD_MINUTES = 30
        const val STATE_PERMISSION_ONBOARDING_STARTED = "permission_onboarding_started"
        const val STATE_SKIPPED_PERMISSION_PROMPTS = "skipped_permission_prompts"
    }
}
