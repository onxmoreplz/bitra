package com.example.habittracker.core.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/** PHY-03: 충돌은 세기와 함께 이벤트로 내보낸다. */
class ImpactEventTest {

    @Test
    fun droppedBeadFirstHitsTheFloorAtFreeFallSpeed() {
        val world = BeadWorld.tumbler()
        val dropHeight = 0.05f
        world.addBead(Vec3(0f, world.beadRadius + dropHeight, 0f))
        val impacts = collect(world, seconds = 1)
        val first = impacts.first()
        assertEquals(ImpactEvent.Surface.FLOOR, first.surface)
        val freeFall = sqrt(2f * GRAVITY * dropHeight)
        // 공기 저항(damping)과 서브스텝 이산화로 자유낙하보다 약간 느릴 수 있다
        assertTrue("speed ${first.speed} vs free fall $freeFall", first.speed in freeFall * 0.8f..freeFall * 1.05f)
    }

    @Test
    fun beadLandingOnAnotherBeadEmitsBeadImpact() {
        val world = BeadWorld.tumbler()
        world.addBead(Vec3(0f, world.beadRadius, 0f))
        collect(world, seconds = 1)
        world.addBead(Vec3(0f, 0.06f, 0f))
        val impacts = collect(world, seconds = 1)
        assertTrue(impacts.toString(), impacts.any { it.surface == ImpactEvent.Surface.BEAD })
    }

    @Test
    fun restingBeadEmitsNoImpacts() {
        val world = BeadWorld.tumbler()
        world.addBead(Vec3(0f, world.beadRadius, 0f))
        val impacts = collect(world, seconds = 2)
        assertTrue(impacts.toString(), impacts.isEmpty())
    }

    @Test
    fun drainClearsRecordedImpacts() {
        val world = BeadWorld.tumbler()
        world.addBead(Vec3(0f, 0.05f, 0f))
        repeat(STEPS_PER_SECOND) { world.step() }
        assertTrue(world.drainImpacts().isNotEmpty())
        assertTrue(world.drainImpacts().isEmpty())
    }

    private fun collect(world: BeadWorld, seconds: Int): List<ImpactEvent> {
        val all = mutableListOf<ImpactEvent>()
        repeat(STEPS_PER_SECOND * seconds) {
            world.step()
            all += world.drainImpacts()
        }
        return all
    }

    private companion object {
        const val STEPS_PER_SECOND = 60
        const val GRAVITY = 9.81f
    }
}
