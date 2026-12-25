package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.designsystem.component.holidayPiece
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import java.time.LocalDate

/** 한 주에 놓을 것 (2026-12-25): 여러 날을 잇는 막대와, 칸마다 놓는 아이콘·이름. 달 밖의 칸은 null. */
internal class WeekLayout(val bars: List<WeekBar>, val days: List<DayContent?>)

/** 적을 글. 공휴일 이름은 언어팩에 있어 화면이 글로 바꾼다. */
internal sealed interface DayName {
    data class OfHoliday(val name: HolidayName) : DayName

    data class Title(val text: String) : DayName
}

/** 여러 날에 걸친 것. [scheduleId] 가 null 이면 연휴다. */
internal data class LongPlan(
    val start: LocalDate,
    val end: LocalDate,
    val name: DayName,
    val scheduleId: String? = null,
    val icon: ScheduleKind? = null,
) {
    val isHoliday: Boolean get() = scheduleId == null
}

/** 이 주에 놓는 막대 하나: [lane] 번째 줄의 [first]~[last] 칸. 이름은 아이콘과 겹치지 않는 [nameAt] 칸에 적는다. */
internal data class WeekBar(
    val plan: LongPlan,
    val lane: Int,
    val first: Int,
    val last: Int,
    val nameAt: IntRange? = first..last,
)

/** 한 칸에 놓는 것. 이름은 하나만 적고 나머지 일정은 [rest] 만큼 점을 찍는다. */
internal data class DayContent(
    val holidayPiece: CalendarPiece? = null,
    val myPiece: CalendarPiece? = null,
    /** 내 아이콘이 놓이는 줄. 둘째 줄에 놓인 여행의 아이콘은 그 막대 위에 둔다. */
    val myLane: Int = 0,
    val name: DayName? = null,
    /** 이름을 아이콘이나 막대 아래 줄에 적나. 숫자 바로 아래가 비었으면 그 자리에 적는다. */
    val nameIsLow: Boolean = false,
    val rest: Int = 0,
) {
    fun hasPieceOn(lane: Int): Boolean = (myPiece != null && myLane == lane) || (holidayPiece != null && lane == 0)
}

/** 막대는 두 줄까지. 둘째 줄은 이름 자리를 쓴다. */
private const val LANES = 2

/**
 * [week] 에 놓을 것을 정한다. 연휴 → 여러 날 일정 순으로 위 줄부터 채워, 이어지는 막대가 날마다 줄을 옮기지 않는다.
 * 칸의 이름은 아이콘 붙은 내 일정 → 공휴일 → 나머지 내 일정 순으로 하나다.
 */
internal fun MonthMarks.layoutOf(week: MonthWeek): WeekLayout {
    val placed = placeLanes(holidaysOver(week) + schedulesOver(week))
    val days = week.days.mapIndexed { column, day ->
        val over = placed.filter { column in it.first..it.last }
        day?.let { contentOf(it, over) }
    }
    val bars = placed.filter { it.lane < LANES }.map { bar ->
        bar.copy(nameAt = widestGap(bar.first..bar.last) { days[it]?.hasPieceOn(bar.lane) == true })
    }
    return WeekLayout(bars, days)
}

private fun placeLanes(candidates: List<WeekBar>): List<WeekBar> {
    val placed = mutableListOf<WeekBar>()
    candidates.forEach { bar ->
        val taken = placed.filter { it.first <= bar.last && it.last >= bar.first }.map { it.lane }
        placed += bar.copy(lane = generateSequence(0) { it + 1 }.first { it !in taken })
    }
    return placed
}

/** [columns] 가운데 [blocked] 가 아닌 칸이 가장 길게 이어진 곳. 없으면 null. */
private fun widestGap(columns: IntRange, blocked: (Int) -> Boolean): IntRange? {
    val gaps = mutableListOf<IntRange>()
    columns.filterNot(blocked).forEach { column ->
        val open = gaps.lastOrNull()?.takeIf { it.last == column - 1 }
        if (open != null) gaps[gaps.lastIndex] = open.first..column else gaps += column..column
    }
    return gaps.maxByOrNull { it.last - it.first }
}

private fun MonthMarks.holidaysOver(week: MonthWeek): List<WeekBar> =
    spans.mapNotNull { week.barOver(LongPlan(it.start, it.end, DayName.OfHoliday(it.name))) }

private fun MonthMarks.schedulesOver(week: MonthWeek): List<WeekBar> = week.days.filterNotNull()
    .flatMap { day -> this[day].schedules.filter { it.moreDays > 0 }.mapNotNull { it.planCovering(day) } }
    .distinct()
    // 먼저 시작한 것, 더 긴 것을 위에 둔다
    .sortedWith(compareBy<LongPlan> { it.start }.thenByDescending { it.end })
    .mapNotNull { week.barOver(it) }

private fun Schedule.planCovering(day: LocalDate): LongPlan? =
    startCovering(day)?.let { start ->
        LongPlan(start, start.plusDays(moreDays), DayName.Title(title), id, kind.takeIf { it.hasIcon })
    }

/** 이 주에 걸치는 자리. 걸치지 않으면 null. */
private fun MonthWeek.barOver(plan: LongPlan): WeekBar? {
    val covered = days.indices.filter { i -> days[i]?.let { it >= plan.start && it <= plan.end } == true }
    return if (covered.isEmpty()) null else WeekBar(plan, lane = 0, first = covered.first(), last = covered.last())
}

private fun MonthMarks.contentOf(day: LocalDate, over: List<WeekBar>): DayContent {
    val marks = this[day]
    val short = marks.schedules.filter { it.moreDays == 0L }
    val pinned = short.firstOrNull { it.kind.hasIcon }
    val holiday = marks.holidays.firstOrNull { !(it.type.isDayOff && isInSpan(day)) }
    val name = if (over.any { it.lane == 1 }) null else nameOf(pinned, holiday, short.firstOrNull())
    val shown = pinned ?: short.firstOrNull().takeIf { name is DayName.Title }
    // 하루짜리에 아이콘이 없으면 이날 떠나는 여행의 것을 그 막대 위에 놓는다
    val trip = over.takeIf { pinned == null }.orEmpty()
        .firstOrNull { it.lane < LANES && it.plan.start == day && it.plan.icon != null }
    val icon = pinned?.kind ?: trip?.plan?.icon
    return DayContent(
        holidayPiece = marks.holidayPiece,
        myPiece = icon?.let { CalendarPiece.of(it) },
        myLane = trip?.lane ?: 0,
        name = name,
        nameIsLow = icon != null || marks.holidayPiece != null || over.any { it.lane == 0 },
        rest = short.size - (if (shown == null) 0 else 1) + over.count { it.lane >= LANES },
    )
}

private fun MonthMarks.isInSpan(day: LocalDate): Boolean = spans.any { day >= it.start && day <= it.end }

private fun nameOf(pinned: Schedule?, holiday: Holiday?, plain: Schedule?): DayName? = when {
    pinned != null -> DayName.Title(pinned.title)
    holiday != null -> DayName.OfHoliday(holiday.name)
    else -> plain?.let { DayName.Title(it.title) }
}
