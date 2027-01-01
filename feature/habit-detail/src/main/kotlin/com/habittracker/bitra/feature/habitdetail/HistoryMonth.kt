package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadSprites
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/**
 * 가장 가까운 달을 달력으로 크게 편다 (2027-01-02). 날짜마다 숫자가 있어 어느 날인지 바로 읽히고, 담은 날에는 그 위에
 * 구슬이 앉는다. 거른 날은 점, 아직 오지 않은 날은 흐린 숫자뿐이다. 오늘은 숫자만 짙게 하고 구슬에 고리를 두르지 않는다.
 */
@Composable
internal fun HistoryMonth(
    history: HistoryYear,
    sprites: BeadSprites,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val month = history.months.last()
    val grid = remember(month, locale) { MonthGrid(month, WeekFields.of(locale).firstDayOfWeek) }
    val beadDays = remember(month, history) { grid.days.filter { it in history.days } }
    val onPick: (LocalDate) -> Unit = { onIntent(HabitDetailIntent.SelectBoardDay(it)) }
    Column(modifier = modifier) {
        HistoryHeading(
            title = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).asDateTitle(locale),
            hint = stringResource(R.string.habit_detail_history_months_hint).takeIf { beadDays.isNotEmpty() },
        )
        WeekdayLetters(history = history, modifier = Modifier.padding(top = 18.dp, start = GRID_SIDE, end = GRID_SIDE))
        MonthDays(
            grid = grid,
            history = history,
            sprites = sprites,
            onPick = onPick,
            modifier = Modifier
                .padding(top = 6.dp, start = GRID_SIDE, end = GRID_SIDE)
                .monthSemantics(month, history, onPick),
        )
    }
}

/** 요일 줄. 오늘의 요일만 짙다. */
@Composable
private fun WeekdayLetters(history: HistoryYear, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val first = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    Row(modifier = modifier.fillMaxWidth().clearAndSetSemantics {}) {
        repeat(DAYS_IN_WEEK) { index ->
            val day = first.plus(index.toLong())
            val isToday = history.isThisYear && day == history.today.dayOfWeek
            Text(
                text = day.getDisplayName(TextStyle.NARROW, locale),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = DayText),
                color = if (isToday) MaterialTheme.colorScheme.onBackground else HistoryInk.faint,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthDays(
    grid: MonthGrid,
    history: HistoryYear,
    sprites: BeadSprites,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val beadDays = remember(grid, history) { grid.days.filter { it in history.days } }
    val currentOnPick by rememberUpdatedState(onPick)
    val numbers = rememberDayNumbers(grid, history.today)
    val inks = DayInks(MaterialTheme.colorScheme.onBackground, HistoryInk.quiet, HistoryInk.faint.copy(alpha = AHEAD))
    val missed = MissedDot.now
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT * grid.weeks)
            .pointerInput(grid, beadDays) {
                detectTapGestures { tap ->
                    val cell = Size(size.width.toFloat() / DAYS_IN_WEEK, size.height.toFloat() / grid.weeks)
                    grid.nearest(beadDays, tap, cell, reach = cell.height * TAP_SHARE)?.let(currentOnPick)
                }
            },
    ) {
        val cell = Size(size.width / DAYS_IN_WEEK, size.height / grid.weeks)
        grid.days.forEachIndexed { index, day ->
            val middle = grid.center(day, cell)
            val seat = Offset(middle.x, middle.y - cell.height / 2 + BEAD_LINE.toPx())
            val beads = history.days[day]
            when {
                beads != null -> drawHistoryDay(sprites, beads, seat, BEAD_MAX.toPx())
                day in history.from..history.to -> drawCircle(missed, radius = MISSED_RADIUS.toPx(), center = seat)
            }
            drawDayNumber(numbers[index], inks.of(day, history), Offset(middle.x, middle.y + cell.height / 2))
        }
    }
}

/** 오늘 · 지난 날 · 아직 오지 않은 날의 숫자 색. */
private class DayInks(val today: Color, val past: Color, val ahead: Color) {
    fun of(day: LocalDate, history: HistoryYear): Color = when {
        day == history.today -> today
        day in history.from..history.to -> past
        else -> ahead
    }
}

/** 숫자의 아래 끝이 칸 바닥에서 조금 떠 있게 적는다. [bottom] 은 칸 바닥의 가운데. */
private fun DrawScope.drawDayNumber(number: TextLayoutResult, ink: Color, bottom: Offset) = drawText(
    textLayoutResult = number,
    color = ink,
    topLeft = Offset(bottom.x - number.size.width / 2f, bottom.y - NUMBER_FOOT.toPx() - number.size.height),
)

@Composable
private fun rememberDayNumbers(grid: MonthGrid, today: LocalDate): List<TextLayoutResult> {
    val measurer = rememberTextMeasurer(cacheSize = NUMBERS_CACHE)
    val style = MaterialTheme.typography.labelSmall.copy(fontSize = DayText, lineHeight = DayText)
    return remember(measurer, grid, today, style) {
        grid.days.map { day ->
            val weight = if (day == today) FontWeight.SemiBold else FontWeight.Normal
            measurer.measure(day.dayOfMonth.toString(), style.copy(fontWeight = weight))
        }
    }
}

/** 칸 가운데에 놓인 첫 구슬이 글줄의 왼쪽 끝 가까이에 오도록 칸을 조금 넓게 잡는다. */
private val GRID_SIDE = 12.dp
private val DayText = 11.textDp
private val ROW_HEIGHT = 54.dp

/** 칸 위에서 구슬 가운데까지. */
private val BEAD_LINE = 18.dp
private val BEAD_MAX = 28.dp
private val MISSED_RADIUS = 2.dp
private val NUMBER_FOOT = 5.dp
private const val AHEAD = 0.5f
private const val TAP_SHARE = 0.7f
private const val NUMBERS_CACHE = 40
