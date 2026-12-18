package com.habittracker.bitra.core.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * TEST-02: 물리 결과는 정확한 좌표를 맞히기 어려우므로 깨지면 안 되는 성질(불변식)을 검증한다.
 */
class BeadWorldTest {

    @Test
    fun beadsNeverLeaveTheJarWhileFalling() {
        val world = BeadWorld.tumbler()
        val violations = mutableListOf<String>()
        dropBeads(world, count = 100) { step ->
            for (i in 0 until world.beadCount) {
                val p = world.positionOf(i)
                if (p.y < world.beadRadius - TOLERANCE) violations += "step $step bead $i below floor: y=${p.y}"
                if (p.y < world.jar.height) {
                    val limit = world.jar.innerRadiusAt(p.y) - world.beadRadius
                    val radial = sqrt(p.x * p.x + p.z * p.z)
                    if (radial > limit + TOLERANCE) violations += "step $step bead $i through wall: $radial > $limit"
                }
            }
        }
        assertTrue(violations.take(5).joinToString("\n"), violations.isEmpty())
    }

    @Test
    fun pileFallsAsleepAfterTheLastBead() {
        assertTrue("pile did not settle", settledPile.settled)
    }

    @Test
    fun settledBeadsDoNotDeeplyOverlap() {
        val p = settledPile.positions
        var minDistance = Float.MAX_VALUE
        for (i in p.indices) for (j in i + 1 until p.size) minDistance = minOf(minDistance, (p[i] - p[j]).length())
        val diameter = BeadWorld.TUMBLER_BEAD_RADIUS * 2f
        assertTrue("closest pair ${minDistance / diameter} of a diameter", minDistance >= diameter * MIN_SEPARATION)
    }

    /**
     * 앱의 실제 경로 (ARCH-05): 화면을 열 때마다 저장된 "처음 멈춘 위치"로 무더기를 놓고 한 알을 더 떨어뜨린 뒤,
     * 새 구슬의 위치만 저장한다. 저장된 위치는 다시 고치지 않으므로 서로 겹친 채 복원될 수 있다.
     * 그래도 멈춘 뒤에는 깊게 겹치거나 벽·바닥을 뚫지 않아야 한다.
     */
    @Test
    fun pileRestoredFromFirstRestPositionsStaysSeparated() {
        val random = Random(seed = 42)
        val saved = mutableListOf<Vec3>()
        lateinit var world: BeadWorld
        repeat(REOPEN_CYCLES) {
            world = BeadWorld.tumbler()
            saved.forEach { world.addBead(it) }
            world.addBead(spawnPoint(world, random), velocity = Vec3(0f, DROP_SPEED, 0f))
            settle(world)
            assertTrue("pile did not settle after reopen ${it + 1}", world.isSettled())
            saved += world.positionOf(world.beadCount - 1)
        }
        val p = world.positions()
        var minDistance = Float.MAX_VALUE
        for (i in p.indices) for (j in i + 1 until p.size) minDistance = minOf(minDistance, (p[i] - p[j]).length())
        val diameter = world.beadRadius * 2f
        assertTrue("closest pair ${minDistance / diameter} of a diameter", minDistance >= diameter * MIN_SEPARATION)
        p.forEachIndexed { i, b ->
            assertTrue("bead $i below floor: y=${b.y}", b.y >= world.beadRadius - TOLERANCE)
            val limit = world.jar.innerRadiusAt(b.y) - world.beadRadius
            assertTrue("bead $i through wall", sqrt(b.x * b.x + b.z * b.z) <= limit + TOLERANCE)
        }
    }

    @Test
    fun hundredBeadsFitBelowTheRim() {
        val top = settledPile.positions.maxOf { it.y } + BeadWorld.TUMBLER_BEAD_RADIUS
        assertTrue("pile top $top above rim ${BeadWorld.TUMBLER_HEIGHT}", top <= BeadWorld.TUMBLER_HEIGHT)
    }

    @Test
    fun sleepingWorldDoesNotMove() {
        val world = BeadWorld.tumbler()
        dropBeads(world, count = 20)
        settle(world)
        val before = world.positions()
        repeat(STEPS_PER_SECOND * 5) { world.step() }
        assertEquals(before, world.positions())
    }

    @Test
    fun addingABeadWakesTheWorld() {
        val world = BeadWorld.tumbler()
        dropBeads(world, count = 5)
        settle(world)
        assertTrue(world.isSettled())
        world.addBead(spawnPoint(world, Random(1)))
        assertFalse(world.isSettled())
    }

    @Test
    fun restoredPileCanBePutToSleepAtOnce() {
        val source = BeadWorld.tumbler()
        dropBeads(source, count = 5)
        settle(source)
        val saved = source.positions()
        val restored = BeadWorld.tumbler()
        saved.forEach { restored.addBead(it) }
        restored.restAtCurrentPositions()
        assertTrue(restored.isSettled())
        restored.step()
        assertEquals(saved, restored.positions())
        restored.addBead(spawnPoint(restored, Random(1)))
        assertFalse(restored.isSettled())
    }

    @Test
    fun removeLastBeadDropsOnlyTheNewestBead() {
        val world = BeadWorld.tumbler()
        dropBeads(world, count = 3)
        val first = world.positionOf(0)
        world.removeLastBead()
        assertEquals(2, world.beadCount)
        assertEquals(first, world.positionOf(0))
    }

    @Test
    fun sameInputGivesSameResult() {
        // PHY-02: 고정 타임스텝, 엔진 내부에서 시계를 읽지 않음 → 결정적
        val a = BeadWorld.tumbler().also { dropBeads(it, count = 30) }
        val b = BeadWorld.tumbler().also { dropBeads(it, count = 30) }
        assertEquals(a.positions(), b.positions())
    }

    @Test
    fun copyPositionsIntoMatchesPositions() {
        val world = BeadWorld.tumbler()
        dropBeads(world, count = 4)
        val out = FloatArray(world.capacity * BeadWorld.AXES)
        world.copyPositionsInto(out)
        world.positions().forEachIndexed { i, p ->
            assertEquals(p, Vec3(out[i * 3], out[i * 3 + 1], out[i * 3 + 2]))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun copyPositionsIntoRejectsTooSmallArray() {
        val world = BeadWorld.tumbler()
        dropBeads(world, count = 2)
        world.copyPositionsInto(FloatArray(5))
    }

    @Test(expected = IllegalStateException::class)
    fun addingBeyondCapacityFails() {
        val world = BeadWorld(JarShape.teardrop(0.05f, 0.02f), beadRadius = 0.005f, capacity = 1)
        world.addBead(Vec3(0f, 0.02f, 0f))
        world.addBead(Vec3(0f, 0.03f, 0f))
    }

    private class SettledPile(val positions: List<Vec3>, val settled: Boolean)

    private companion object {
        const val STEPS_PER_SECOND = 60
        const val STEPS_BETWEEN_BEADS = 15
        const val TOLERANCE = 1e-5f
        const val MIN_SEPARATION = 0.9f
        const val SPAWN_HEIGHT_ABOVE_RIM = 0.03f
        const val SPAWN_SPREAD = 0.4f
        const val DROP_SPEED = -0.2f
        const val MAX_SETTLE_SECONDS = 10
        const val REOPEN_CYCLES = 80

        /** 100알을 떨어뜨려 쌓은 결과. 여러 테스트가 공유한다 (시뮬레이션 비용 절감). */
        val settledPile: SettledPile by lazy {
            val world = BeadWorld.tumbler()
            dropBeads(world, count = 100)
            SettledPile(positions = settle(world).positions(), settled = world.isSettled())
        }

        fun spawnPoint(world: BeadWorld, random: Random): Vec3 {
            val angle = random.nextFloat() * 2f * Math.PI.toFloat()
            val radius = random.nextFloat() * world.jar.innerRadiusAt(world.jar.height) * SPAWN_SPREAD
            return Vec3(radius * cos(angle), world.jar.height + SPAWN_HEIGHT_ABOVE_RIM, radius * sin(angle))
        }

        fun dropBeads(world: BeadWorld, count: Int, onStep: (Int) -> Unit = {}) {
            val random = Random(seed = 42)
            var step = 0
            repeat(count) {
                world.addBead(spawnPoint(world, random), velocity = Vec3(0f, DROP_SPEED, 0f))
                repeat(STEPS_BETWEEN_BEADS) {
                    world.step()
                    onStep(step++)
                }
            }
        }

        fun settle(world: BeadWorld): BeadWorld {
            var steps = 0
            while (!world.isSettled() && steps < STEPS_PER_SECOND * MAX_SETTLE_SECONDS) {
                world.step()
                steps++
            }
            return world
        }
    }
}
