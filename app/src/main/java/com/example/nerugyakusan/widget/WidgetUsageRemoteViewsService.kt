package com.example.nerugyakusan.widget

import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.nerugyakusan.R

class WidgetUsageRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = UsageLinesFactory(
        packageName = applicationContext.packageName,
        usageLines = intent.getStringArrayListExtra(EXTRA_USAGE_LINES).orEmpty(),
    )

    private class UsageLinesFactory(
        private val packageName: String,
        private val usageLines: List<String>,
    ) : RemoteViewsFactory {
        override fun onCreate() = Unit

        override fun onDataSetChanged() = Unit

        override fun onDestroy() = Unit

        override fun getCount(): Int = usageLines.size

        override fun getViewAt(position: Int): RemoteViews? = usageLines.getOrNull(position)?.let { line ->
            RemoteViews(packageName, R.layout.widget_usage_line).apply {
                setTextViewText(R.id.widget_usage_line, line)
            }
        }

        override fun getLoadingView(): RemoteViews? = null

        override fun getViewTypeCount(): Int = 1

        override fun getItemId(position: Int): Long = position.toLong()

        override fun hasStableIds(): Boolean = true
    }

    companion object {
        const val EXTRA_USAGE_LINES = "com.example.nerugyakusan.widget.USAGE_LINES"
    }
}
