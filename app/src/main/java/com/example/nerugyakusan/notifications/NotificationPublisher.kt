package com.example.nerugyakusan.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.nerugyakusan.MainActivity
import com.example.nerugyakusan.R
import com.example.nerugyakusan.domain.UsageLimitDecision
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class NotificationPublisher(private val context: Context) {
    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    BEDTIME_CHANNEL_ID,
                    "就寝目安",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "登録した起床予定から逆算した就寝目安を知らせます。"
                },
                NotificationChannel(
                    USAGE_CHANNEL_ID,
                    "アプリ利用上限",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "選んだアプリの当日利用時間が設定値へ達したことを知らせます。"
                },
            ),
        )
    }

    fun hasPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

    fun postBedtime(wakeAtMillis: Long, targetSleepMinutes: Int): Boolean {
        if (!hasPermission()) return false

        val wakeTime = Instant.ofEpochMilli(wakeAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(TIME_FORMATTER)
        val sleepHours = targetSleepMinutes / 60
        val sleepRemainder = targetSleepMinutes % 60
        val sleepText = if (sleepRemainder == 0) {
            "${sleepHours}時間"
        } else {
            "${sleepHours}時間${sleepRemainder}分"
        }
        val notification = NotificationCompat.Builder(context, BEDTIME_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("そろそろ休む時間です")
            .setContentText("次の起床は${wakeTime}。${sleepText}眠るための目安です。")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "次の起床は${wakeTime}。${sleepText}眠るための目安です。予定はアプリで変更できます。",
                ),
            )
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        return notifySafely(BEDTIME_NOTIFICATION_ID, notification)
    }

    fun postUsage(decision: UsageLimitDecision.Notify): Boolean {
        if (!hasPermission()) return false

        val notification = NotificationCompat.Builder(context, USAGE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${decision.appLabel}の利用時間を確認")
            .setContentText(
                "今日は${decision.usedMinutes}分使っています。設定した${decision.thresholdMinutes}分に達しました。",
            )
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()

        return notifySafely(usageNotificationId(decision.packageName), notification)
    }

    private fun notifySafely(notificationId: Int, notification: android.app.Notification): Boolean =
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (error: SecurityException) {
            false
        }

    private fun openAppPendingIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun usageNotificationId(packageName: String): Int =
        USAGE_NOTIFICATION_ID_BASE + (packageName.hashCode() and 0x0FFF)

    private companion object {
        const val BEDTIME_CHANNEL_ID = "bedtime_reminders"
        const val USAGE_CHANNEL_ID = "usage_limits"
        const val BEDTIME_NOTIFICATION_ID = 1001
        const val USAGE_NOTIFICATION_ID_BASE = 2000
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
