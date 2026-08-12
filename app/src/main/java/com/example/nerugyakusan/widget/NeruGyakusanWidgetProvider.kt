package com.example.nerugyakusan.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

class NeruGyakusanWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        WidgetUpdateScheduler(context).enqueue()
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler(context).enqueue()
    }
}
