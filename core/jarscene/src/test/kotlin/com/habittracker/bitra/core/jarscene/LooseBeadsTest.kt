package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.model.BeadColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/** 접시에 놓인 구슬 자리: 서로 파고들지 않고, 바닥에 놓인 것들은 접시 가운데에 모인다. */
class LooseBeadsTest {

    @Test
    fun beadsNeverOverlap() {
        for (i in LoosePlaces.indices) {
            for (j in 0 until i) {
                assertTrue("$i 와 $j 가 겹친다", distance(LoosePlaces[i], LoosePlaces[j]) >= 2f - TOLERANCE)
            }
        }
    }

    @Test
    fun beadsOnTheFloorAreCentred() {
        for (count in 1..MAX_LOOSE) {
            val middle = looseMiddle(count)
            val floor = LoosePlaces.take(count).filter { it.up == 0f }
            assertEquals(0f, floor.sumOf { (it.x - middle.x).toDouble() }.toFloat(), TOLERANCE)
            assertEquals(0f, floor.sumOf { (it.z - middle.y).toDouble() }.toFloat(), TOLERANCE)
        }
    }

    @Test
    fun everyDailyBeadHasAPlace() {
        assertEquals(MAX_LOOSE, LoosePlaces.size)
    }

    /** 구슬을 집어 가도 남은 구슬의 자리는 처음 놓은 수로 정한다. */
    @Test
    fun takingBeadsKeepsThePlaces() {
        val pile = LoosePile(List(5) { BeadColor.WOOD })
        assertEquals(5, pile.places)
        assertEquals(5, LoosePile(pile.colors.dropLast(2), places = pile.places).places)
    }

    /** 구슬 크기는 같고 병만 작아지므로, 작은 병일수록 병에 견준 구슬이 크다. */
    @Test
    fun beadsLookBiggerInSmallerJars() {
        val large = JarSceneLayout.beadToJarHeight(100)
        val small = JarSceneLayout.beadToJarHeight(30)
        val tiny = JarSceneLayout.beadToJarHeight(14)
        assertTrue(large < small && small < tiny)
        assertEquals(0.113f, large, 0.005f)
    }

    private fun distance(a: LoosePlace, b: LoosePlace): Float {
        val dx = a.x - b.x
        val dy = a.up - b.up
        val dz = a.z - b.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private companion object {
        const val TOLERANCE = 0.01f
    }
}
