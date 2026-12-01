package com.example.habittracker.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BeadStyleTest {

    @Test
    fun alternatingStartsWithBlackThenWhite() {
        val colors = (0 until 4).map { BeadStyle.ALTERNATING.colorAt(it) }
        assertEquals(listOf(BeadColor.BLACK, BeadColor.WHITE, BeadColor.BLACK, BeadColor.WHITE), colors)
    }

    @Test
    fun singleColorStylesNeverChange() {
        assertEquals(setOf(BeadColor.WHITE), (0 until 10).map { BeadStyle.WHITE.colorAt(it) }.toSet())
        assertEquals(setOf(BeadColor.BLACK), (0 until 10).map { BeadStyle.BLACK.colorAt(it) }.toSet())
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeIndexIsRejected() {
        BeadStyle.WHITE.colorAt(-1)
    }
}
