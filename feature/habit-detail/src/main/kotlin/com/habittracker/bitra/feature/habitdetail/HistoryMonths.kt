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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadSprites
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
 * 크게 편 달([HistoryMonth])보다 앞선 달들을 작게 놓는다. 담은 날에는 구슬이, 거른 날에는 점이 있다.
 * 한 줄에 늘 셋이라 달이 적어도 구슬이 커지지 않는다 (2027-01-02, 달 하나가 화면을 채우던 것을 바꿈).
 */
@Composable
internal fun EarlierMonths(
    history: HistoryYear,
    sprites: BeadSprites,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val months = history.months.dropLast(1)
    if (months.isEmpty()) return
    Column(modifier = modifier) {
        HistoryHeading(title = stringResource(R.string.habit_detail_history_earlier_months), hint = null)
        Column(
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.padding(start = MONTHS_SIDE, end = MONTHS_SIDE, top = 20.dp),
        ) {
            months.chunked(MONTHS_PER_ROW).forEach { row ->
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
                    repeat(MONTHS_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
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
    val currentOnPick by rememberUpdatedState(onPick)
    Column(modifier = modifier.monthSemantics(month, history, onPick)) {
        MonthName(month = month, beads = history.beadsOn(beadDays))
        val missed = MissedDot.now
        val outside = OutsideDot.now
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(DAYS_IN_WEEK.toFloat() / grid.weeks)
                .pointerInput(grid, beadDays) {
                    detectTapGestures { tap ->
                        val cell = size.width.toFloat() / DAYS_IN_WEEK
                        grid.nearest(beadDays, tap, Size(cell, cell), cell * TAP_REACH)?.let(currentOnPick)
                    }
                },
        ) {
            val cell = size.width / DAYS_IN_WEEK
            grid.days.forEach { day ->
                val center = grid.center(day, Size(cell, cell))
                val beads = history.days[day]
                if (beads != null) {
                    drawHistoryDay(sprites, beads, center, cell * MONTH_BEAD_SHARE)
                } else {
                    val dot = if (day in history.from..history.to) missed else outside
                    drawCircle(dot, radius = cell * DOT_SHARE, center = center)
                }
            }
        }
    }
}

internal fun HistoryYear.beadsOn(days: List<LocalDate>): Int = days.sumOf { this.days.getValue(it).beads }

/** 화면을 읽어 주는 사람에게는 달 하나가 단추 하나다. 누르면 그달의 마지막 날이 열리고 거기서 앞뒤로 넘긴다. */
@Composable
internal fun Modifier.monthSemantics(
    month: YearMonth,
    history: HistoryYear,
    onPick: (LocalDate) -> Unit,
): Modifier {
    val beadDays = remember(month, history) { history.days.keys.filter { YearMonth.from(it) == month }.sorted() }
    val beads = history.beadsOn(beadDays)
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, LocalConfiguration.current.locales[0])
    val description = pluralStringResource(R.plurals.habit_detail_history_month, beads, name, beads)
    val openLabel = stringResource(R.string.habit_detail_history_open_day)
    return clearAndSetSemantics {
        contentDescription = description
        beadDays.lastOrNull()?.let { latest ->
            onClick(openLabel) {
                onPick(latest)
                true
            }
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
                text = pluralStringResource(R.plurals.habit_detail_history_count, beads, beads),
                style = MaterialTheme.typography.labelSmall,
                color = HistoryInk.faint,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/** 달 하나의 자리: 첫 요일은 기기 지역을 따르고, 필요한 주만큼만 줄을 쓴다. */
@Immutable
internal class MonthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek) {
    val days: List<LocalDate> = (1..month.lengthOfMonth()).map(month::atDay)
    private val lead = (days.first().dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val weeks: Int = (lead + days.size + DAYS_IN_WEEK - 1) / DAYS_IN_WEEK

    fun center(day: LocalDate, cell: Size): Offset {
        val index = lead + day.dayOfMonth - 1
        return Offset((index % DAYS_IN_WEEK + HALF) * cell.width, (index / DAYS_IN_WEEK + HALF) * cell.height)
    }

    /** 누른 곳에서 가장 가까운 담은 날. [reach] 보다 멀면 null. */
    fun nearest(beadDays: List<LocalDate>, tap: Offset, cell: Size, reach: Float): LocalDate? =
        beadDays.minByOrNull { (center(it, cell) - tap).getDistance() }
            ?.takeIf { (center(it, cell) - tap).getDistance() <= reach }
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
internal const val DAYS_IN_WEEK = 7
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
internal val MissedDot = DayNight(Color(0x809F8B75), Color(0xFFA79C8E))
private val OutsideDot = DayNight(Color(0x40B3A38F), NightTones.Line)
