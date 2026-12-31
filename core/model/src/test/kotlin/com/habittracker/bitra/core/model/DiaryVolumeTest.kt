package com.habittracker.bitra.core.model

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryVolumeTest {
    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun eachHalfWithEntriesIsOneVolumeNewestFirst() {
        val days = listOf("2026-06-30", "2028-01-01", "2026-12-31", "2026-07-01").map(::day)
        assertEquals(
            listOf(
                DiaryVolume(DiaryHalf(2028, 1), 1),
                DiaryVolume(DiaryHalf(2026, 2), 2),
                DiaryVolume(DiaryHalf(2026, 1), 1),
            ),
            DiaryVolume.of(days),
        )
        assertEquals(emptyList<DiaryVolume>(), DiaryVolume.of(emptyList()))
    }

    @Test
    fun aHalfIsSixMonths() {
        val second = DiaryHalf(2026, 2)
        assertEquals(day("2026-07-01"), second.firstDay)
        assertEquals(day("2026-12-31"), second.lastDay)
        assertEquals(day("2026-06-30"), second.previous().lastDay)
        assertEquals(DiaryHalf(2025, 2), second.previous().previous())
        assertTrue(day("2026-12-31") in second)
        assertFalse(day("2026-06-30") in second)
        assertEquals(second, DiaryHalf.fromKey(second.key))
        assertTrue(second < DiaryHalf(2027, 1))
    }

    @Test
    fun theNewBookOpensInJanuaryAndJulyAfterTheNightIsOver() {
        val newYear = day("2027-01-01")
        assertEquals(DiaryHalf(2026, 2), DiaryHalf.at(newYear, LocalTime.of(3, 59)))
        assertEquals(DiaryHalf(2027, 1), DiaryHalf.at(newYear, LocalTime.of(4, 0)))
        assertEquals(DiaryHalf(2027, 1), DiaryHalf.at(day("2027-07-01"), LocalTime.of(1, 0)))
        assertEquals(DiaryHalf(2027, 2), DiaryHalf.at(day("2027-07-01"), LocalTime.of(4, 0)))
        assertEquals(DiaryHalf(2026, 1), DiaryHalf.at(day("2026-01-01"), LocalTime.of(1, 0)))
    }
}
