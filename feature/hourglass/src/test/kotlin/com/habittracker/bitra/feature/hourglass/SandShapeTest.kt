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

    /** 렌더링한 유리의 눈금(`render_hourglass_still.py` 의 `etched`)과 같은 자리라야 한다. */
    @Test
    fun theLevelsMeetTheMarksOnTheGlass() {
        MARKS.forEach { (minutes, level) -> assertEquals(level, SandShape.upperLevel(minutes / 60f), 0.12f) }
    }

    private companion object {
        val MARKS = listOf(5 to 3.424f, 30 to 6.107f, 60 to 8.728f)
    }
}
