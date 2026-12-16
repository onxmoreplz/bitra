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
    fun vaseIsWidestAtThirtyPercentAndPinchedBelowTheMouth() {
        assertEquals(0.03f, vase.innerRadiusAt(0.03f), DELTA)
        val neck = vase.innerRadiusAt(0.086f)
        assertTrue("neck $neck narrower than mouth", neck < vase.innerRadiusAt(0.10f))
        assertTrue("neck $neck narrower than belly", neck < vase.innerRadiusAt(0.05f))
    }

    @Test
    fun vaseHasAWideFlatBottom() {
        assertEquals(0.03f * 0.82f, vase.innerRadiusAt(0f), DELTA)
    }

    @Test
    fun vaseHoldsEveryPointOfTheOldTeardropJar() {
        // 저장된 구슬 위치(이전 물방울형 병)가 새 병 밖으로 나가지 않는다 (ARCH-05)
        val old = JarShape.teardrop(height = 0.1085f, maxRadius = 0.0307f)
        val new = BeadWorld.tumbler().jar
        var y = 0f
        while (y <= 0.092f) {
            assertTrue("y=$y", new.innerRadiusAt(y) >= old.innerRadiusAt(y))
            y += 0.002f
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonPositiveHeightIsRejected() {
        JarShape(height = 0f) { 0.01f }
    }

    private companion object {
        const val DELTA = 1e-5f
    }
}
