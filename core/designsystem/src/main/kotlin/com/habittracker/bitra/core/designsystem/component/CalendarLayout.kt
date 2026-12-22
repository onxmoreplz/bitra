package com.habittracker.bitra.core.designsystem.component

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * 도자기 달력 그림의 치수 (`scripts/calendar/render_ceramic_calendar.py` 와 같은 값). 단위 1 은 그림 폭의 1/[WIDTH].
 * 판은 늘 여섯 줄이고 못도 42개 박혀 있다: 달이 바뀌어도 판 크기는 그대로고, 남는 자리에는 빈 못이 보인다.
 */
object CalendarLayout {
    const val WIDTH = 400f
    const val HEIGHT = 496f
    const val CELL_WIDTH = 46f
    const val CELL_HEIGHT = 48f
    const val COLUMNS = 7
    const val ROWS = 6

    /** 첫 줄의 위. 왼쪽 끝은 가운데에서 [COLUMNS] 칸의 절반. */
    const val GRID_TOP = 163f
    const val GRID_LEFT = (WIDTH - CELL_WIDTH * COLUMNS) / 2f

    /** 오크 막대의 가운데(연도 낙인), 명패 가운데, 요일 글자 가운데의 높이. */
    const val BAR_CENTER = 73.5f
    const val PLAQUE_CENTER = 116f
    const val WEEKDAY_CENTER = 151f

    /** 명패 그림의 폭·높이(그림자 여백 포함)와, 판에 찍힌 화살표가 가운데에서 떨어진 거리. */
    const val PLAQUE_WIDTH = 164f
    const val PLAQUE_HEIGHT = 50f
    const val ARROW_X = 118f

    /** 그림 아래 끝에서 판 아래 끝까지 (벽 그림자 자리). */
    const val BELOW = 22f
}

/** [month] 를 한 주씩(첫 요일부터 7칸) 나눈다. 달 밖의 칸은 null 이고, 늘 여섯 줄이다. */
fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + CalendarLayout.COLUMNS) % CalendarLayout.COLUMNS
    val days = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val cells = days + List(CalendarLayout.COLUMNS * CalendarLayout.ROWS - days.size) { null }
    return cells.chunked(CalendarLayout.COLUMNS)
}
