package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class DayMarksTest {

    private val day = LocalDate.of(2027, 2, 14)
    private val month = YearMonth.of(2027, 2)

    private fun schedule(id: String, kind: ScheduleKind = ScheduleKind.EVENT, yearly: Boolean = false) =
        Schedule(id, day.withYear(2026), LocalTime.of(9, 0), id, Instant.EPOCH, kind = kind, yearly = yearly)

    @Test
    fun aYearlyBirthdayComesEveryYear() {
        val marks = DayMarks.of(month, listOf(schedule("엄마", ScheduleKind.BIRTHDAY, yearly = true)), emptyList())
        assertEquals(ScheduleKind.BIRTHDAY, marks.getValue(day).schedules.single().kind)
    }

    @Test
    fun lastYearsPlainScheduleDoesNotShow() {
        assertTrue(DayMarks.of(month, listOf(schedule("회의")), emptyList()).isEmpty())
    }

    @Test
    fun aHolidayIsADayOff() {
        val marks = DayMarks.of(month, emptyList(), listOf(Holiday(day, HolidayName.SEOLLAL, HolidayType.DAY_OFF)))
        assertTrue(marks.getValue(day).isDayOff)
    }

    @Test
    fun valentinesDayIsNotADayOff() {
        val marks = DayMarks.of(month, emptyList(), listOf(Holiday(day, HolidayName.VALENTINE, HolidayType.OBSERVANCE)))
        assertFalse(marks.getValue(day).isDayOff)
    }

    @Test
    fun specialDaysComeBeforePlans() {
        val plan = schedule("점심", yearly = true)
        val birthday = schedule("생일", ScheduleKind.BIRTHDAY, yearly = true)
        val marks = DayMarks.of(month, listOf(plan, birthday), emptyList()).getValue(day)
        assertEquals(listOf("생일", "점심"), marks.schedules.map { it.id })
    }

    /** 해를 넘기는 여행: 12월과 1월 모두에, 걸친 날마다 보인다. */
    @Test
    fun aLongScheduleMarksEveryDayItCovers() {
        val trip = Schedule("여행", LocalDate.of(2026, 12, 30), null, "여행", Instant.EPOCH, moreDays = 3)
        val december = DayMarks.of(YearMonth.of(2026, 12), listOf(trip), emptyList())
        assertEquals(setOf(LocalDate.of(2026, 12, 30), LocalDate.of(2026, 12, 31)), december.keys)
        val january = DayMarks.of(YearMonth.of(2027, 1), listOf(trip), emptyList())
        assertEquals(setOf(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2)), january.keys)
        assertTrue(DayMarks.of(YearMonth.of(2027, 12), listOf(trip), emptyList()).isEmpty())
    }

    @Test
    fun plansWithAnIconComeBeforePlainOnes() {
        val plain = schedule("장보기", yearly = true)
        val lunch = schedule("점심", ScheduleKind.LUNCH, yearly = true)
        val marks = DayMarks.of(month, listOf(plain, lunch), emptyList()).getValue(day)
        assertEquals(listOf("점심", "장보기"), marks.schedules.map { it.id })
    }
}
