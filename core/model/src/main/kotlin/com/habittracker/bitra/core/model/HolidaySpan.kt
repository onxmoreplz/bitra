package com.habittracker.bitra.core.model

import java.time.DayOfWeek
import java.time.LocalDate

/** 끊기지 않고 이어지는 연휴 하나, [start] 부터 [end] 까지 (2026-12-23). 달력이 이 기간에 막대 하나를 걸친다. */
data class HolidaySpan(val start: LocalDate, val end: LocalDate) {
    companion object {
        /**
         * 쉬는 날이 이틀 넘게 이어지는 기간들. 쉬는 날 사이에 낀 주말은 이어진 것으로 본다 (토요일 광복절과 월요일 대체공휴일).
         * 앞뒤로 붙기만 한 주말은 넣지 않는다: 금요일 하루짜리 공휴일마다 막대가 생기지 않게.
         */
        fun of(holidays: List<Holiday>): List<HolidaySpan> {
            val daysOff = holidays.filter { it.type.isDayOff }.map { it.date }.distinct().sorted()
            val spans = mutableListOf<HolidaySpan>()
            daysOff.forEach { day ->
                val last = spans.lastOrNull()
                if (last != null && onlyWeekendBetween(last.end, day)) {
                    spans[spans.lastIndex] = last.copy(end = day)
                } else {
                    spans += HolidaySpan(day, day)
                }
            }
            return spans.filter { it.start != it.end }
        }

        private fun onlyWeekendBetween(from: LocalDate, to: LocalDate): Boolean =
            generateSequence(from.plusDays(1)) { it.plusDays(1) }
                .takeWhile { it < to }
                .all { it.dayOfWeek == DayOfWeek.SATURDAY || it.dayOfWeek == DayOfWeek.SUNDAY }
    }
}
