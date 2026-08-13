package com.example.nerugyakusan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.nerugyakusan.domain.AppUsageRule
import com.example.nerugyakusan.domain.SleepSettings
import com.example.nerugyakusan.domain.UserSettings
import com.example.nerugyakusan.domain.WakePlan
import com.example.nerugyakusan.domain.WakeSource
import com.example.nerugyakusan.notifications.BedtimeScheduleResult
import com.example.nerugyakusan.ui.theme.NeruGyakusanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import java.time.ZoneId
import java.time.ZonedDateTime

class NeruGyakusanAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun todayShowsCalculatedTimesAndSeparatePermissionActions() {
        composeRule.setContent {
            NeruGyakusanTheme {
                NeruGyakusanApp(
                    state = stateWithPlan(),
                    actions = NoOpNeruGyakusanActions,
                )
            }
        }

        composeRule.onNodeWithText("22:30").assertIsDisplayed()
        composeRule.onNodeWithText("05:30").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_permission_button").assertIsDisplayed()
        composeRule.onNodeWithTag("exact_alarm_permission_button").assertIsDisplayed()
        composeRule.onNodeWithTag("usage_permission_button").assertIsDisplayed()
    }

    @Test
    fun todayKeepsBedtimeAndWakeTimesAlignedWithoutOverlap() {
        composeRule.setContent {
            NeruGyakusanTheme {
                NeruGyakusanApp(
                    state = stateWithPlan(),
                    actions = NoOpNeruGyakusanActions,
                )
            }
        }

        val bedtimeBounds = composeRule.onNodeWithText("22:30")
            .fetchSemanticsNode().boundsInRoot
        val wakeBounds = composeRule.onNodeWithText("05:30")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "就寝目安と起床の時刻が縦にずれています。",
            kotlin.math.abs(bedtimeBounds.top - wakeBounds.top) < 1f,
        )
        assertTrue(
            "就寝目安と起床の時刻が重なっています。",
            bedtimeBounds.right <= wakeBounds.left,
        )
    }

    @Test
    fun todayKeepsNightArcSmallAndBelowTimes() {
        composeRule.setContent {
            NeruGyakusanTheme {
                NeruGyakusanApp(
                    state = stateWithPlan(),
                    actions = NoOpNeruGyakusanActions,
                )
            }
        }

        val bedtimeBounds = composeRule.onNodeWithText("22:30")
            .fetchSemanticsNode().boundsInRoot
        val wakeBounds = composeRule.onNodeWithText("05:30")
            .fetchSemanticsNode().boundsInRoot
        val arcBounds = composeRule
            .onNodeWithContentDescription("22:30から05:30まで、7時間の夜の弧")
            .fetchSemanticsNode().boundsInRoot
        val minimumGap = with(composeRule.density) { 8.dp.toPx() }
        val maximumArcHeight = with(composeRule.density) { 100.dp.toPx() }

        assertTrue(
            "夜のグラフが時刻表示に重なっています。",
            arcBounds.top >= maxOf(bedtimeBounds.bottom, wakeBounds.bottom) + minimumGap,
        )
        assertTrue(
            "夜のグラフがS25の画面幅に対して大きすぎます。",
            arcBounds.height <= maximumArcHeight,
        )
    }

    @Test
    fun usageThresholdCanBeChangedInFiveMinuteSteps() {
        val originalRule = AppUsageRule(
            packageName = "com.twitter.android",
            appLabel = "X",
            thresholdMinutes = 30,
            enabled = true,
        )
        var settings by mutableStateOf(
            UserSettings.default().copy(usageRules = listOf(originalRule)),
        )
        val actions = object : NeruGyakusanActions by NoOpNeruGyakusanActions {
            override fun changeUsageThreshold(packageName: String, deltaMinutes: Int) {
                settings = settings.copy(
                    usageRules = settings.usageRules.map { rule ->
                        if (rule.packageName == packageName) {
                            rule.copy(thresholdMinutes = rule.thresholdMinutes + deltaMinutes)
                        } else {
                            rule
                        }
                    },
                )
            }
        }
        composeRule.setContent {
            NeruGyakusanTheme {
                NeruGyakusanApp(
                    state = stateWithPlan().copy(settings = settings),
                    actions = actions,
                )
            }
        }

        composeRule.onNodeWithTag("apps_tab").performClick()
        composeRule.onNodeWithTag("threshold_plus_com.twitter.android").performClick()

        composeRule.onNodeWithText("35分").assertIsDisplayed()
    }

    @Test
    fun startupPermissionPromptExplainsTheFirstStepBeforeOpeningSystemPermission() {
        var continued = false
        val actions = object : NeruGyakusanActions by NoOpNeruGyakusanActions {
            override fun continuePermissionOnboarding() {
                continued = true
            }
        }
        composeRule.setContent {
            NeruGyakusanTheme {
                NeruGyakusanApp(
                    state = stateWithPlan().copy(
                        permissionPrompt = PermissionPrompt.NOTIFICATIONS,
                    ),
                    actions = actions,
                )
            }
        }

        composeRule.onNodeWithText("通知の許可").assertIsDisplayed()
        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
        composeRule.onNodeWithText(
            "就寝時刻と、設定した使用時間への到達を知らせるために使用します。",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("あとで").assertIsDisplayed()
        composeRule.onNodeWithText("通知を許可").performClick()

        assertTrue(continued)
    }

    @Test
    fun todayExplainsWhenTheBedtimeForTheNextWakePlanHasPassed() {
        composeRule.setContent {
            NeruGyakusanTheme {
                NeruGyakusanApp(
                    state = stateWithPlan().copy(bedtimePassed = true),
                    actions = NoOpNeruGyakusanActions,
                )
            }
        }

        composeRule.onNodeWithText("就寝目安を過ぎています").assertIsDisplayed()
    }

    private fun stateWithPlan(): NeruGyakusanUiState {
        val zone = ZoneId.of("Asia/Tokyo")
        return NeruGyakusanUiState(
            settings = UserSettings(
                sleep = SleepSettings.default(),
                usageRules = emptyList(),
                notificationStates = emptyList(),
            ),
            nextPlan = WakePlan(
                wakeAt = ZonedDateTime.of(2026, 8, 12, 5, 30, 0, 0, zone),
                bedtimeAt = ZonedDateTime.of(2026, 8, 11, 22, 30, 0, 0, zone),
                targetSleepMinutes = 7 * 60,
                source = WakeSource.DATE_OVERRIDE,
            ),
            permissions = PermissionUiState(
                notificationGranted = false,
                exactAlarmGranted = false,
                usageAccessGranted = false,
            ),
            usage = UsageUiState.AccessRequired,
            installedApps = emptyList(),
            bedtimeSchedule = BedtimeScheduleResult.PermissionRequired,
            message = null,
            permissionPrompt = null,
        )
    }
}
