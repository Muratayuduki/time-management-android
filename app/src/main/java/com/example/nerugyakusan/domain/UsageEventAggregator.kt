package com.example.nerugyakusan.domain

class UsageEventAggregator {
    fun aggregate(
        events: List<UsageEventRecord>,
        windowStartMillis: Long,
        windowEndMillis: Long,
        packageNames: Set<String>,
    ): Map<String, Long> {
        require(windowEndMillis >= windowStartMillis) {
            "集計終了時刻は開始時刻以降である必要があります。"
        }

        val totals = packageNames.associateWith { 0L }.toMutableMap()
        val activeComponents = packageNames.associateWith { mutableSetOf<String>() }.toMutableMap()
        val activeSince = mutableMapOf<String, Long>()

        events.asSequence()
            .filter { it.packageName in packageNames }
            .filter { it.timestampMillis <= windowEndMillis }
            .sortedBy { it.timestampMillis }
            .forEach { event ->
                val components = activeComponents.getValue(event.packageName)
                val wasActive = components.isNotEmpty()

                when (event.transition) {
                    UsageTransition.RESUMED -> components += event.componentKey
                    UsageTransition.PAUSED,
                    UsageTransition.STOPPED,
                    -> components -= event.componentKey
                }

                val isActive = components.isNotEmpty()
                if (!wasActive && isActive) {
                    activeSince[event.packageName] = event.timestampMillis
                } else if (wasActive && !isActive) {
                    val startedAt = activeSince.remove(event.packageName) ?: event.timestampMillis
                    totals[event.packageName] = totals.getValue(event.packageName) + overlapMillis(
                        startedAt = startedAt,
                        endedAt = event.timestampMillis,
                        windowStartMillis = windowStartMillis,
                        windowEndMillis = windowEndMillis,
                    )
                }
            }

        activeSince.forEach { (packageName, startedAt) ->
            totals[packageName] = totals.getValue(packageName) + overlapMillis(
                startedAt = startedAt,
                endedAt = windowEndMillis,
                windowStartMillis = windowStartMillis,
                windowEndMillis = windowEndMillis,
            )
        }

        return totals
    }

    private fun overlapMillis(
        startedAt: Long,
        endedAt: Long,
        windowStartMillis: Long,
        windowEndMillis: Long,
    ): Long {
        val clippedStart = maxOf(startedAt, windowStartMillis)
        val clippedEnd = minOf(endedAt, windowEndMillis)
        return (clippedEnd - clippedStart).coerceAtLeast(0L)
    }
}
