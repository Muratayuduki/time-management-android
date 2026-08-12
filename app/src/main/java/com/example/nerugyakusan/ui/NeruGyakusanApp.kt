package com.example.nerugyakusan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

private enum class Destination(
    val label: String,
    val testTag: String,
) {
    TODAY("今日", "today_tab"),
    SCHEDULE("起床予定", "schedule_tab"),
    APPS("アプリ", "apps_tab"),
}

@Composable
fun NeruGyakusanApp(
    state: NeruGyakusanUiState,
    actions: NeruGyakusanActions,
    modifier: Modifier = Modifier,
) {
    if (state.storageError != null) {
        CorruptSettingsScreen(
            message = state.storageError,
            onReset = actions::resetCorruptSettings,
            modifier = modifier,
        )
        return
    }

    var destination by rememberSaveable { mutableStateOf(Destination.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        actions.clearMessage()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { item ->
                    val selected = destination == item
                    NavigationBarItem(
                        modifier = Modifier.testTag(item.testTag),
                        selected = selected,
                        onClick = { destination = item },
                        icon = {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 10.dp else 7.dp)
                                    .background(
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = CircleShape,
                                    ),
                            )
                        },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { contentPadding ->
        when (destination) {
            Destination.TODAY -> TodayScreen(state, actions, contentPadding)
            Destination.SCHEDULE -> ScheduleScreen(state, actions, contentPadding)
            Destination.APPS -> AppsScreen(state, actions, contentPadding)
        }
    }

    state.permissionPrompt?.let { prompt ->
        PermissionOnboardingDialog(
            prompt = prompt,
            onContinue = actions::continuePermissionOnboarding,
            onSkip = actions::skipPermissionOnboarding,
        )
    }
}

@Composable
private fun PermissionOnboardingDialog(
    prompt: PermissionPrompt,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val content = when (prompt) {
        PermissionPrompt.NOTIFICATIONS -> PermissionPromptContent(
            title = "通知の許可",
            step = "1 / 3",
            description = "就寝時刻と、設定した使用時間への到達を知らせるために使用します。",
            actionLabel = "通知を許可",
        )
        PermissionPrompt.EXACT_ALARM -> PermissionPromptContent(
            title = "正確なアラーム",
            step = "2 / 3",
            description = "設定した就寝時刻に、できるだけ正確に通知するために使用します。",
            actionLabel = "設定画面を開く",
        )
        PermissionPrompt.USAGE_ACCESS -> PermissionPromptContent(
            title = "利用状況へのアクセス",
            step = "3 / 3",
            description = "選んだアプリの本日の使用時間を確認し、設定した時間で知らせるために使用します。",
            actionLabel = "設定画面を開く",
        )
    }
    AlertDialog(
        onDismissRequest = onSkip,
        title = {
            androidx.compose.foundation.layout.Column {
                Text(content.title)
                Text(
                    content.step,
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        text = { Text(content.description) },
        confirmButton = {
            TextButton(onClick = onContinue) {
                Text(content.actionLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("あとで")
            }
        },
    )
}

private data class PermissionPromptContent(
    val title: String,
    val step: String,
    val description: String,
    val actionLabel: String,
)

@Composable
private fun CorruptSettingsScreen(
    message: String,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("設定を読み取れません", style = MaterialTheme.typography.headlineMedium)
            Text(
                message,
                modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onReset) {
                Text("設定を初期化")
            }
        }
    }
}

internal fun PaddingValues.contentBottomPadding(): androidx.compose.ui.unit.Dp =
    calculateBottomPadding() + 20.dp
