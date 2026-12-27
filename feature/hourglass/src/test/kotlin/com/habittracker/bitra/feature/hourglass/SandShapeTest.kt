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
        assertTrue(SandTurn.resting(1f)!!.outline.all { it.x < GlassShape.RADIUS - GlassShape.WALL })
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
            val rim = SandTurn.resting(minutes / 60f)!!.top.last()
            // 살짝 내려다보이므로 벽에 닿은 자리는 제 높이보다 조금 낮게 그려진다
            val wall = listOf(GlassShape.reach(-rim.z), GlassShape.reach(-rim.z - 0.3f))
            assertTrue("$minutes", rim.x > wall.min() - 0.05f && rim.x < wall.max() + 0.05f)
        }
    }

    private companion object {
        val UPPER = listOf(5 to 4.11f, 25 to 6.84f, 60 to 9.53f)
        val PEAKS = listOf(5 to 2.14f, 25 to 4.28f, 60 to 6.97f)
    }
}
