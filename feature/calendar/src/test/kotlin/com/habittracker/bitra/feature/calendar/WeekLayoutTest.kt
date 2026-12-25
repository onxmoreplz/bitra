package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidaySpan
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** 한 주에 놓는 것의 자리. 2027년 2월은 월요일에 시작하고, 달력은 일요일부터다. */
class WeekLayoutTest {

    private val month = YearMonth.of(2027, 2)
    private val weeks = monthWeeks(month, DayOfWeek.SUNDAY).map(::MonthWeek)

    private fun plan(title: String, day: Int, moreDays: Long = 0, kind: ScheduleKind = ScheduleKind.EVENT) =
        Schedule(title, month.atDay(day), null, title, Instant.EPOCH, kind = kind, moreDays = moreDays)

    private fun off(day: Int, name: HolidayName, type: HolidayType = HolidayType.DAY_OFF) =
        Holiday(month.atDay(day), name, type)

    private val seollal = (6..9).map { off(it, HolidayName.SEOLLAL) }

    private fun lay(week: Int, schedules: List<Schedule>, holidays: List<Holiday> = emptyList()) =
        MonthMarks(month, DayMarks.of(month, schedules, holidays), HolidaySpan.of(holidays)).layoutOf(weeks[week])

    private fun title(text: String) = DayName.Title(text)

    /** 설날 연휴 6(토)~9(화)는 두 줄에 걸친다. */
    @Test
    fun aHolidaySpanRunsAcrossTheWeeks() {
        val first = lay(0, emptyList(), seollal).bars.single()
        val second = lay(1, emptyList(), seollal).bars.single()
        assertEquals(6 to 6, first.first to first.last)
        assertEquals(0 to 2, second.first to second.last)
        assertTrue(second.plan.isHoliday)
        assertEquals(month.atDay(6), second.plan.start)
    }

    @Test
    fun aTripStaysOnOneLineBelowTheHoliday() {
        val trip = lay(1, listOf(plan("제주", 9, moreDays = 3)), seollal).bars.last()
        assertEquals(listOf(1, 2, 5), listOf(trip.lane, trip.first, trip.last))
        assertEquals("제주", trip.plan.scheduleId)
    }

    /** 여행의 이름은 비행기가 놓인 첫날을 비켜 적는다. */
    @Test
    fun theNameOfATripAvoidsItsIcon() {
        val trip = plan("제주", 16, moreDays = 2, kind = ScheduleKind.TRIP)
        val found = lay(2, listOf(trip))
        assertEquals(3..4, found.bars.single().nameAt)
        assertEquals(CalendarPiece.of(ScheduleKind.TRIP), found.days[2]?.myPiece)
        assertNull(found.days[3]?.myPiece)
    }

    /** 연휴와 겹쳐 둘째 줄에 놓인 여행이면 아이콘도 그 줄에 둔다. */
    @Test
    fun theIconOfATripFollowsItsLane() {
        val found = lay(1, listOf(plan("제주", 9, moreDays = 3, kind = ScheduleKind.TRIP)), seollal)
        assertEquals(1, found.days[2]?.myLane)
        assertEquals(3..5, found.bars.last().nameAt)
    }

    @Test
    fun aNameSitsRightUnderTheNumberUnlessAnIconIsThere() {
        val plain = lay(2, listOf(plan("장보기", 16))).days[2]
        assertEquals(DayContent(name = title("장보기")), plain)
        val pinned = lay(2, listOf(plan("치과", 16, kind = ScheduleKind.HOSPITAL))).days[2]
        assertEquals(true, pinned?.nameIsLow)
    }

    /** 이름은 하나만 적고 나머지는 점으로 센다. 아이콘 붙은 것이 먼저다. */
    @Test
    fun aBusyDayNamesOneAndCountsTheRest() {
        val day = lay(2, listOf(plan("가", 16), plan("나", 16), plan("커피", 16, kind = ScheduleKind.COFFEE))).days[2]
        assertEquals(title("커피"), day?.name)
        assertEquals(2, day?.rest)
    }

    /** 공휴일과 겹치면 두 조각을 나란히 놓고, 아이콘 없는 일정은 점으로만 남는다. */
    @Test
    fun aHolidayAndMyDayShareTheCell() {
        val valentine = listOf(off(14, HolidayName.VALENTINE, HolidayType.OBSERVANCE))
        val dinner = lay(2, listOf(plan("저녁", 14, kind = ScheduleKind.DINNER)), valentine).days[0]
        assertTrue(dinner?.holidayPiece != null && dinner.myPiece != null)
        assertEquals(title("저녁"), dinner?.name)
        val plain = lay(2, listOf(plan("장보기", 14)), valentine).days[0]
        assertEquals(DayName.OfHoliday(HolidayName.VALENTINE), plain?.name)
        assertEquals(1, plain?.rest)
    }

    /** 막대가 두 줄이면 이름 자리가 없다. */
    @Test
    fun twoLongPlansLeaveOnlyDots() {
        val plans = listOf(plan("제주", 9, moreDays = 3), plan("가", 9))
        val day = lay(1, plans, seollal).days[2]
        assertNull(day?.name)
        assertEquals(1, day?.rest)
    }

    @Test
    fun aScheduleFromLastMonthContinuesInTheFirstWeek() {
        val trip = Schedule("a", LocalDate.of(2027, 1, 30), null, "여행", Instant.EPOCH, moreDays = 3)
        val bar = lay(0, listOf(trip)).bars.single()
        assertEquals(listOf(1, 2), listOf(bar.first, bar.last))
        assertEquals(LocalDate.of(2027, 1, 30), bar.plan.start)
    }
}
