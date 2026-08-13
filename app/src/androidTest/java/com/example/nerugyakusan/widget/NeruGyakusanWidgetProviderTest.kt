package com.example.nerugyakusan.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.nerugyakusan.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NeruGyakusanWidgetProviderTest {
    @Test
    fun homeScreenWidgetProviderIsDeclared() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expected = ComponentName(
            context.packageName,
            "com.example.nerugyakusan.widget.NeruGyakusanWidgetProvider",
        )

        val isDeclared = AppWidgetManager.getInstance(context)
            .installedProviders
            .any { it.provider == expected }

        assertTrue("ホーム画面ウィジェットがOSへ登録されていません。", isDeclared)
    }

    @Test
    fun homeScreenWidgetUsesScheduledBedtimeLabel() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("就寝予定", context.getString(R.string.widget_next_bedtime))
    }
}
