package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadSprites
import com.habittracker.bitra.core.designsystem.component.BitraAccent
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.component.drawBead
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/**
 * 시작한 달부터 지금까지, 달마다 하루 한 자리. 담은 날에는 구슬이, 거른 날에는 점이 있다.
 * 달이 하나나 둘뿐이면 그만큼 크게 놓는다: 막 시작한 사람의 화면도 비어 보이지 않는다.
 */
@Composable
internal fun HistoryMonths(
    state: HabitDetailState,
    history: HistoryYear,
    sprites: BeadSprites,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val months = history.months
    val perRow = if (months.size == FOUR_MONTHS) 2 else months.size.coerceAtMost(MONTHS_PER_ROW)
    Column(modifier = modifier) {
        HistoryHeading(
            title = stringResource(R.string.habit_detail_history_months),
            hint = stringResource(
                if (state.dailyLimit > 1) {
                    R.string.habit_detail_history_months_hint_sizes
                } else {
                    R.string.habit_detail_history_months_hint
                },
            ),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.padding(start = MONTHS_SIDE, end = MONTHS_SIDE, top = 24.dp),
        ) {
            months.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(MONTH_GAP)) {
                    row.forEach { month ->
                        MonthOfBeads(
                            month = month,
                            history = history,
                            sprites = sprites,
                            onPick = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(perRow - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** 한 달. 구슬이나 그 둘레를 누르면 가장 가까운 담은 날이 열린다. */
@Composable
private fun MonthOfBeads(
    month: YearMonth,
    history: HistoryYear,
    sprites: BeadSprites,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val grid = remember(month, locale) { MonthGrid(month, WeekFields.of(locale).firstDayOfWeek) }
    val beadDays = remember(month, history) { grid.days.filter { it in history.days } }
    val beads = beadDays.sumOf { history.days.getValue(it).beads }
    val currentOnPick by rememberUpdatedState(onPick)
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
    val description = pluralStringResource(R.plurals.habit_detail_history_month, beads, name, beads)
    val openLabel = stringResource(R.string.habit_detail_history_open_day)
    Column(
        // 화면을 읽어 주는 사람에게는 달 하나가 단추 하나다. 누르면 그달의 마지막 날이 열리고 거기서 앞뒤로 넘긴다
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            beadDays.lastOrNull()?.let { latest ->
                onClick(openLabel) {
                    currentOnPick(latest)
                    true
                }
            }
        },
    ) {
        MonthName(month = month, beads = beads)
        val marks = DayMarkColors(BitraAccent.now, MissedDot.now, OutsideDot.now)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(DAYS_IN_WEEK.toFloat() / grid.weeks)
                .pointerInput(grid, beadDays) {
                    detectTapGestures { tap ->
                        grid.nearest(beadDays, tap, cell = size.width.toFloat() / DAYS_IN_WEEK)?.let(currentOnPick)
                    }
                },
        ) {
            val cell = size.width / DAYS_IN_WEEK
            grid.days.forEach { drawMonthDay(history.mark(it), sprites, marks, grid.center(it, cell), cell) }
        }
    }
}

@Composable
private fun MonthName(month: YearMonth, beads: Int, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    Row(modifier = modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, bottom = 6.dp)) {
        Text(
            text = month.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale).asDateTitle(locale),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = MonthNameSize),
            maxLines = 1,
            modifier = Modifier.weight(1f).alignByBaseline(),
        )
        if (beads > 0) {
            Text(
                text = beads.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = HistoryInk.faint,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/** 달 하나의 자리: 첫 요일은 기기 지역을 따르고, 필요한 주만큼만 줄을 쓴다. */
@Immutable
private class MonthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek) {
    val days: List<LocalDate> = (1..month.lengthOfMonth()).map(month::atDay)
    private val lead = (days.first().dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val weeks: Int = (lead + days.size + DAYS_IN_WEEK - 1) / DAYS_IN_WEEK

    fun center(day: LocalDate, cell: Float): Offset {
        val index = lead + day.dayOfMonth - 1
        return Offset((index % DAYS_IN_WEEK + HALF) * cell, (index / DAYS_IN_WEEK + HALF) * cell)
    }

    /** 누른 곳에서 가장 가까운 담은 날. [TAP_REACH] 칸보다 멀면 null. */
    fun nearest(beadDays: List<LocalDate>, tap: Offset, cell: Float): LocalDate? =
        beadDays.minByOrNull { (center(it, cell) - tap).getDistance() }
            ?.takeIf { (center(it, cell) - tap).getDistance() <= cell * TAP_REACH }
}

/** 달력의 하루. [counted] 는 시작한 날부터 오늘까지에 든 날이다. */
private class DayMark(val beads: HistoryDay?, val isToday: Boolean, val counted: Boolean)

private class DayMarkColors(val today: Color, val missed: Color, val outside: Color)

private fun HistoryYear.mark(day: LocalDate) = DayMark(days[day], isToday = day == today, counted = day in from..to)

private fun DrawScope.drawMonthDay(
    day: DayMark,
    sprites: BeadSprites,
    colors: DayMarkColors,
    center: Offset,
    cell: Float,
) {
    if (day.isToday) {
        drawCircle(colors.today, radius = cell * HALF, center = center, style = Stroke(width = 1.dp.toPx()))
    }
    if (day.beads != null) {
        drawHistoryDay(sprites, day.beads, center, cell * MONTH_BEAD_SHARE)
    } else {
        drawCircle(if (day.counted) colors.missed else colors.outside, radius = cell * DOT_SHARE, center = center)
    }
}

/** 하루의 구슬. [largest] 는 하루 몫을 다 담은 날의 지름이다. 두 사람이 다 담은 날은 두 알이 살짝 겹쳐 놓인다. */
internal fun DrawScope.drawHistoryDay(sprites: BeadSprites, day: HistoryDay, center: Offset, largest: Float) {
    val diameter = largest * (SMALLEST_BEAD + (1f - SMALLEST_BEAD) * day.fill)
    if (day.colors.size > 1) {
        val each = largest * PAIR_BEAD
        val apart = Offset(largest * PAIR_APART, largest * PAIR_APART)
        drawBead(sprites, day.colors.first(), center - apart, each)
        drawBead(sprites, day.colors.last(), center + apart, each)
    } else {
        drawBead(sprites, day.colors.first(), center, diameter)
    }
}

private const val MONTHS_PER_ROW = 3
private const val FOUR_MONTHS = 4
private const val DAYS_IN_WEEK = 7
private const val HALF = 0.5f

/** 누른 곳에서 구슬까지 이만큼(칸의 배수) 떨어져도 그 구슬을 연다: 작은 달에서도 손가락으로 고를 수 있게. */
private const val TAP_REACH = 1.6f

private const val MONTH_BEAD_SHARE = 0.86f
private const val DOT_SHARE = 0.09f
private const val SMALLEST_BEAD = 0.62f
private const val PAIR_BEAD = 0.66f
private const val PAIR_APART = 0.17f

/** 구슬은 칸보다 작아 옆 여백이 조금 넓어 보인다. 글줄과 왼쪽 끝을 맞추려고 3dp 줄인다. */
private val MONTHS_SIDE = HISTORY_SIDE - 3.dp
private val MONTH_GAP = 20.dp
private val MonthNameSize = 15.textDp
private val MissedDot = DayNight(Color(0x809F8B75), Color(0xFFA79C8E))
private val OutsideDot = DayNight(Color(0x40B3A38F), NightTones.Line)
