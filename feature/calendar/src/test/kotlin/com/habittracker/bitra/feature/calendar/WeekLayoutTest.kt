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
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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

    private fun line(title: String, kind: ScheduleKind = ScheduleKind.EVENT) =
        PlanLine(DayName.Title(title), CalendarPiece.of(kind))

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

    /** 막대에는 주마다 아이콘과 이름이 함께 적힌다. 연휴에는 그 사이에 든 명절의 아이콘. */
    @Test
    fun aBarCarriesItsIconAndName() {
        val trip = lay(2, listOf(plan("제주", 16, moreDays = 2, kind = ScheduleKind.TRIP))).bars.single()
        assertEquals(line("제주", ScheduleKind.TRIP), trip.plan.line)
        val holiday = lay(1, emptyList(), seollal).bars.single()
        val expected = PlanLine(DayName.OfHoliday(HolidayName.SEOLLAL), CalendarPiece.of(HolidayName.SEOLLAL))
        assertEquals(expected, holiday.plan.line)
    }

    /** 하루에 둘까지 적고 나머지는 센다. 아이콘 붙은 것이 먼저다. */
    @Test
    fun aBusyDayShowsTwoAndCountsTheRest() {
        val day = lay(2, listOf(plan("가", 16), plan("나", 16), plan("커피", 16, kind = ScheduleKind.COFFEE))).days[2]
        assertEquals(mapOf(0 to line("커피", ScheduleKind.COFFEE), 1 to line("가")), day?.lines)
        assertEquals(1, day?.rest)
    }

    /** 공휴일이 위, 내 일정이 아래. */
    @Test
    fun aHolidayAndMyDayShareTheCell() {
        val valentine = listOf(off(14, HolidayName.VALENTINE, HolidayType.OBSERVANCE))
        val day = lay(2, listOf(plan("저녁", 14, kind = ScheduleKind.DINNER)), valentine).days[0]
        assertEquals(DayName.OfHoliday(HolidayName.VALENTINE), day?.lines?.get(0)?.name)
        assertEquals(line("저녁", ScheduleKind.DINNER), day?.lines?.get(1))
        assertEquals(0, day?.rest)
    }

    /** 막대가 지나는 날의 하루짜리는 그 아래 줄에 놓는다. */
    @Test
    fun aShortPlanGoesUnderTheBar() {
        val day = lay(2, listOf(plan("휴가", 15, moreDays = 3), plan("장보기", 16))).days[2]
        assertEquals(mapOf(1 to line("장보기")), day?.lines)
    }

    /** 막대가 두 줄이면 하루짜리는 숫자로만 센다. */
    @Test
    fun twoBarsLeaveOnlyTheCount() {
        val plans = listOf(plan("제주", 9, moreDays = 3), plan("가", 9))
        val day = lay(1, plans, seollal).days[2]
        assertEquals(DayContent(rest = 1), day)
    }

    /** 셋째 막대는 그리지 못하고 걸치는 날마다 센다. */
    @Test
    fun aThirdBarIsCounted() {
        val plans = listOf("가", "나", "다").map { plan(it, 15, moreDays = 1) }
        val found = lay(2, plans)
        assertEquals(2, found.bars.size)
        assertEquals(1, found.days[1]?.rest)
    }

    @Test
    fun aScheduleFromLastMonthContinuesInTheFirstWeek() {
        val trip = Schedule("a", LocalDate.of(2027, 1, 30), null, "여행", Instant.EPOCH, moreDays = 3)
        val bar = lay(0, listOf(trip)).bars.single()
        assertEquals(listOf(1, 2), listOf(bar.first, bar.last))
        assertEquals(LocalDate.of(2027, 1, 30), bar.plan.start)
    }
}
