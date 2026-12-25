package com.habittracker.bitra.core.designsystem.component

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** 한 주의 칸 수. */
const val WEEK_DAYS = 7

/** 달력의 줄 수. 달을 넘길 때 높이가 덜 흔들리게 네 줄인 2월도 다섯 줄로 둔다. */
const val MIN_WEEKS = 5
const val MAX_WEEKS = 6

/** [month] 를 한 주씩(첫 요일부터 7칸) 나눈다. 달 밖의 칸은 null 이고, 다섯 줄이거나 여섯 줄이다. */
fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + WEEK_DAYS) % WEEK_DAYS
    val days = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val rows = if (days.size > WEEK_DAYS * MIN_WEEKS) MAX_WEEKS else MIN_WEEKS
    return (days + List(WEEK_DAYS * rows - days.size) { null }).chunked(WEEK_DAYS)
}
