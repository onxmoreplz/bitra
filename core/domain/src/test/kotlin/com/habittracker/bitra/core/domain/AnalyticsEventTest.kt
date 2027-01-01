package com.habittracker.bitra.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ANALYTICS-01: 사건은 Firebase 가 받는 모양이고, 사용자가 쓴 글이 실릴 수 없다. */
class AnalyticsEventTest {

    private val samples = listOf(
        AnalyticsEvent.HabitCreated(jarBeads = 100, dailyLimit = 10),
        AnalyticsEvent.BeadDropped(shared = true),
        AnalyticsEvent.JarSealed(jarBeads = 30),
        AnalyticsEvent.HabitLimitSignIn,
        AnalyticsEvent.HabitLimitUpgrade,
        AnalyticsEvent.ScreenViewed(Screen.DIARY),
        AnalyticsEvent.DiarySaved,
        AnalyticsEvent.HourglassStarted(minutes = 10),
        AnalyticsEvent.PaywallShown(PaywallSource.SETTINGS),
        AnalyticsEvent.PurchaseStarted(Plan.MONTH),
        AnalyticsEvent.PurchaseFinished(PurchaseOutcome.CANCELED, Plan.YEAR),
    )

    @Test
    fun namesAndKeysFitFirebaseRules() {
        val shape = Regex("[a-z][a-z0-9_]{0,39}")
        samples.forEach { event ->
            assertTrue("사건 이름 ${event.name}", shape.matches(event.name))
            event.params.keys.forEach { key -> assertTrue("매개변수 이름 $key", shape.matches(key)) }
            assertTrue("매개변수는 25개까지", event.params.size <= MAX_PARAMS)
        }
    }

    @Test
    fun namesAreUnique() {
        assertEquals(samples.size, samples.map { it.name }.toSet().size)
    }

    @Test
    fun paramsCarryTheNumbersTheyAreNamedFor() {
        assertEquals(
            mapOf("jar_beads" to 100L, "daily_limit" to 10L),
            AnalyticsEvent.HabitCreated(jarBeads = 100, dailyLimit = 10).params,
        )
        assertEquals(mapOf("shared" to 1L, "from_widget" to 0L), AnalyticsEvent.BeadDropped(shared = true).params)
        assertEquals(
            mapOf("shared" to 0L, "from_widget" to 1L),
            AnalyticsEvent.BeadDropped(shared = false, fromWidget = true).params,
        )
        assertEquals(mapOf("jar_beads" to 30L), AnalyticsEvent.JarSealed(jarBeads = 30).params)
    }

    @Test
    fun everyWordSentIsShortAndFixed() {
        val codes: List<AnalyticsCode> =
            Screen.entries + PaywallSource.entries + Plan.entries + PurchaseOutcome.entries
        codes.forEach { assertTrue(it.code, Regex("[a-z][a-z_]{0,35}").matches(it.code)) }
    }

    private companion object {
        const val MAX_PARAMS = 25
    }
}
