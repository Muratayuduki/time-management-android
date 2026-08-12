package com.example.nerugyakusan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nerugyakusan.domain.AppUsageRule
import com.example.nerugyakusan.domain.MAX_USAGE_THRESHOLD_MINUTES
import com.example.nerugyakusan.domain.MIN_USAGE_THRESHOLD_MINUTES
import com.example.nerugyakusan.domain.USAGE_THRESHOLD_STEP_MINUTES
import com.example.nerugyakusan.usage.InstalledApp
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun AppsScreen(
    state: NeruGyakusanUiState,
    actions: NeruGyakusanActions,
    contentPadding: PaddingValues,
) {
    var showAppPicker by remember { mutableStateOf(false) }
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
            eyebrow = "USAGE / 気づくための上限",
            title = "対象アプリ",
            supporting = "アプリを止めるのではなく、自分で決めた時間へ達したことを知らせます。",
        )

        SectionTitle("利用状況アクセス")
        StatusCard(
            title = "端末の使用時間",
            status = if (state.permissions.usageAccessGranted) "許可済み" else "未許可",
            description = if (state.permissions.usageAccessGranted) {
                "当日0:00からの使用時間を端末内で確認できます。"
            } else {
                "未許可のため、使用時間を0分として表示せず、取得できない状態にしています。"
            },
            action = if (state.permissions.usageAccessGranted) null else {
                {
                    OutlinedButton(onClick = actions::openUsageAccessSettings) {
                        Text("設定")
                    }
                }
            },
        )

        SectionTitle(
            title = "通知するアプリ",
            supporting = "上限はアプリごとに5分単位で変更できます。初期値は30分です。",
        )
        if (state.settings.usageRules.isEmpty()) {
            Text(
                "対象アプリはまだありません。",
                modifier = Modifier.padding(bottom = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            state.settings.usageRules.forEach { rule ->
                UsageRuleCard(
                    rule = rule,
                    usedMinutes = state.usedMinutes(rule.packageName),
                    onThresholdChange = { actions.changeUsageThreshold(rule.packageName, it) },
                    onEnabledChange = { actions.setUsageRuleEnabled(rule.packageName, it) },
                    onDelete = { actions.deleteUsageRule(rule.packageName) },
                )
            }
        }

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showAppPicker = true },
        ) {
            Text("監視するアプリを追加")
        }
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            onClick = actions::refreshUsage,
            enabled = state.permissions.usageAccessGranted,
        ) {
            Text("使用時間を更新")
        }
        Text(
            usageExplanation(state.usage),
            modifier = Modifier.padding(top = 10.dp),
            color = if (state.usage is UsageUiState.Unavailable) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "バックグラウンド確認は約15分間隔です。Dozeや省電力設定により、上限到達後の通知が遅れる場合があります。",
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    if (showAppPicker) {
        AppPickerDialog(
            installedApps = state.installedApps,
            excludedPackages = state.settings.usageRules.mapTo(mutableSetOf()) { it.packageName },
            onDismiss = { showAppPicker = false },
            onSelect = { app ->
                actions.addUsageRule(app)
                showAppPicker = false
            },
        )
    }
}

@Composable
private fun UsageRuleCard(
    rule: AppUsageRule,
    usedMinutes: Int?,
    onThresholdChange: (Int) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rule.appLabel, fontWeight = FontWeight.SemiBold)
                    Text(
                        usedMinutes?.let { "今日は${it}分" } ?: "使用時間を取得できません",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(checked = rule.enabled, onCheckedChange = onEnabledChange)
            }
            if (usedMinutes != null) {
                LinearProgressIndicator(
                    progress = { (usedMinutes.toFloat() / rule.thresholdMinutes).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("通知する上限", style = MaterialTheme.typography.bodyMedium)
                ValueStepper(
                    valueText = "${rule.thresholdMinutes}分",
                    decreaseDescription = "${rule.appLabel}の上限を5分減らす",
                    increaseDescription = "${rule.appLabel}の上限を5分増やす",
                    onDecrease = { onThresholdChange(-USAGE_THRESHOLD_STEP_MINUTES) },
                    onIncrease = { onThresholdChange(USAGE_THRESHOLD_STEP_MINUTES) },
                    decreaseEnabled = rule.thresholdMinutes > MIN_USAGE_THRESHOLD_MINUTES,
                    increaseEnabled = rule.thresholdMinutes < MAX_USAGE_THRESHOLD_MINUTES,
                    decreaseTag = "threshold_minus_${rule.packageName}",
                    increaseTag = "threshold_plus_${rule.packageName}",
                )
            }
            TextButton(
                modifier = Modifier.align(Alignment.End),
                onClick = onDelete,
            ) {
                Text("対象から削除")
            }
        }
    }
}

@Composable
private fun AppPickerDialog(
    installedApps: List<InstalledApp>,
    excludedPackages: Set<String>,
    onDismiss: () -> Unit,
    onSelect: (InstalledApp) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val availableApps = remember(installedApps, excludedPackages, query) {
        installedApps.filter { app ->
            app.packageName !in excludedPackages &&
                (query.isBlank() ||
                    app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("監視するアプリを追加") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("アプリ名を検索") },
                    singleLine = true,
                )
                if (availableApps.isEmpty()) {
                    Text(
                        "追加できる起動可能アプリがありません。",
                        modifier = Modifier.padding(top = 18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .padding(top = 8.dp),
                    ) {
                        items(availableApps, key = { it.packageName }) { app ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(app) }
                                    .padding(vertical = 11.dp),
                            ) {
                                Text(
                                    app.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    app.packageName,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
    )
}

private fun NeruGyakusanUiState.usedMinutes(packageName: String): Int? {
    val available = usage as? UsageUiState.Available ?: return null
    return ((available.usageMillisByPackage[packageName] ?: 0L) / 60_000L).toInt()
}

private fun usageExplanation(usage: UsageUiState): String = when (usage) {
    UsageUiState.Loading -> "使用時間を確認しています…"
    UsageUiState.AccessRequired -> "利用状況アクセスがないため、使用時間を取得できません。"
    is UsageUiState.Unavailable -> usage.message
    is UsageUiState.Available -> {
        val time = usage.measuredAt.atZone(ZoneId.systemDefault()).format(TIME_FORMATTER)
        "$time に更新しました。"
    }
}

private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")
