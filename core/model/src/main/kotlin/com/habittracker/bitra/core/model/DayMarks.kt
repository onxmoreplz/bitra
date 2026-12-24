package com.habittracker.bitra.core.model

import java.time.LocalDate
import java.time.YearMonth

/** 달력의 하루에 표시할 것. 달력 판과 날짜 창이 같은 규칙으로 그린다. */
data class DayMarks(
    val schedules: List<Schedule> = emptyList(),
    val holidays: List<Holiday> = emptyList(),
) {
    /** 주말이 아니어도 쉬는 날인가 (빨간 숫자). */
    val isDayOff: Boolean get() = holidays.any { it.type.isDayOff }

    /** 날짜에 붙일 내 아이콘. 여럿이면 먼저 오는 것 하나. */
    val icon: ScheduleKind? get() = schedules.firstOrNull { it.kind.hasIcon }?.kind

    /** 날짜에 고리를 거나: 내 기념일과 밸런타인데이 같은 모두의 기념일. */
    val hasRing: Boolean
        get() = schedules.any { it.kind.isAnniversary } || holidays.any { it.type == HolidayType.OBSERVANCE }

    /** 아이콘 없는 보통 일정이 있나 (날짜 위 작은 구슬). */
    val hasPlans: Boolean get() = schedules.any { !it.kind.hasIcon }

    companion object {
        val NONE = DayMarks()

        /** [month] 의 날짜마다 표시할 것. 표시할 것이 없는 날은 빠진다. */
        fun of(month: YearMonth, schedules: List<Schedule>, holidays: List<Holiday>): Map<LocalDate, DayMarks> {
            val mine = schedules
                .mapNotNull { schedule -> schedule.dayIn(month.year)?.let { it to schedule } }
                .filter { (day, _) -> YearMonth.from(day) == month }
                .groupBy({ it.first }, { it.second })
            val shared = holidays.filter { YearMonth.from(it.date) == month }.groupBy { it.date }
            return (mine.keys + shared.keys).associateWith { day ->
                DayMarks(mine[day].orEmpty().sortedWith(SAME_DAY_ORDER), shared[day].orEmpty())
            }
        }

        /** 하루 안에서는 기념일 → 아이콘이 붙은 일 → 하루 종일 → 이른 시각 순. */
        private val SAME_DAY_ORDER = compareByDescending<Schedule> { it.kind.isAnniversary }
            .thenByDescending { it.kind.hasIcon }
            .thenBy(nullsFirst()) { it.time }
            .thenBy { it.createdAt }
    }
}
