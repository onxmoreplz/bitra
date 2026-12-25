package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DiaryVolumeTest {
    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun eachYearWithEntriesIsOneVolumeNewestFirst() {
        val days = listOf(day("2026-03-01"), day("2028-01-01"), day("2026-12-31"))
        assertEquals(listOf(DiaryVolume(2028, 1), DiaryVolume(2026, 2)), DiaryVolume.of(days))
        assertEquals(emptyList<DiaryVolume>(), DiaryVolume.of(emptyList()))
    }

    @Test
    fun theNewYearBookOpensAfterTheNightIsOver() {
        val newYear = day("2027-01-01")
        assertEquals(2026, DiaryEntry.bookYear(newYear, LocalTime.of(3, 59)))
        assertEquals(2027, DiaryEntry.bookYear(newYear, LocalTime.of(4, 0)))
        assertEquals(2026, DiaryEntry.bookYear(day("2026-01-01"), LocalTime.of(1, 0)))
    }
}
