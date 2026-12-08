package com.habittracker.bitra.feature.habitlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OliveGrowthTest {
    @Test
    fun noHoursMeansNoGrowth() {
        assertEquals(1f, OliveGrowth.scale(0), 0f)
    }

    @Test
    fun eachHourGrowsATinyBit() {
        val step = OliveGrowth.scale(1) - OliveGrowth.scale(0)
        assertTrue(step > 0f && step < 0.0005f)
    }

    @Test
    fun growthStopsAtTheLimit() {
        assertEquals(OliveGrowth.scale(OliveGrowth.MAX_HOURS), OliveGrowth.scale(10_000), 0f)
    }

    @Test
    fun fullGrowthIsFifteenPercent() {
        assertEquals(1.15f, OliveGrowth.scale(OliveGrowth.MAX_HOURS), 0.0001f)
    }

    @Test
    fun negativeCountsAreIgnored() {
        assertEquals(1f, OliveGrowth.scale(-5), 0f)
    }
}
