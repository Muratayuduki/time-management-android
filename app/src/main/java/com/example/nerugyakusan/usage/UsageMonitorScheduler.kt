package com.example.nerugyakusan.usage

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class UsageMonitorScheduler(context: Context) {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    fun ensureScheduled() {
        val request = PeriodicWorkRequestBuilder<UsageLimitCheckWorker>(
            MINIMUM_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        ).build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun checkNow() {
        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            androidx.work.ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<UsageLimitCheckWorker>().build(),
        )
    }

    private companion object {
        const val MINIMUM_INTERVAL_MINUTES = 15L
        const val PERIODIC_WORK_NAME = "usage-limit-periodic-check"
        const val IMMEDIATE_WORK_NAME = "usage-limit-immediate-check"
    }
}
