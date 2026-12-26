package com.habittracker.bitra.feature.hourglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class SandTurnTest {
    @Test
    fun theSandKeepsItsSizeWhileTheGlassTurns() {
        listOf(2f, 12f, 40f).forEach { size ->
            (0..180 step 15).forEach { degrees ->
                assertEquals("$size at $degrees", size, SandTurn.area(SandTurn.leaning(degrees.toFloat(), size)), 0.05f)
            }
        }
    }

    /** 바닥 모서리까지의 거리보다 멀리 나가는 모래는 유리를 뚫은 것이다. */
    @Test
    fun theSandNeverLeavesTheGlass() {
        val corner = hypot(GlassShape.MIDDLE, GlassShape.outside(GlassShape.REACH / 2))
        (0..180 step 15).forEach { degrees ->
            SandTurn.leaning(degrees.toFloat(), 40f).forEach { assertTrue(hypot(it.x, it.z) < corner) }
        }
    }

    /** 다 돌면 모래는 목 위에, 돌기 전에는 목 아래에 있다. */
    @Test
    fun theSandMovesFromBelowTheNeckToAboveIt() {
        assertTrue(SandTurn.leaning(0f, 12f).all { it.z <= 0f })
        assertTrue(SandTurn.leaning(180f, 12f).all { it.z >= -0.01f })
    }
}
