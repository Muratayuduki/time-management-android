package com.example.nerugyakusan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UsageLimitEvaluatorTest {
    private val evaluator = UsageLimitEvaluator()
    private val today = LocalDate.of(2026, 8, 12)
    private val rule = AppUsageRule(
        packageName = "com.twitter.android",
        appLabel = "X",
        thresholdMinutes = 30,
        enabled = true,
    )

    @Test
    fun `上限未満なら通知しない`() {
        val decision = evaluator.evaluate(
            rule = rule,
            usageMillis = 29 * 60_000L,
            today = today,
            lastNotifiedDate = null,
        )

        assertTrue(decision is UsageLimitDecision.NoNotification)
    }

    @Test
    fun `上限ちょうどで通知する`() {
        val decision = evaluator.evaluate(
            rule = rule,
            usageMillis = 30 * 60_000L,
            today = today,
            lastNotifiedDate = null,
        ) as UsageLimitDecision.Notify

        assertEquals(30, decision.usedMinutes)
        assertEquals(30, decision.thresholdMinutes)
    }

    @Test
    fun `同じ日に通知済みなら二重通知しない`() {
        val decision = evaluator.evaluate(
            rule = rule,
            usageMillis = 45 * 60_000L,
            today = today,
            lastNotifiedDate = today,
        )

        assertTrue(decision is UsageLimitDecision.NoNotification)
    }

    @Test
    fun `翌日なら再び通知できる`() {
        val decision = evaluator.evaluate(
            rule = rule,
            usageMillis = 31 * 60_000L,
            today = today.plusDays(1),
            lastNotifiedDate = today,
        )

        assertTrue(decision is UsageLimitDecision.Notify)
    }

    @Test
    fun `無効なルールなら上限を超えても通知しない`() {
        val decision = evaluator.evaluate(
            rule = rule.copy(enabled = false),
            usageMillis = 60 * 60_000L,
            today = today,
            lastNotifiedDate = null,
        )

        assertTrue(decision is UsageLimitDecision.NoNotification)
    }
}
