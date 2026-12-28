package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.physics.ImpactEvent
import com.habittracker.bitra.core.physics.ImpactEvent.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImpactFeedbackGateTest {

    private val gate = ImpactFeedbackGate(capacity = 10)

    private fun steps(count: Int) = repeat(count) { gate.onStep() }

    /** 구슬이 닿기 전에 더미가 들썩이며 낸 충돌은 아무리 세도 소리를 내지 않는다. */
    @Test
    fun thePileMovingByItselfIsSilent() {
        gate.onDrop(5)
        steps(1)
        assertNull(gate.pick(listOf(ImpactEvent(1, 3f, Surface.BEAD, 2), ImpactEvent(0, 3f, Surface.FLOOR))))
    }

    @Test
    fun theFallingBeadIsHeardWhicheverSideOfThePairItIs() {
        gate.onDrop(5)
        steps(3)
        val hit = gate.pick(listOf(ImpactEvent(1, 3f, Surface.BEAD, 2), ImpactEvent(2, 1f, Surface.BEAD, 5)))
        assertEquals(5, hit?.bead)
        assertEquals(1f, hit?.speed)
        assertTrue(hit?.isFirst == true)
    }

    @Test
    fun touchingTwoThingsAtOnceSoundsOnceAndTheNextBounceSoundsAgain() {
        gate.onDrop(5)
        steps(3)
        assertTrue(gate.pick(listOf(ImpactEvent(5, 1f, Surface.FLOOR)))?.isFirst == true)
        steps(1)
        assertNull(gate.pick(listOf(ImpactEvent(5, 0.8f, Surface.WALL))))
        steps(3)
        assertFalse(gate.pick(listOf(ImpactEvent(5, 0.5f, Surface.FLOOR)))?.isFirst != false)
    }

    @Test
    fun aBeadGoesQuietAfterItsLastBounce() {
        gate.onDrop(5)
        val heard = (1..20).count {
            steps(2)
            gate.pick(listOf(ImpactEvent(5, 1f, Surface.FLOOR))) != null
        }
        assertEquals(5, heard)
        gate.onDrop(6)
        steps(61)
        assertNull(gate.pick(listOf(ImpactEvent(6, 1f, Surface.FLOOR))))
    }
}
