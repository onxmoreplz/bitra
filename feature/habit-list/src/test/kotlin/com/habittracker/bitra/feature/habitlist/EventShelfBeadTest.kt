package com.habittracker.bitra.feature.habitlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventShelfBeadTest {
    private val heights = (0..STEPS).map { bounceHeight(it.toFloat() / STEPS) }

    @Test
    fun itStartsAboveAndEndsOnTheShelf() {
        assertEquals(1f, heights.first(), 0.01f)
        assertEquals(0f, heights.last(), 0.02f)
    }

    @Test
    fun itNeverSinksBelowTheShelfOrJumps() {
        assertTrue(heights.all { it >= 0f })
        heights.zipWithNext().forEach { (a, b) -> assertTrue("$a → $b", kotlin.math.abs(a - b) < 0.06f) }
    }

    private companion object {
        const val STEPS = 100
    }
}
