package com.habittracker.bitra.core.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JarShapeTest {

    private val jar = JarShape.teardrop(height = 0.10f, maxRadius = 0.03f)

    @Test
    fun teardropIsWidestNearTheBottomThird() {
        val widest = jar.innerRadiusAt(0.03f)
        assertEquals(0.03f, widest, DELTA)
        assertTrue(widest > jar.innerRadiusAt(0.0f))
        assertTrue(widest > jar.innerRadiusAt(0.06f))
    }

    @Test
    fun mouthIsHalfOfTheWidest() {
        assertEquals(0.015f, jar.innerRadiusAt(0.10f), DELTA)
    }

    @Test
    fun widensSteadilyFromMouthToBelly() {
        var previous = jar.innerRadiusAt(0.10f)
        for (step in 1..7) {
            val radius = jar.innerRadiusAt(0.10f - step * 0.01f)
            assertTrue("not wider at step $step", radius > previous)
            previous = radius
        }
    }

    @Test
    fun outOfRangeHeightIsClampedToRimAndFloor() {
        assertEquals(jar.innerRadiusAt(0.10f), jar.innerRadiusAt(0.5f), DELTA)
        assertEquals(jar.innerRadiusAt(0f), jar.innerRadiusAt(-0.5f), DELTA)
    }

    private val vase = JarShape.vase(height = 0.10f, maxRadius = 0.03f)

    @Test
    fun vaseHasAStraightBodyAndAPinchedNeck() {
        assertEquals(0.03f, vase.innerRadiusAt(0.03f), DELTA)
        assertEquals(0.03f, vase.innerRadiusAt(0.045f), 0.03f * BODY_WOBBLE)
        val neck = vase.innerRadiusAt(0.086f)
        assertTrue("neck $neck narrower than mouth", neck < vase.innerRadiusAt(0.10f))
        assertTrue("neck $neck narrower than belly", neck < vase.innerRadiusAt(0.05f))
    }

    @Test
    fun vaseBottomIsAsWideAsTheBody() {
        assertEquals(0.03f, vase.innerRadiusAt(0f), DELTA)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonPositiveHeightIsRejected() {
        JarShape(height = 0f) { 0.01f }
    }

    private companion object {
        const val DELTA = 1e-5f

        /** 곧은 몸통도 곡선으로 이어 반지름이 0.2% 안에서 출렁인다. */
        const val BODY_WOBBLE = 0.002f
    }
}
