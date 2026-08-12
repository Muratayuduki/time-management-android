package com.example.nerugyakusan.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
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
        return RemoteViews(context.packageName, R.layout.neru_gyakusan_widget).apply {
            setTextViewText(R.id.widget_bedtime, model.bedtimeText)
            setTextViewText(R.id.widget_plan_summary, model.planSummaryText)
            setTextViewText(R.id.widget_updated, model.updatedText)
            setTextViewText(R.id.widget_more_apps, model.moreAppsText.orEmpty())
            setViewVisibility(
                R.id.widget_more_apps,
                if (model.moreAppsText == null) View.INVISIBLE else View.VISIBLE,
            )
            val lineIds = intArrayOf(
                R.id.widget_usage_line_1,
                R.id.widget_usage_line_2,
                R.id.widget_usage_line_3,
            )
            lineIds.forEachIndexed { index, viewId ->
                val line = model.usageLines.getOrNull(index)
                setTextViewText(viewId, line.orEmpty())
                setViewVisibility(viewId, if (line == null) View.GONE else View.VISIBLE)
            }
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
