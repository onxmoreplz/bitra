package com.habittracker.bitra.feature.hourglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

class SandTurnTest {
    private val shares = listOf(1f / 60f, 5f / 60f, 25f / 60f, 1f)
    private val frames = (0..FRAMES).map { it / FRAMES.toFloat() }

    /** 쌓인 더미에서 시작해 위 칸에 담긴 모양으로 끝난다: 앞뒤 그림과 이어지는 자리가 튀지 않는다. */
    @Test
    fun theTurnStartsAndEndsWithTheStillShapes() = shares.forEach { share ->
        val turn = SandTurn(share)
        assertSame(share, SandTurn.resting(share)!!, turn.at(SandSlide.at(0f))!!)
        assertSame(share, SandTurn.held(share)!!, turn.at(SandSlide.at(1f))!!)
    }

    /** 한 프레임(1/60초) 사이에 모래의 가운데가 훌쩍 옮겨 가거나 크기가 바뀌지 않는다. */
    @Test
    fun theSandNeverJumps() = shares.forEach { share ->
        val turn = SandTurn(share)
        val bodies = frames.map { turn.at(SandSlide.at(it))!!.outline }
        bodies.zipWithNext().forEachIndexed { i, (before, after) ->
            val a = centre(before)
            val b = centre(after)
            assertTrue("$share at $i", hypot(a.x - b.x, a.z - b.z) < LONGEST_STEP)
            assertTrue("$share at $i", abs(area(after) - area(before)) < area(before) * MOST_CHANGE)
        }
    }

    /** 유리와 함께 되돌려 보면 모래는 늘 제 칸의 유리 안에 있다. */
    @Test
    fun theSandNeverLeavesTheGlass() = shares.forEach { share ->
        val turn = SandTurn(share)
        frames.forEach { frame ->
            val moment = SandSlide.at(frame)
            val angle = Math.toRadians(moment.turned.toDouble()).toFloat()
            turn.at(moment)!!.outline.forEach {
                val x = it.x * cos(angle) - it.z * sin(angle)
                val z = it.x * sin(angle) + it.z * cos(angle)
                assertTrue("$share at $frame", z < SLACK && -z < GlassShape.MIDDLE + FRONT)
                val depth = (-z).coerceIn(0f, GlassShape.REACH - SandShape.FLOOR)
                val wall = max(GlassShape.inside(depth), GlassShape.inside(max(0f, depth - FRONT)))
                assertTrue("$share at $frame", abs(x) < wall + SLACK)
            }
        }
    }

    /** 모래는 처음에는 유리에 실려 함께 기울고, 버티는 각도를 넘어야 흘러내린다. */
    @Test
    fun theSandRidesWithTheGlassBeforeItSlides() {
        val early = SandSlide.at(0.12f)
        assertTrue(early.turned > 1f)
        assertEquals(early.turned, early.left - SandSlide.Resting.left, 0.5f)
        val middle = SandSlide.at(0.4f)
        assertTrue(middle.turned > middle.right)
        assertTrue(middle.flow > 0.5f)
    }

    private fun assertSame(share: Float, expected: SandBody, actual: SandBody) {
        val a = centre(expected.outline)
        val b = centre(actual.outline)
        assertEquals("$share", a.x, b.x, SLACK)
        assertEquals("$share", a.z, b.z, SLACK)
    }

    private fun area(outline: List<SandPoint>): Float {
        var twice = 0f
        outline.forEachIndexed { i, a ->
            val b = outline[(i + 1) % outline.size]
            twice += a.x * b.z - b.x * a.z
        }
        return abs(twice) / 2f
    }

    private fun centre(outline: List<SandPoint>): SandPoint {
        var twice = 0f
        var x = 0f
        var z = 0f
        outline.forEachIndexed { i, a ->
            val b = outline[(i + 1) % outline.size]
            val piece = a.x * b.z - b.x * a.z
            twice += piece
            x += (a.x + b.x) * piece
            z += (a.z + b.z) * piece
        }
        return SandPoint(x / (twice * THIRDS), z / (twice * THIRDS))
    }

    private companion object {
        const val FRAMES = 103
        const val LONGEST_STEP = 1.1f
        const val MOST_CHANGE = 0.12f
        const val SLACK = 0.06f
        const val THIRDS = 3f

        /** 위에서 내려다보므로 바닥의 앞쪽 테두리는 이만큼 낮게 그려진다. */
        const val FRONT = 0.3f
    }
}
