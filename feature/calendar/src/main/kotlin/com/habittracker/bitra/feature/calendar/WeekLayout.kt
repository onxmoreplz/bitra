package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.designsystem.component.holidayPiece
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.Schedule
import java.time.LocalDate

/** 한 주에 놓을 것 (2026-12-25): 여러 날을 잇는 막대와, 칸마다 놓는 하루짜리. 달 밖의 칸은 null. */
internal class WeekLayout(val bars: List<WeekBar>, val days: List<DayContent?>)

/** 적을 글. 공휴일 이름은 언어팩에 있어 화면이 글로 바꾼다. */
internal sealed interface DayName {
    data class OfHoliday(val name: HolidayName) : DayName

    data class Title(val text: String) : DayName
}

/** 한 줄에 나란히 적는 아이콘과 이름. */
internal data class PlanLine(val name: DayName, val piece: CalendarPiece? = null)

/** 여러 날에 걸친 것. [scheduleId] 가 null 이면 연휴다. */
internal data class LongPlan(
    val start: LocalDate,
    val end: LocalDate,
    val line: PlanLine,
    val scheduleId: String? = null,
) {
    val isHoliday: Boolean get() = scheduleId == null
}

/** 이 주에 놓는 막대 하나: [lane] 번째 줄의 [first]~[last] 칸. */
internal data class WeekBar(val plan: LongPlan, val lane: Int, val first: Int, val last: Int)

/** 한 칸에 놓는 하루짜리들. [lines] 는 줄 번호마다 하나이고, 다 놓지 못한 것은 [rest] 로 센다. */
internal data class DayContent(val lines: Map<Int, PlanLine> = emptyMap(), val rest: Int = 0)

/** 숫자 아래에 놓는 줄 수. 막대와 하루짜리가 같이 쓴다. */
internal const val LANES = 2

/**
 * [week] 에 놓을 것을 정한다. 연휴 → 여러 날 일정 순으로 위 줄부터 채워, 이어지는 막대가 날마다 줄을 옮기지 않는다.
 * 남은 줄에는 공휴일 → 아이콘 붙은 내 일정 → 나머지 내 일정 순으로 하루짜리를 놓는다.
 */
internal fun MonthMarks.layoutOf(week: MonthWeek): WeekLayout {
    val placed = placeLanes(holidaysOver(week) + schedulesOver(week))
    val days = week.days.mapIndexed { column, day ->
        day?.let { contentOf(it, placed.filter { bar -> column in bar.first..bar.last }) }
    }
    return WeekLayout(placed.filter { it.lane < LANES }, days)
}

private fun placeLanes(candidates: List<WeekBar>): List<WeekBar> {
    val placed = mutableListOf<WeekBar>()
    candidates.forEach { bar ->
        val taken = placed.filter { it.first <= bar.last && it.last >= bar.first }.map { it.lane }
        placed += bar.copy(lane = generateSequence(0) { it + 1 }.first { it !in taken })
    }
    return placed
}

/** 연휴의 아이콘은 그 사이에 든 명절의 것이다 (설날 연휴의 복주머니). */
private fun MonthMarks.holidaysOver(week: MonthWeek): List<WeekBar> = spans.mapNotNull { span ->
    val piece = generateSequence(span.start) { it.plusDays(1) }
        .takeWhile { it <= span.end }
        .firstNotNullOfOrNull { this[it].holidayPiece }
    week.barOver(LongPlan(span.start, span.end, PlanLine(DayName.OfHoliday(span.name), piece)))
}

private fun MonthMarks.schedulesOver(week: MonthWeek): List<WeekBar> = week.days.filterNotNull()
    .flatMap { day -> this[day].schedules.filter { it.moreDays > 0 }.mapNotNull { it.planCovering(day) } }
    .distinct()
    // 먼저 시작한 것, 더 긴 것을 위에 둔다
    .sortedWith(compareBy<LongPlan> { it.start }.thenByDescending { it.end })
    .mapNotNull { week.barOver(it) }

private fun Schedule.planCovering(day: LocalDate): LongPlan? =
    startCovering(day)?.let { start ->
        LongPlan(start, start.plusDays(moreDays), line, id)
    }

/** 이 주에 걸치는 자리. 걸치지 않으면 null. */
private fun MonthWeek.barOver(plan: LongPlan): WeekBar? {
    val covered = days.indices.filter { i -> days[i]?.let { it >= plan.start && it <= plan.end } == true }
    return if (covered.isEmpty()) null else WeekBar(plan, lane = 0, first = covered.first(), last = covered.last())
}

private fun MonthMarks.contentOf(day: LocalDate, over: List<WeekBar>): DayContent {
    val marks = this[day]
    val holidays = marks.holidays.filterNot { it.type.isDayOff && isInSpan(day) }.map { it.line }
    val short = holidays + marks.schedules.filter { it.moreDays == 0L }.map { it.line }
    val free = (0 until LANES) - over.map { it.lane }.toSet()
    val lines = free.zip(short).toMap()
    return DayContent(lines = lines, rest = short.size - lines.size + over.count { it.lane >= LANES })
}

private fun MonthMarks.isInSpan(day: LocalDate): Boolean = spans.any { day >= it.start && day <= it.end }

private val Schedule.line: PlanLine get() = PlanLine(DayName.Title(title), CalendarPiece.of(kind))

private val Holiday.line: PlanLine
    get() = PlanLine(DayName.OfHoliday(name), CalendarPiece.of(name).takeIf { type != HolidayType.SUBSTITUTE })
