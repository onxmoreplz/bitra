package com.habittracker.bitra.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

class BeadOrdinalTest {

    private val suffixes = listOf("th", "st", "nd", "rd")

    private fun ordinal(n: Int) = "$n${suffixes[ordinalSuffixIndex(n)]}"

    @Test
    fun usesStNdRdAfterOneTwoThree() {
        assertEquals(listOf("1st", "2nd", "3rd", "4th"), (1..4).map(::ordinal))
        assertEquals(listOf("21st", "22nd", "23rd", "24th"), (21..24).map(::ordinal))
    }

    @Test
    fun elevenToThirteenAreAlwaysTh() {
        assertEquals(listOf("11th", "12th", "13th"), (11..13).map(::ordinal))
        assertEquals(listOf("111th", "112th", "113th"), (111..113).map(::ordinal))
    }

    @Test
    fun tensAndHundredsUseTh() {
        assertEquals(listOf("10th", "20th", "35th", "100th"), listOf(10, 20, 35, 100).map(::ordinal))
    }
}
