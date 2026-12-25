package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HolidaySpanTest {

    private fun off(year: Int, month: Int, day: Int, type: HolidayType = HolidayType.DAY_OFF) =
        Holiday(LocalDate.of(year, month, day), HolidayName.SEOLLAL, type)

    @Test
    fun daysOffInARowBecomeOneSpan() {
        val seollal = listOf(off(2027, 2, 9, HolidayType.SUBSTITUTE), off(2027, 2, 6), off(2027, 2, 7), off(2027, 2, 8))
        val span = HolidaySpan.of(seollal).single()
        assertEquals(HolidaySpan(LocalDate.of(2027, 2, 6), LocalDate.of(2027, 2, 9), HolidayName.SEOLLAL), span)
    }

    /** 2026년 광복절은 토요일이라 월요일이 대체공휴일이다: 사이의 일요일까지 이어진다. */
    @Test
    fun aWeekendBetweenDaysOffIsBridged() {
        val span = HolidaySpan.of(listOf(off(2026, 8, 15), off(2026, 8, 17, HolidayType.SUBSTITUTE))).single()
        assertEquals(LocalDate.of(2026, 8, 15), span.start)
        assertEquals(LocalDate.of(2026, 8, 17), span.end)
    }

    @Test
    fun theBreakNamesTheWholeSpan() {
        val days = listOf(off(2027, 2, 7), off(2027, 2, 8).copy(name = HolidayName.SEOLLAL_BREAK))
        assertEquals(HolidayName.SEOLLAL_BREAK, HolidaySpan.of(days).single().name)
    }

    @Test
    fun aSingleDayOffNextToAWeekendIsNotASpan() {
        assertTrue(HolidaySpan.of(listOf(off(2026, 12, 25))).isEmpty())
    }

    /** 노동절(금)과 어린이날(화) 사이에는 일하는 월요일이 있다. */
    @Test
    fun aWorkingDayBreaksTheSpan() {
        assertTrue(HolidaySpan.of(listOf(off(2026, 5, 1), off(2026, 5, 5))).isEmpty())
    }

    @Test
    fun observancesDoNotCount() {
        val days = listOf(off(2027, 2, 14, HolidayType.OBSERVANCE), off(2027, 2, 15, HolidayType.OBSERVANCE))
        assertTrue(HolidaySpan.of(days).isEmpty())
    }

    @Test
    fun aSpanMayCrossTheMonth() {
        val span = HolidaySpan.of(listOf(off(2028, 1, 31), off(2028, 2, 1))).single()
        assertEquals(LocalDate.of(2028, 1, 31), span.start)
        assertEquals(LocalDate.of(2028, 2, 1), span.end)
    }
}
