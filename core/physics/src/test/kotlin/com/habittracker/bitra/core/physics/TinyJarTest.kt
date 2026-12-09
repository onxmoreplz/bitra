package com.habittracker.bitra.core.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 14알용 아주 작은 병: 가득 찬 높이가 다른 병과 비슷해야 "다 채웠다"는 느낌이 같다. */
class TinyJarTest {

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
    fun tinyJarHoldsFourteenBeads() {
        val world = BeadWorld.tumbler(capacity = 14)
        assertEquals(14, world.capacity)
        assertTrue(world.jar.height < BeadWorld.SMALL_TUMBLER_HEIGHT)
    }

    @Test
    fun fullTinyJarIsFilledLikeTheLargeOne() {
        val tiny = fillFraction(BeadWorld.tumbler(capacity = 14))
        val large = fillFraction(BeadWorld.tumbler(capacity = 100))
        println("fill tiny=$tiny large=$large")
        assertTrue("tiny jar fill $tiny", tiny in 0.70f..0.97f)
        assertTrue("tiny $tiny vs large $large", kotlin.math.abs(tiny - large) < 0.12f)
    }

    @Test
    fun beadsNeverLeaveTheTinyJar() {
        val world = BeadWorld.tumbler(capacity = 14)
        fillFraction(world)
        world.positions().forEach { p ->
            assertTrue("above rim: ${p.y}", p.y <= world.jar.height)
            assertTrue("below floor: ${p.y}", p.y >= 0f)
        }
    }

    private companion object {
        const val STEPS_PER_BEAD = 20
        const val SETTLE_STEPS = 600
    }
}
