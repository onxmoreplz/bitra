package com.habittracker.bitra.core.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 30알용 작은 병: 가득 찬 높이가 큰 병의 100알과 비슷해야 "다 채웠다"는 느낌이 같다. */
class SmallJarTest {

    private fun fillFraction(world: BeadWorld): Float {
        repeat(world.capacity) { i ->
            world.addBead(Vec3(0.001f * (i % 3), world.jar.height * 0.9f, 0.001f * (i % 2)))
            repeat(STEPS_PER_BEAD) { world.step() }
        }
        repeat(SETTLE_STEPS) { world.step() }
        val top = world.positions().maxOf { it.y } + world.beadRadius
        return top / world.jar.height
    }

    @Test
    fun smallJarHoldsThirtyBeads() {
        val world = BeadWorld.tumbler(capacity = 30)
        assertEquals(30, world.capacity)
        assertTrue(world.jar.height < BeadWorld.TUMBLER_HEIGHT)
    }

    @Test
    fun fullSmallJarIsFilledLikeTheLargeOne() {
        val small = fillFraction(BeadWorld.tumbler(capacity = 30))
        val large = fillFraction(BeadWorld.tumbler(capacity = 100))
        println("fill small=$small large=$large")
        assertTrue("small jar fill $small", small in 0.70f..0.97f)
        assertTrue("small $small vs large ${large}", kotlin.math.abs(small - large) < 0.12f)
    }

    @Test
    fun defaultStillTheLargeJar() {
        assertEquals(100, BeadWorld.tumbler().capacity)
    }

    private companion object {
        const val STEPS_PER_BEAD = 20
        const val SETTLE_STEPS = 600
    }
}
