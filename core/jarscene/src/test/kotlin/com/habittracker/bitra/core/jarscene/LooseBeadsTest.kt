package com.habittracker.bitra.core.jarscene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/** 접시에 놓인 구슬 자리: 서로 파고들지 않고, 바닥에 놓인 것들은 접시 가운데에 모인다. */
class LooseBeadsTest {

    @Test
    fun beadsNeverOverlap() {
        val places = loosePlaces(MAX_LOOSE)
        for (i in places.indices) {
            for (j in 0 until i) {
                assertTrue("$i 와 $j 가 겹친다", distance(places[i], places[j]) >= 2f - TOLERANCE)
            }
        }
    }

    @Test
    fun beadsOnTheFloorAreCentred() {
        for (count in 1..MAX_LOOSE) {
            val floor = loosePlaces(count).filter { it.up == 0f }
            assertEquals(0f, floor.sumOf { it.x.toDouble() }.toFloat(), TOLERANCE)
            assertEquals(0f, floor.sumOf { it.z.toDouble() }.toFloat(), TOLERANCE)
        }
    }

    @Test
    fun placesAreCappedAndEmptyDishHasNone() {
        assertTrue(loosePlaces(0).isEmpty())
        assertEquals(MAX_LOOSE, loosePlaces(MAX_LOOSE + 1).size)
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
