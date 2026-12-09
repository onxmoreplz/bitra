package com.habittracker.bitra.core.jarscene

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettledPileTest {

    @Test
    fun givesOnePositionPerBeadAboveTheJarFloor() = runBlocking {
        val positions = settledPile(beadCount = 30, capacity = 30).positions

        assertEquals(30, positions.size)
        assertTrue(positions.all { it.y > 0f })
    }

    @Test
    fun theSamePileComesOutEveryTime() = runBlocking {
        assertEquals(settledPile(beadCount = 20).positions, settledPile(beadCount = 20).positions)
    }
}
