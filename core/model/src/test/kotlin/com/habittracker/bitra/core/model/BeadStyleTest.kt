package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BeadStyleTest {

    @Test
    fun alternatingStartsWithBlackThenWhite() {
        val colors = (0 until 4).map { BeadStyle.ALTERNATING.colorAt(it) }
        assertEquals(listOf(BeadColor.WOOD, BeadColor.WHITE, BeadColor.WOOD, BeadColor.WHITE), colors)
    }

    @Test
    fun singleColorStylesNeverChange() {
        assertEquals(setOf(BeadColor.WHITE), (0 until 10).map { BeadStyle.WHITE.colorAt(it) }.toSet())
        assertEquals(setOf(BeadColor.WOOD), (0 until 10).map { BeadStyle.WOOD.colorAt(it) }.toSet())
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeIndexIsRejected() {
        BeadStyle.WHITE.colorAt(-1)
    }

    @Test
    fun legacyBlackIsReadAsWood() {
        assertEquals(BeadStyle.WOOD, BeadStyle.fromStored("BLACK"))
        assertEquals(BeadStyle.WHITE, BeadStyle.fromStored("WHITE"))
    }

    @Test
    fun colorsForFollowsColorAtInOrder() {
        assertEquals(
            listOf(BeadColor.WOOD, BeadColor.WHITE, BeadColor.WOOD),
            BeadStyle.ALTERNATING.colorsFor(3),
        )
        assertEquals(emptyList<BeadColor>(), BeadStyle.WHITE.colorsFor(0))
    }
}
