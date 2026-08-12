package com.example.nerugyakusan.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.nerugyakusan.domain.UsageEventAggregator
import com.example.nerugyakusan.domain.UsageEventRecord
import com.example.nerugyakusan.domain.UsageTransition
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface UsageQueryResult {
    data class Success(
        val usageMillisByPackage: Map<String, Long>,
        val measuredAt: Instant,
    ) : UsageQueryResult

    data object AccessRequired : UsageQueryResult

    data class Unavailable(val message: String) : UsageQueryResult
}

class AndroidUsageStatsSource(
    context: Context,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val accessChecker: UsageAccessChecker = UsageAccessChecker(context),
    private val aggregator: UsageEventAggregator = UsageEventAggregator(),
) {
    private val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)

    fun queryToday(packageNames: Set<String>): UsageQueryResult {
        if (!accessChecker.hasAccess()) {
            return UsageQueryResult.AccessRequired
        }
        if (packageNames.isEmpty()) {
            return UsageQueryResult.Success(emptyMap(), clock.instant())
        }

        val now = clock.instant()
        val zone = ZoneId.systemDefault()
        val todayStart = LocalDate.now(clock).atStartOfDay(zone).toInstant()
        val lookbackStart = LocalDate.now(clock).minusDays(1).atStartOfDay(zone).toInstant()
        val rawEvents = usageStatsManager.queryEvents(
            lookbackStart.toEpochMilli(),
            now.toEpochMilli(),
        ) ?: return UsageQueryResult.Unavailable(
            "端末のロック解除後に、もう一度使用時間を更新してください。",
        )

        val events = buildList {
            val event = UsageEvents.Event()
            while (rawEvents.hasNextEvent()) {
                rawEvents.getNextEvent(event)
                val transition = event.toTransition() ?: continue
                add(
                    UsageEventRecord(
                        packageName = event.packageName ?: continue,
                        componentKey = event.className ?: "${event.packageName}:activity",
                        transition = transition,
                        timestampMillis = event.timeStamp,
                    ),
                )
            }
        }

        return UsageQueryResult.Success(
            usageMillisByPackage = aggregator.aggregate(
                events = events,
                windowStartMillis = todayStart.toEpochMilli(),
                windowEndMillis = now.toEpochMilli(),
                packageNames = packageNames,
            ),
            measuredAt = now,
        )
    }

    private fun UsageEvents.Event.toTransition(): UsageTransition? = when (eventType) {
        UsageEvents.Event.ACTIVITY_RESUMED -> UsageTransition.RESUMED
        UsageEvents.Event.ACTIVITY_PAUSED -> UsageTransition.PAUSED
        UsageEvents.Event.ACTIVITY_STOPPED -> UsageTransition.STOPPED
        else -> null
    }
}
