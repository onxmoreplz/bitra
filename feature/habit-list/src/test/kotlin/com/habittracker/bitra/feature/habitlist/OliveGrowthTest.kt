package com.habittracker.bitra.feature.habitlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OliveGrowthTest {
    @Test
    fun noEntriesMeansNoGrowth() {
        assertEquals(1f, OliveGrowth.scale(0), 0f)
    }

    @Test
    fun eachEntryGrowsATinyBit() {
        val step = OliveGrowth.scale(1) - OliveGrowth.scale(0)
        assertTrue(step > 0f && step < 0.002f)
    }

    @Test
    fun growthStopsAtTheLimit() {
        assertEquals(OliveGrowth.scale(OliveGrowth.MAX_ENTRIES), OliveGrowth.scale(10_000), 0f)
    }

    @Test
    fun negativeCountsAreIgnored() {
        assertEquals(1f, OliveGrowth.scale(-5), 0f)
    }
}
