package com.example.nerugyakusan.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
}
