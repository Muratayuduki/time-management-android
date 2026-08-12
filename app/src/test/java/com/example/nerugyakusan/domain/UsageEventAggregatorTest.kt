package com.example.nerugyakusan.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageEventAggregatorTest {
    private val aggregator = UsageEventAggregator()
    private val targetPackage = "com.example.social"
    private val minute = 60_000L

    @Test
    fun `前面開始から一時停止までを合計する`() {
        val usage = aggregator.aggregate(
            events = listOf(
                event(atMinutes = 2, component = "Feed", UsageTransition.RESUMED),
                event(atMinutes = 12, component = "Feed", UsageTransition.PAUSED),
            ),
            windowStartMillis = 0,
            windowEndMillis = 30 * minute,
            packageNames = setOf(targetPackage),
        )

        assertEquals(10 * minute, usage.getValue(targetPackage))
    }

    @Test
    fun `日付境界より前に始まった利用は境界以降だけを数える`() {
        val usage = aggregator.aggregate(
            events = listOf(
                event(atMinutes = -10, component = "Feed", UsageTransition.RESUMED),
                event(atMinutes = 5, component = "Feed", UsageTransition.PAUSED),
            ),
            windowStartMillis = 0,
            windowEndMillis = 30 * minute,
            packageNames = setOf(targetPackage),
        )

        assertEquals(5 * minute, usage.getValue(targetPackage))
    }

    @Test
    fun `画面遷移で二つのActivityが重なっても二重計上しない`() {
        val usage = aggregator.aggregate(
            events = listOf(
                event(atMinutes = 0, component = "Feed", UsageTransition.RESUMED),
                event(atMinutes = 5, component = "Detail", UsageTransition.RESUMED),
                event(atMinutes = 6, component = "Feed", UsageTransition.PAUSED),
                event(atMinutes = 10, component = "Detail", UsageTransition.PAUSED),
            ),
            windowStartMillis = 0,
            windowEndMillis = 30 * minute,
            packageNames = setOf(targetPackage),
        )

        assertEquals(10 * minute, usage.getValue(targetPackage))
    }

    @Test
    fun `終了イベントがなければ確認時刻までを数える`() {
        val usage = aggregator.aggregate(
            events = listOf(
                event(atMinutes = 8, component = "Feed", UsageTransition.RESUMED),
            ),
            windowStartMillis = 0,
            windowEndMillis = 20 * minute,
            packageNames = setOf(targetPackage),
        )

        assertEquals(12 * minute, usage.getValue(targetPackage))
    }

    @Test
    fun `対象外パッケージは結果へ含めない`() {
        val usage = aggregator.aggregate(
            events = listOf(
                UsageEventRecord(
                    packageName = "com.example.other",
                    componentKey = "Other",
                    transition = UsageTransition.RESUMED,
                    timestampMillis = 0,
                ),
            ),
            windowStartMillis = 0,
            windowEndMillis = 10 * minute,
            packageNames = setOf(targetPackage),
        )

        assertEquals(mapOf(targetPackage to 0L), usage)
    }

    private fun event(
        atMinutes: Long,
        component: String,
        transition: UsageTransition,
    ) = UsageEventRecord(
        packageName = targetPackage,
        componentKey = component,
        transition = transition,
        timestampMillis = atMinutes * minute,
    )
}
