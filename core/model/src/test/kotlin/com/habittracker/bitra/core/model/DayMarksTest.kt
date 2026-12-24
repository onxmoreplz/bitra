package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun aYearlyBirthdayGetsARingEveryYear() {
        val marks = DayMarks.of(month, listOf(schedule("엄마", ScheduleKind.BIRTHDAY, yearly = true)), emptyList())
        assertEquals(ScheduleKind.BIRTHDAY, marks.getValue(day).icon)
        assertTrue(marks.getValue(day).hasRing)
        assertFalse(marks.getValue(day).hasPlans)
    }

    @Test
    fun lastYearsPlainScheduleDoesNotShow() {
        assertTrue(DayMarks.of(month, listOf(schedule("회의")), emptyList()).isEmpty())
    }

    @Test
    fun aHolidayIsADayOffWithoutARing() {
        val marks = DayMarks.of(month, emptyList(), listOf(Holiday(day, HolidayName.SEOLLAL, HolidayType.DAY_OFF)))
        assertTrue(marks.getValue(day).isDayOff)
        assertFalse(marks.getValue(day).hasRing)
        assertNull(marks.getValue(day).icon)
    }

    @Test
    fun valentinesDayGetsARingButIsNotADayOff() {
        val marks = DayMarks.of(month, emptyList(), listOf(Holiday(day, HolidayName.VALENTINE, HolidayType.OBSERVANCE)))
        assertTrue(marks.getValue(day).hasRing)
        assertFalse(marks.getValue(day).isDayOff)
    }

    @Test
    fun specialDaysComeBeforePlans() {
        val plan = schedule("점심", yearly = true)
        val birthday = schedule("생일", ScheduleKind.BIRTHDAY, yearly = true)
        val marks = DayMarks.of(month, listOf(plan, birthday), emptyList()).getValue(day)
        assertEquals(listOf("생일", "점심"), marks.schedules.map { it.id })
        assertTrue(marks.hasPlans)
    }

    @Test
    fun everydayIconsHaveNoRingAndComeAfterAnniversaries() {
        val lunch = schedule("점심", ScheduleKind.LUNCH, yearly = true)
        val birthday = schedule("생일", ScheduleKind.BIRTHDAY, yearly = true)
        val lunchOnly = DayMarks.of(month, listOf(lunch), emptyList()).getValue(day)
        assertEquals(ScheduleKind.LUNCH, lunchOnly.icon)
        assertFalse(lunchOnly.hasRing)
        assertFalse(lunchOnly.hasPlans)
        val both = DayMarks.of(month, listOf(lunch, birthday), emptyList()).getValue(day)
        assertEquals(ScheduleKind.BIRTHDAY, both.icon)
        assertTrue(both.hasRing)
    }
}
