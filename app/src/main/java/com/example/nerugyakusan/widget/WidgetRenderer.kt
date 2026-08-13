package com.example.nerugyakusan.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.nerugyakusan.MainActivity
import com.example.nerugyakusan.R

object WidgetRenderer {
    fun update(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        model: WidgetDisplayModel,
    ) {
        if (appWidgetIds.isEmpty()) return
        appWidgetManager.updateAppWidget(appWidgetIds, remoteViews(context, model))
    }

    private fun remoteViews(context: Context, model: WidgetDisplayModel): RemoteViews {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val usageListIntent = Intent(context, WidgetUsageRemoteViewsService::class.java).apply {
            putStringArrayListExtra(
                WidgetUsageRemoteViewsService.EXTRA_USAGE_LINES,
                ArrayList(model.usageLines),
            )
            data = Uri.Builder()
                .scheme("nerugyakusan")
                .authority("widget-usage")
                .appendQueryParameter("content", model.usageLines.hashCode().toString())
                .appendQueryParameter("updated", model.updatedText)
                .build()
        }
        return RemoteViews(context.packageName, R.layout.neru_gyakusan_widget).apply {
            setTextViewText(R.id.widget_bedtime, model.bedtimeText)
            setTextViewText(R.id.widget_plan_summary, model.planSummaryText)
            setTextViewText(R.id.widget_updated, model.updatedText)
            setRemoteAdapter(R.id.widget_usage_list, usageListIntent)
            setOnClickPendingIntent(R.id.widget_root, openApp)
            setContentDescription(
                R.id.widget_root,
                buildString {
                    append(context.getString(R.string.app_name))
                    append("。次の就寝時刻")
                    append(model.bedtimeText)
                    append("。")
                    append(model.usageLines.joinToString("。"))
                },
            )
        }
    }
}
