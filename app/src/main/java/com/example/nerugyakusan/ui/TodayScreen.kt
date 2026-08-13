package com.example.nerugyakusan.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.nerugyakusan.domain.WakePlan
import com.example.nerugyakusan.notifications.BedtimeScheduleResult
import com.example.nerugyakusan.ui.theme.Dawn
import com.example.nerugyakusan.ui.theme.MoonPaper
import com.example.nerugyakusan.ui.theme.NightInk
import com.example.nerugyakusan.ui.theme.QuietMint
import com.example.nerugyakusan.ui.theme.Twilight
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun TodayScreen(
    state: NeruGyakusanUiState,
    actions: NeruGyakusanActions,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 20.dp,
                top = contentPadding.calculateTopPadding() + 18.dp,
                end = 20.dp,
                bottom = contentPadding.contentBottomPadding(),
            ),
    ) {
        ScreenHeading(
            eyebrow = "TODAY / 次の予定",
            title = "次に休む時間",
            supporting = "起床予定から、必要な睡眠時間を逆算しています。",
        )
        NightArcPanel(state.nextPlan, state.bedtimePassed)

        PermissionQuickActions(state.permissions, actions)

        SectionTitle("就寝通知")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("就寝目安に通知する", fontWeight = FontWeight.SemiBold)
                Text(
                    bedtimeScheduleText(state.bedtimeSchedule),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(
                checked = state.settings.bedtimeReminderEnabled,
                onCheckedChange = actions::setBedtimeReminderEnabled,
            )
        }

        SectionTitle(
            title = "今日の対象アプリ",
            supporting = "当日0:00からの前面表示時間です。",
        )
        UsageSummary(state, actions)
    }
}

@Composable
private fun NightArcPanel(plan: WakePlan?, bedtimePassed: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
            .background(NightInk, RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        if (plan == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 54.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("起床予定がありません", color = MoonPaper)
                Text(
                    "「起床予定」から曜日または日付を設定してください。",
                    modifier = Modifier.padding(top = 6.dp),
                    color = MoonPaper.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            return@Box
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                TimeLabel(
                    label = "就寝目安",
                    time = plan.bedtimeAt.format(TIME_FORMATTER),
                    color = QuietMint,
                    modifier = Modifier.weight(1f),
                )
                TimeLabel(
                    label = "起床",
                    time = plan.wakeAt.format(TIME_FORMATTER),
                    color = Dawn,
                    modifier = Modifier.weight(1f),
                    endAligned = true,
                )
            }
            if (bedtimePassed) {
                Text(
                    "就寝目安を過ぎています",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    color = Dawn,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            NightArc(
                plan = plan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .padding(horizontal = 30.dp, vertical = 8.dp),
            )
            Text(
                plan.wakeAt.format(DATE_FORMATTER) +
                    " ・ 睡眠目標 " + formatDuration(plan.targetSleepMinutes),
                color = MoonPaper.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun TimeLabel(
    label: String,
    time: String,
    color: Color,
    modifier: Modifier = Modifier,
    endAligned: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (endAligned) Alignment.End else Alignment.Start,
    ) {
        Text(label, color = color, style = MaterialTheme.typography.labelLarge)
        Text(
            time,
            color = MoonPaper,
            maxLines = 1,
            style = MaterialTheme.typography.displayLarge,
        )
    }
}

@Composable
private fun NightArc(
    plan: WakePlan,
    modifier: Modifier = Modifier,
) {
    val bedtime = plan.bedtimeAt.toLocalTime()
    val startDegrees = ((bedtime.hour * 60 + bedtime.minute) / 1440f * 360f) - 90f
    val sweepDegrees = plan.targetSleepMinutes / 1440f * 360f
    val description = "${plan.bedtimeAt.format(TIME_FORMATTER)}から" +
        "${plan.wakeAt.format(TIME_FORMATTER)}まで、${formatDuration(plan.targetSleepMinutes)}の夜の弧"

    Canvas(
        modifier = modifier.semantics { contentDescription = description },
    ) {
        val strokeWidth = 9.dp.toPx()
        val markerRadius = 9.dp.toPx()
        val diameter = (minOf(size.width, size.height) - markerRadius * 2f)
            .coerceAtLeast(0f)
        val arcSize = Size(diameter, diameter)
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        drawArc(
            color = Twilight.copy(alpha = 0.45f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
            color = QuietMint,
            startAngle = startDegrees,
            sweepAngle = sweepDegrees,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokeWidth, cap = StrokeCap.Round),
        )

        val center = Offset(topLeft.x + diameter / 2f, topLeft.y + diameter / 2f)
        val radius = diameter / 2f
        val startPoint = pointOnCircle(center, radius, startDegrees)
        val endPoint = pointOnCircle(center, radius, startDegrees + sweepDegrees)
        drawCircle(QuietMint, radius = 7.dp.toPx(), center = startPoint)
        val triangleRadius = markerRadius
        val triangle = Path().apply {
            moveTo(endPoint.x, endPoint.y - triangleRadius)
            lineTo(endPoint.x - triangleRadius, endPoint.y + triangleRadius)
            lineTo(endPoint.x + triangleRadius, endPoint.y + triangleRadius)
            close()
        }
        drawPath(triangle, Dawn)
    }
}

private fun pointOnCircle(center: Offset, radius: Float, degrees: Float): Offset {
    val radians = Math.toRadians(degrees.toDouble())
    return Offset(
        x = center.x + radius * cos(radians).toFloat(),
        y = center.y + radius * sin(radians).toFloat(),
    )
}

@Composable
private fun PermissionQuickActions(
    permissions: PermissionUiState,
    actions: NeruGyakusanActions,
) {
    Text(
        "通知の準備",
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleMedium,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PermissionButton(
            label = "通知",
            granted = permissions.notificationGranted,
            onClick = actions::requestNotificationPermission,
            tag = "notification_permission_button",
            modifier = Modifier.weight(1f),
        )
        PermissionButton(
            label = "時刻",
            granted = permissions.exactAlarmGranted,
            onClick = actions::openExactAlarmSettings,
            tag = "exact_alarm_permission_button",
            modifier = Modifier.weight(1f),
        )
        PermissionButton(
            label = "利用状況",
            granted = permissions.usageAccessGranted,
            onClick = actions::openUsageAccessSettings,
            tag = "usage_permission_button",
            modifier = Modifier.weight(1f),
        )
    }
    if (!permissions.notificationGranted ||
        !permissions.exactAlarmGranted ||
        !permissions.usageAccessGranted
    ) {
        Text(
            "未許可の項目を押すと、必要な端末設定を開きます。予定の閲覧と編集は許可なしでも使えます。",
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun PermissionButton(
    label: String,
    granted: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier,
) {
    OutlinedButton(
        modifier = modifier.testTag(tag),
        onClick = onClick,
        enabled = !granted,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
    ) {
        Text(if (granted) "$label ✓" else "$label 設定", textAlign = TextAlign.Center)
    }
}

@Composable
private fun UsageSummary(
    state: NeruGyakusanUiState,
    actions: NeruGyakusanActions,
) {
    if (state.settings.usageRules.isEmpty()) {
        Text(
            "対象アプリはまだありません。「アプリ」から追加できます。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    when (val usage = state.usage) {
        UsageUiState.AccessRequired -> Text(
            "利用状況アクセスがないため、使用時間を取得できません。",
            color = MaterialTheme.colorScheme.error,
        )
        is UsageUiState.Unavailable -> Text(usage.message, color = MaterialTheme.colorScheme.error)
        UsageUiState.Loading -> Text("使用時間を確認しています…")
        is UsageUiState.Available -> {
            state.settings.usageRules.forEach { rule ->
                val usedMinutes = ((usage.usageMillisByPackage[rule.packageName] ?: 0L) / 60_000L).toInt()
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(rule.appLabel, fontWeight = FontWeight.SemiBold)
                        Text("$usedMinutes / ${rule.thresholdMinutes}分")
                    }
                    LinearProgressIndicator(
                        progress = { (usedMinutes.toFloat() / rule.thresholdMinutes).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 7.dp),
                    )
                }
            }
        }
    }
    Button(
        modifier = Modifier.fillMaxWidth(),
        onClick = actions::refreshUsage,
    ) {
        Text("使用時間を更新")
    }
    Text(
        "確認は約15分間隔です。端末の省電力設定により、通知が遅れる場合があります。",
        modifier = Modifier.padding(top = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun bedtimeScheduleText(result: BedtimeScheduleResult): String = when (result) {
    is BedtimeScheduleResult.Scheduled ->
        "${result.plan.bedtimeAt.format(TIME_FORMATTER)}に予約済み"
    BedtimeScheduleResult.Disabled -> "現在はオフです。"
    BedtimeScheduleResult.PermissionRequired -> "正確な時刻で送るには「時刻」の設定が必要です。"
    BedtimeScheduleResult.NoPlan -> "未来の就寝目安がありません。"
    is BedtimeScheduleResult.Failure -> result.message
}

private fun formatDuration(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (minutes == 0) "${hours}時間" else "${hours}時間${minutes}分"
}

private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("M月d日(E)")
