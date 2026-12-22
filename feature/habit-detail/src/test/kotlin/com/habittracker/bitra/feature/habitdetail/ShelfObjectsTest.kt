package com.habittracker.bitra.feature.habitdetail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfObjectsTest {

    @Test
    fun theSameMemberAlwaysGetsTheSameObject() {
        assertEquals(ShelfObjects.indexFor("kX3uid"), ShelfObjects.indexFor("kX3uid"))
    }

    @Test
    fun guestsShareTheFirstObject() {
        assertEquals(ShelfObjects.GUEST, ShelfObjects.indexFor(null))
    }

    @Test
    fun membersAreSpreadOverEveryObject() {
        val counts = (0 until MEMBERS).groupingBy { ShelfObjects.indexFor("member-$it") }.eachCount()
        assertEquals((0 until ShelfObjects.COUNT).toSet(), counts.keys)
        // 한 소품에 몰리지 않는다: 고르면 100명씩이다
        assertTrue(counts.values.all { it in 50..200 })
    }

    private companion object {
        const val MEMBERS = 2400
    }
}
