package com.example.habittracker.core.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JarShapeTest {

    private val jar = JarShape.barrel(height = 0.10f, baseRadius = 0.03f)

    @Test
    fun barrelIsWidestInTheMiddle() {
        val middle = jar.innerRadiusAt(0.05f)
        assertTrue(middle > jar.innerRadiusAt(0.01f))
        assertTrue(middle > jar.innerRadiusAt(0.10f))
    }

    @Test
    fun rimRadiusIsEightyPercentOfBase() {
        assertEquals(0.024f, jar.innerRadiusAt(0.10f), DELTA)
    }

    @Test
    fun outOfRangeHeightIsClampedToRimAndFloor() {
        assertEquals(jar.innerRadiusAt(0.10f), jar.innerRadiusAt(0.5f), DELTA)
        assertEquals(jar.innerRadiusAt(0f), jar.innerRadiusAt(-0.5f), DELTA)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonPositiveHeightIsRejected() {
        JarShape(height = 0f) { 0.01f }
    }

    private companion object {
        const val DELTA = 1e-6f
    }
}
