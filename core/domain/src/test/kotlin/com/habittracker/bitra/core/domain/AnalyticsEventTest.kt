package com.habittracker.bitra.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ANALYTICS-01: 사건은 Firebase 가 받는 모양이고, 글자가 실릴 수 없다. */
class AnalyticsEventTest {

    private val samples = listOf(
        AnalyticsEvent.HabitCreated(jarBeads = 100, dailyLimit = 10),
        AnalyticsEvent.BeadDropped(shared = true),
        AnalyticsEvent.JarSealed(jarBeads = 30),
        AnalyticsEvent.HabitLimitSignIn,
        AnalyticsEvent.HabitLimitUpgrade,
        AnalyticsEvent.PaywallShown,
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
        assertEquals(mapOf("shared" to 1L), AnalyticsEvent.BeadDropped(shared = true).params)
        assertEquals(mapOf("shared" to 0L), AnalyticsEvent.BeadDropped(shared = false).params)
        assertEquals(mapOf("jar_beads" to 30L), AnalyticsEvent.JarSealed(jarBeads = 30).params)
    }

    private companion object {
        const val MAX_PARAMS = 25
    }
}
