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

    companion object {
        val NONE = DayMarks()

        /** [month] 의 날짜마다 표시할 것. 표시할 것이 없는 날은 빠진다. */
        fun of(month: YearMonth, schedules: List<Schedule>, holidays: List<Holiday>): Map<LocalDate, DayMarks> {
            val mine = schedules
                .flatMap { schedule -> schedule.daysIn(month).map { it to schedule } }
                .groupBy({ it.first }, { it.second })
            val shared = holidays.filter { YearMonth.from(it.date) == month }.groupBy { it.date }
            return (mine.keys + shared.keys).associateWith { day ->
                DayMarks(mine[day].orEmpty().sortedWith(SAME_DAY_ORDER), shared[day].orEmpty())
            }
        }

        /** 이 일정이 걸치는 [month] 의 날들. 전해나 전달에 시작해 이어지는 날도 든다. */
        private fun Schedule.daysIn(month: YearMonth): List<LocalDate> =
            listOf(month.year - 1, month.year).mapNotNull(::dayIn).flatMap { start ->
                val from = maxOf(start, month.atDay(1))
                val to = minOf(start.plusDays(moreDays), month.atEndOfMonth())
                generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.toList()
            }

        /** 하루 안에서는 기념일 → 아이콘이 붙은 일 → 하루 종일 → 이른 시각 순. */
        private val SAME_DAY_ORDER = compareByDescending<Schedule> { it.kind.isAnniversary }
            .thenByDescending { it.kind.hasIcon }
            .thenBy(nullsFirst()) { it.time }
            .thenBy { it.createdAt }
    }
}
