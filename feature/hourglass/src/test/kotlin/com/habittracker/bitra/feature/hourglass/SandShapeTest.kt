package com.habittracker.bitra.feature.hourglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SandShapeTest {
    private val shares = (0..60).map { it / 60f }

    @Test
    fun moreSandAlwaysStandsHigher() {
        shares.zipWithNext { less, more ->
            assertTrue("upper $less", SandShape.upperLevel(more) > SandShape.upperLevel(less))
            assertTrue("lower $less", SandShape.lowerLevel(more) >= SandShape.lowerLevel(less))
        }
    }

    @Test
    fun aFullHourStaysInsideTheGlass() {
        assertTrue(SandShape.upperLevel(1f) < GlassShape.REACH)
        assertTrue(SandShape.peak(1f) < GlassShape.MIDDLE)
        assertTrue(SandTurn.resting(1f).all { it.x < GlassShape.RADIUS - GlassShape.WALL })
    }

    /** 그림을 만든 스크립트(`render_hourglass.py`)로 잰 값과 같아야 모래가 유리에 맞는다. */
    @Test
    fun theLevelsMatchTheRenderedGlass() {
        UPPER.forEach { (minutes, level) -> assertEquals(level, SandShape.upperLevel(minutes / 60f), 0.12f) }
        PEAKS.forEach { (minutes, peak) -> assertEquals(peak, SandShape.peak(minutes / 60f), 0.12f) }
    }

    /** 비탈은 유리벽에서 끊기지 않고 이어진다. */
    @Test
    fun theHeapMeetsTheGlassAtItsRim() {
        listOf(10, 25, 60).forEach { minutes ->
            val level = SandShape.lowerLevel(minutes / 60f)
            val rim = SandShape.rim(level)
            assertEquals(GlassShape.reach(GlassShape.REACH - rim), SandShape.heapRadius(level, rim), 0.02f)
        }
    }

    private companion object {
        val UPPER = listOf(5 to 3.80f, 25 to 6.61f, 60 to 9.33f)
        val PEAKS = listOf(5 to 2.28f, 25 to 4.52f, 60 to 7.30f)
    }
}
