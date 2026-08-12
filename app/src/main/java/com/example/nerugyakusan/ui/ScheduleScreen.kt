package com.example.nerugyakusan.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nerugyakusan.domain.MAX_SLEEP_MINUTES
import com.example.nerugyakusan.domain.MIN_SLEEP_MINUTES
import com.example.nerugyakusan.domain.SLEEP_STEP_MINUTES
import com.example.nerugyakusan.domain.WeeklyWakeTime
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun ScheduleScreen(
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
            eyebrow = "PLAN / 起床から逆算",
            title = "起床予定",
            supporting = "普段の曜日予定と、用事がある日だけの予定を分けて登録できます。",
        )

        SectionTitle("目標睡眠時間", "変更後の就寝目安はすぐに再計算されます。")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    formatSleepDuration(state.settings.sleep.targetSleepMinutes),
                    style = MaterialTheme.typography.headlineMedium,
                )
                val preview = state.nextPlan?.bedtimeAt?.format(TIME_FORMATTER)
                Text(
                    if (preview == null) "就寝目安を表示する予定がありません。" else "次の就寝目安は $preview",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            ValueStepper(
                valueText = formatSleepDuration(state.settings.sleep.targetSleepMinutes),
                decreaseDescription = "睡眠時間を30分減らす",
                increaseDescription = "睡眠時間を30分増やす",
                onDecrease = { actions.changeSleepDuration(-SLEEP_STEP_MINUTES) },
                onIncrease = { actions.changeSleepDuration(SLEEP_STEP_MINUTES) },
                decreaseEnabled = state.settings.sleep.targetSleepMinutes > MIN_SLEEP_MINUTES,
                increaseEnabled = state.settings.sleep.targetSleepMinutes < MAX_SLEEP_MINUTES,
            )
        }

        SectionTitle("通常の曜日予定")
        state.settings.sleep.weeklyWakeTimes
            .sortedBy { it.dayOfWeek.value }
            .forEach { schedule ->
                WeeklyScheduleRow(schedule, actions)
            }

        SectionTitle(
            title = "日付指定の予定",
            supporting = "同じ日に曜日予定がある場合は、こちらを優先します。",
        )
        if (state.settings.sleep.dateWakeTimes.isEmpty()) {
            Text(
                "日付指定の予定はありません。",
                modifier = Modifier.padding(bottom = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            state.settings.sleep.dateWakeTimes.sortedBy { it.date }.forEach { schedule ->
                DateScheduleRow(
                    date = schedule.date,
                    time = schedule.time,
                    onTimeChange = { actions.saveDateWakeTime(schedule.date, it) },
                    onDelete = { actions.deleteDateWakeTime(schedule.date) },
                )
            }
        }
        AddDateScheduleButton(onSave = actions::saveDateWakeTime)
    }
}

@Composable
private fun WeeklyScheduleRow(
    schedule: WeeklyWakeTime,
    actions: NeruGyakusanActions,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            dayLabel(schedule.dayOfWeek),
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.SemiBold,
        )
        TimePickerButton(
            time = schedule.time,
            enabled = schedule.enabled,
            onTimeChange = { actions.changeWeeklyTime(schedule.dayOfWeek, it) },
        )
        Switch(
            checked = schedule.enabled,
            onCheckedChange = { actions.setWeeklyEnabled(schedule.dayOfWeek, it) },
        )
    }
}

@Composable
private fun DateScheduleRow(
    date: LocalDate,
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    onDelete: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 7.dp, bottom = 7.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(date.format(DATE_FORMATTER), modifier = Modifier.weight(1f))
            TimePickerButton(time = time, enabled = true, onTimeChange = onTimeChange)
            TextButton(onClick = onDelete) {
                Text("削除")
            }
        }
    }
}

@Composable
private fun TimePickerButton(
    time: LocalTime,
    enabled: Boolean,
    onTimeChange: (LocalTime) -> Unit,
) {
    val context = LocalContext.current
    Text(
        time.format(TIME_FORMATTER),
        modifier = Modifier
            .semantics { role = Role.Button }
            .clickable(enabled = enabled) {
                TimePickerDialog(
                    context,
                    { _, hour, minute -> onTimeChange(LocalTime.of(hour, minute)) },
                    time.hour,
                    time.minute,
                    true,
                ).show()
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun AddDateScheduleButton(onSave: (LocalDate, LocalTime) -> Unit) {
    val context = LocalContext.current
    OutlinedButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            val today = LocalDate.now()
            val dateDialog = DatePickerDialog(
                context,
                { _, year, month, day ->
                    val selectedDate = LocalDate.of(year, month + 1, day)
                    val initialTime = LocalTime.of(7, 0)
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onSave(selectedDate, LocalTime.of(hour, minute)) },
                        initialTime.hour,
                        initialTime.minute,
                        true,
                    ).show()
                },
                today.year,
                today.monthValue - 1,
                today.dayOfMonth,
            )
            dateDialog.datePicker.minDate = today.atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            dateDialog.show()
        },
    ) {
        Text("日付指定の予定を追加")
    }
}

private fun dayLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "月曜日"
    DayOfWeek.TUESDAY -> "火曜日"
    DayOfWeek.WEDNESDAY -> "水曜日"
    DayOfWeek.THURSDAY -> "木曜日"
    DayOfWeek.FRIDAY -> "金曜日"
    DayOfWeek.SATURDAY -> "土曜日"
    DayOfWeek.SUNDAY -> "日曜日"
}

private fun formatSleepDuration(minutes: Int): String {
    val hours = minutes / 60
    val remainder = minutes % 60
    return if (remainder == 0) "${hours}時間" else "${hours}時間${remainder}分"
}

private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("M月d日(E)")
