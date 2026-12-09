package com.habittracker.bitra.core.jarscene

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettledPositionsTest {

    @Test
    fun givesOnePositionPerBeadAboveTheJarFloor() = runBlocking {
        val positions = settledPositions(beadCount = 30, capacity = 30)

        assertEquals(30, positions.size)
        assertTrue(positions.all { it.y > 0f })
    }

    @Test
    fun theSamePileComesOutEveryTime() = runBlocking {
        assertEquals(settledPositions(beadCount = 20), settledPositions(beadCount = 20))
    }
}
