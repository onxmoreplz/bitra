package com.example.habittracker.core.physics

import org.junit.Assert.assertEquals
import org.junit.Test

class Vec3Test {

    @Test
    fun lengthOfThreeFourZeroIsFive() {
        assertEquals(5f, Vec3(3f, 4f, 0f).length(), DELTA)
    }

    @Test
    fun plusAndMinusAreInverse() {
        val a = Vec3(1f, -2f, 3.5f)
        val b = Vec3(0.25f, 4f, -1f)
        assertEquals(a, a + b - b)
    }

    @Test
    fun timesScalesEveryAxis() {
        assertEquals(Vec3(2f, -4f, 7f), Vec3(1f, -2f, 3.5f) * 2f)
    }

    private companion object {
        const val DELTA = 1e-6f
    }
}
