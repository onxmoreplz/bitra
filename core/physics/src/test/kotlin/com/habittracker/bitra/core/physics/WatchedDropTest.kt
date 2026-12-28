package com.habittracker.bitra.core.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/** 화면에서 떨어뜨리는 구슬([PhysicsConfig.Watched]): 위에서 들어와 튕기되, 병과 더미의 규칙은 그대로 지킨다. */
class WatchedDropTest {

    private val spawnRise = 0.03f

    /** 기본 물리로 쌓은 더미를 화면용 병에 옮겨 놓는다 (앱과 같은 순서). */
    private fun watchedJar(beads: Int): BeadWorld {
        val pile = BeadWorld.tumbler()
        repeat(beads) { i ->
            val side = if (i % 2 == 0) 0.004f else -0.004f
            pile.addBead(Vec3(side, pile.jar.height, side / 2), Vec3(0f, -0.2f, 0f))
            repeat(STEPS_BETWEEN) { pile.step() }
        }
        while (!pile.isSettled()) pile.step()
        return BeadWorld.tumbler(PhysicsConfig.Watched).also { jar ->
            pile.positions().forEach { jar.addBead(it) }
            jar.restAtCurrentPositions()
        }
    }

    private fun BeadWorld.dropFromAbove(): Int = addBead(Vec3(0.002f, jar.height + spawnRise, 0f), Vec3(0f, -0.2f, 0f))

    @Test
    fun theBeadComesInThroughTheMouthInsteadOfAppearingAtTheRim() {
        val jar = watchedJar(beads = 0)
        val bead = jar.dropFromAbove()
        jar.step()
        assertTrue("y=${jar.positionOf(bead).y}", jar.positionOf(bead).y > jar.jar.height)
        repeat(STEPS_PER_SECOND) { jar.step() }
        assertTrue(jar.positionOf(bead).y < jar.jar.height / 2)
    }

    @Test
    fun theBeadBouncesOnThePileAndSettles() {
        val jar = watchedJar(beads = 30)
        val bead = jar.dropFromAbove()
        var lowest = Float.MAX_VALUE
        var rebound = 0f
        while (!jar.isSettled()) {
            val before = jar.positionOf(bead).y
            jar.step()
            val now = jar.positionOf(bead).y
            if (now > before) rebound = maxOf(rebound, now - before)
            lowest = minOf(lowest, now)
        }
        assertTrue("never bounced", rebound > 0f)
        assertTrue(lowest >= jar.beadRadius - TOLERANCE)
    }

    @Test
    fun aFullJarKeepsEveryBeadInsideAndApart() {
        val jar = watchedJar(beads = 95)
        repeat(5) {
            jar.dropFromAbove()
            repeat(STEPS_BETWEEN * 4) { jar.step() }
        }
        while (!jar.isSettled()) jar.step()
        val p = jar.positions()
        assertEquals(100, p.size)
        p.forEachIndexed { i, b ->
            assertTrue("bead $i above the rim: ${b.y}", b.y <= jar.jar.height)
            val limit = jar.jar.innerRadiusAt(b.y) - jar.beadRadius
            assertTrue("bead $i through the wall", sqrt(b.x * b.x + b.z * b.z) <= limit + TOLERANCE)
        }
        var closest = Float.MAX_VALUE
        for (i in p.indices) for (j in i + 1 until p.size) closest = minOf(closest, (p[i] - p[j]).length())
        assertTrue("closest $closest", closest >= jar.beadRadius * 2f * MIN_SEPARATION)
    }

    private companion object {
        const val STEPS_PER_SECOND = 60
        const val STEPS_BETWEEN = 15
        const val TOLERANCE = 1e-5f
        const val MIN_SEPARATION = 0.9f
    }
}
