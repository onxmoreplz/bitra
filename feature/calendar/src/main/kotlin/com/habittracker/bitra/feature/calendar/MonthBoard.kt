package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.WoodBoard
import com.habittracker.bitra.core.designsystem.component.drawWoodBoard
import com.habittracker.bitra.core.designsystem.component.CalendarDayArt
import com.habittracker.bitra.core.designsystem.component.rememberCalendarDayArt
import com.habittracker.bitra.core.designsystem.component.weekdayInk
import com.habittracker.bitra.core.model.DayMarks
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 한 달 판 (2026-12-22 사진 시안): 받침 선반이 달린 세로 결 오크 판에 날짜마다 동그란 나무 조각이 놓인다.
 * 칸 하나의 모양은 [DayCell] 에 있다. 한 주의 첫 요일은 기기 지역 설정을 따른다.
 */
@Composable
internal fun MonthBoard(
    month: YearMonth,
    marks: MonthMarks,
    today: LocalDate,
    selectedDay: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDayOfWeek) { monthWeeks(month, firstDayOfWeek).map(::MonthWeek) }
    val board = ImageBitmap.imageResource(R.drawable.month_board)
    val art = rememberCalendarDayArt()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth(BOARD_SHARE).drawBehind { drawWoodBoard(LedgeBoard, board) }) {
            Column(modifier = Modifier.padding(BOARD_SIDE, BOARD_TOP, BOARD_SIDE, BOARD_BOTTOM)) {
                WeekdayHeader(firstDayOfWeek = firstDayOfWeek, locale = locale)
                weeks.forEach { week ->
                    WeekRow(
                        week = week,
                        art = art,
                        marks = marks,
                        today = today,
                        selectedDay = selectedDay,
                        onSelectDay = onSelectDay,
                    )
                }
            }
            // 판 아래 받침 선반의 자리
            Spacer(modifier = Modifier.fillMaxWidth().aspectRatio(LEDGE_ASPECT))
        }
    }
}

@Composable
private fun WeekRow(
    week: MonthWeek,
    art: CalendarDayArt,
    marks: MonthMarks,
    today: LocalDate,
    selectedDay: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 고른 날의 바탕이 위아래 줄의 원판을 덮지 않게 그 줄을 먼저 그린다
    val picked = selectedDay in week.days
    Row(modifier = modifier.zIndex(if (picked) -1f else 0f).fillMaxWidth()) {
        week.days.forEach { day ->
            val cell = Modifier.weight(1f).aspectRatio(DAY_CELL_ASPECT)
            if (day == null) {
                EmptyDay(art = art, modifier = cell)
            } else {
                DayCell(
                    day = day,
                    art = art,
                    marks = marks[day],
                    isToday = day == today,
                    selected = day == selectedDay,
                    onSelect = onSelectDay,
                    modifier = cell,
                )
            }
        }
    }
}

/** 요일 머리줄: 판에 새긴 듯한 짙은 갈색 글자. */
@Composable
private fun WeekdayHeader(firstDayOfWeek: DayOfWeek, locale: Locale, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(bottom = HEADER_GAP)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.bodyLarge.copy(shadow = EngraveLight),
                fontWeight = FontWeight.Medium,
                color = weekdayInk(firstDayOfWeek.plus(offset.toLong())),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {},
            )
        }
    }
}

/** 한 주(첫 요일부터 7칸). 달 밖의 칸은 null. Compose 가 안정적으로 다루도록 목록을 감싼다. */
@Immutable
internal class MonthWeek(val days: List<LocalDate?>)

/** [month] 를 한 주씩(첫 요일부터 7칸) 나눈다. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

/** 날짜마다 표시할 것. Compose 가 안정적으로 다루도록 감싼다. */
@Immutable
internal class MonthMarks(private val marks: Map<LocalDate, DayMarks>) {
    operator fun get(day: LocalDate): DayMarks = marks[day] ?: DayMarks.NONE
}

/** 받침 선반(윗면 30 + 앞면 15)이 달린 판 그림의 치수. 선반은 판 상자보다 양옆으로 23 씩 넓다. */
private val LedgeBoard = WoodBoard(width = 345f, side = 40f, top = 10f, below = 40f, capBottom = 85f)

private const val DAYS_IN_WEEK = 7

/** 판의 폭. 받침 선반이 양옆으로 더 나와 화면의 94% 쯤을 쓴다. */
private const val BOARD_SHARE = 0.83f
private const val LEDGE_ASPECT = 345f / 45f
private val BOARD_SIDE = 12.dp
private val BOARD_TOP = 24.dp
private val BOARD_BOTTOM = 16.dp
private val HEADER_HEIGHT = 24.dp
private val HEADER_GAP = 8.dp

/** 판에 새긴 글자: 글자 아래 턱이 받는 가는 빛. */
internal val EngraveLight = Shadow(Color(0x73FFF3DC), Offset(0f, 2f), blurRadius = 0.5f)

/** 판 하나가 차지하는 높이: [width] 는 판을 놓을 칸의 너비, [weeks] 는 그 달의 주 수. 화면이 낮은지 가늠하는 데 쓴다. */
internal fun monthBoardHeight(width: Dp, weeks: Int): Dp {
    val board = width * BOARD_SHARE
    val cellWidth = (board - BOARD_SIDE * 2) / DAYS_IN_WEEK
    return BOARD_TOP + HEADER_HEIGHT + HEADER_GAP + cellWidth / DAY_CELL_ASPECT * weeks + BOARD_BOTTOM +
        board / LEDGE_ASPECT
}
