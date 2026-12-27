package com.habittracker.bitra.feature.archive

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveStillTest {

    private fun placed(total: Int, vararg sizes: Int): List<Int> {
        val out = IntArray(sizes.size)
        with(LastAtBottom) { Density(1f).arrange(total, sizes, out) }
        return out.toList()
    }

    @Test
    fun onlyTheLastThingGoesToTheBottomOfAShortList() {
        assertEquals(listOf(0, 200, 700), placed(1000, 200, 100, 300))
    }

    @Test
    fun aListLongerThanTheScreenIsLeftAsItIs() {
        assertEquals(listOf(0, 600), placed(1000, 600, 500))
    }

    @Test
    fun branchesRiseOnlyBesideARowWithRoomForThem() {
        val phone = 411.dp
        val slot = (phone - GridSide * 2) / 3
        assertTrue(stillOverlap(freeWidth = slot * 2, screenWidth = phone) > 100.dp)
        assertEquals(0.dp, stillOverlap(freeWidth = slot, screenWidth = phone))
        assertEquals(0.dp, stillOverlap(freeWidth = 0.dp, screenWidth = phone))
    }
}
