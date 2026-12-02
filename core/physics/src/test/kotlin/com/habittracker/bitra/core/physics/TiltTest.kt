package com.habittracker.bitra.core.physics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt
import kotlin.random.Random

class TiltTest {

    private val config = PhysicsConfig()

    private fun fullJar(): BeadWorld {
        val world = BeadWorld.tumbler(config)
        val random = Random(SEED)
        repeat(world.capacity) {
            val dx = (random.nextFloat() - 0.5f) * SPREAD
            val dz = (random.nextFloat() - 0.5f) * SPREAD
            world.addBead(Vec3(dx, BeadWorld.TUMBLER_HEIGHT * 0.9f, dz))
            repeat(STEPS_BETWEEN_DROPS) { world.step() }
        }
        repeat(SETTLE_STEPS) { world.step() }
        return world
    }

    @Test
    fun tiltIsClampedEvenWhenUpsideDown() {
        val (x, y, z) = clampTilt(Vec3(0.1f, 1f, 0f), config.maxTiltDegrees)
        val angle = Math.toDegrees(acos(-y.toDouble()))
        assertTrue("angle $angle", abs(angle - config.maxTiltDegrees) < 0.01)
        assertTrue("tilts toward +x", x > 0f)
        assertTrue("unit length", abs(sqrt((x * x + y * y + z * z).toDouble()) - 1.0) < 1e-4)
    }

    @Test
    fun beadsStayInsideTheJarWhenShakenUpsideDown() {
        val world = fullJar()
        val directions = listOf(Vec3(0f, 1f, 0.01f), Vec3(1f, 0f, 0f), Vec3(-1f, 1f, 0f), Vec3(0f, -1f, 1f))
        repeat(SHAKES) { shake ->
            world.gravity.tilt(directions[shake % directions.size])
            repeat(STEPS_PER_SHAKE) { world.step() }
            world.positions().forEach { p ->
                assertTrue("above rim: ${p.y}", p.y <= BeadWorld.TUMBLER_HEIGHT - world.beadRadius + EPS)
                assertTrue("below floor: ${p.y}", p.y >= world.beadRadius - EPS)
            }
        }
    }

    @Test
    fun tiltingWakesThePileAndMovesBeadsVisibly() {
        val world = fullJar()
        assertTrue(world.isSettled())
        val before = world.positions()
        world.gravity.tilt(Vec3(1f, -1f, 0f))
        assertFalse(world.isSettled())
        repeat(SETTLE_STEPS) { world.step() }
        val moved = before.indices.maxOf { i ->
            val after = world.positionOf(i)
            sqrt((after.x - before[i].x).let { it * it } + (after.z - before[i].z).let { it * it })
        }
        // JVM 측정: 30도에서 평균 8~11mm, 최대 14~20mm 움직인다 (지름 약 5cm 병)
        assertTrue("some bead should move at least 5mm: ${moved * 1000}mm", moved > VISIBLE_MOVE)
    }

    @Test
    fun tinyTiltDoesNotWakeTheWorld() {
        val world = fullJar()
        world.gravity.tilt(Vec3(0.01f, -1f, 0f)) // 약 0.6도
        assertTrue(world.isSettled())
    }

    private companion object {
        const val STEPS_BETWEEN_DROPS = 6
        const val SETTLE_STEPS = 900
        const val SHAKES = 12
        const val STEPS_PER_SHAKE = 40
        const val EPS = 1e-4f
        const val SEED = 42
        const val SPREAD = 0.02f
        const val VISIBLE_MOVE = 0.005f
    }
}
