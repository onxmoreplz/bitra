package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import java.util.Locale
import java.time.format.TextStyle as DateTextStyle
import java.time.Month
import java.time.YearMonth

private const val MONTHS = 12
private const val MAX_DAYS = 31

// 사진 속 원목 기록판처럼 줄 간격이 칸 폭보다 좁다. 판 비율은 칸 수에서 계산해 31일 줄이 판 밖으로 나가지 않게 한다
private const val ROW_RATIO = 0.72f
private const val LABEL_COLUMN = 1.2f // 날짜 숫자 칸 폭 (구멍 칸 = 1)
private const val HEADER_ROWS = 1.6f // 월 표시 줄 높이 (구멍 줄 = 1)
private const val MARGIN = 0.6f
private const val HOLE_RATIO = 0.17f // 칸 대비 구멍 반지름
private const val CORNER_RATIO = 0.6f
private const val LABEL_SIZE = 0.42f // 칸 대비 글자 크기
private const val LABEL_GAP = 0.25f
private const val HALF_CELL = 0.5f
private const val BOARD_ASPECT =
    (MARGIN * 2 + LABEL_COLUMN + MONTHS) / (MARGIN * 2 + HEADER_ROWS * ROW_RATIO + MAX_DAYS * ROW_RATIO)

// 막대: 구멍에서 왼쪽 아래로 비스듬히 튀어나온 나무 막대 (빛이 오른쪽 위에서 온다)
private const val PEG_LENGTH_X = -0.42f
private const val PEG_LENGTH_Y = 0.2f
private const val PEG_WIDTH = 2.1f // 구멍 반지름 대비
private const val SHADOW_OFFSET = 0.08f
private const val PEG_END_RING = 0.7f

private val BoardWood = Color(0xFFEDE1CC)
private val BoardEdge = Color(0xFFDCCBAE)
private val Engraving = Color(0xFFA8957A)
private val Hole = Color(0xFF3B342D)
private val PegWood = Color(0xFFD8B587)
private val PegEnd = Color(0xFFEBD2AC)
private val PegShadow = Color(0x26000000)


/** 구슬을 한 알이라도 담은 날들. 판은 날마다 담은 수가 아니라 담았는지만 보여준다. */
@Immutable
internal class BeadDays(private val days: Set<LocalDate>) {
    fun countIn(year: Int): Int = days.count { it.year == year }

    fun monthDaysIn(year: Int): Set<Pair<Int, Int>> =
        days.filter { it.year == year }.map { it.monthValue to it.dayOfMonth }.toSet()
}

/** 연간 기록판을 띄운다. 구슬을 한 알이라도 담은 날에 나무 막대가 꽂힌다. */
@Composable
internal fun YearBoardDialog(
    year: Int,
    beadDays: BeadDays,
    canShowPrevious: Boolean,
    canShowNext: Boolean,
    onIntent: (HabitDetailIntent) -> Unit,
) {
    Dialog(onDismissRequest = { onIntent(HabitDetailIntent.CloseYearBoard) }) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BitraRoundButton(
                        symbol = "‹",
                        contentDescription = stringResource(R.string.habit_detail_board_previous),
                        onClick = { onIntent(HabitDetailIntent.ShowPreviousYear) },
                        enabled = canShowPrevious,
                    )
                    Text(
                        text = stringResource(R.string.habit_detail_board_year, year),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    BitraRoundButton(
                        symbol = "›",
                        contentDescription = stringResource(R.string.habit_detail_board_next),
                        onClick = { onIntent(HabitDetailIntent.ShowNextYear) },
                        enabled = canShowNext,
                    )
                }
                YearBoard(year = year, beadDays = beadDays, modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.habit_detail_board_summary, beadDays.countIn(year)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
internal fun YearBoard(
    year: Int,
    beadDays: BeadDays,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val filled = beadDays.monthDaysIn(year)
    Canvas(modifier = modifier.aspectRatio(BOARD_ASPECT)) {
        val cell = size.width / (MARGIN * 2 + LABEL_COLUMN + MONTHS)
        val grid = BoardGrid(
            cell = cell,
            row = cell * ROW_RATIO,
            top = cell * (MARGIN + HEADER_ROWS * ROW_RATIO),
            left = cell * (MARGIN + LABEL_COLUMN),
        )
        drawRoundRect(BoardEdge, cornerRadius = CornerRadius(cell * CORNER_RATIO))
        drawRoundRect(
            BoardWood,
            topLeft = Offset(cell * SHADOW_OFFSET, cell * SHADOW_OFFSET),
            size = size.copy(
                width = size.width - cell * SHADOW_OFFSET * 2,
                height = size.height - cell * SHADOW_OFFSET * 2,
            ),
            cornerRadius = CornerRadius(cell * CORNER_RATIO),
        )
        drawLabels(textMeasurer, grid)
        for (month in 1..MONTHS) {
            val days = YearMonth.of(year, month).lengthOfMonth()
            for (day in 1..days) {
                val center = grid.center(month, day)
                if ((month to day) in filled) drawPeg(center, cell) else drawCircle(Hole, cell * HOLE_RATIO, center)
            }
        }
    }
}

private class BoardGrid(val cell: Float, val row: Float, val top: Float, val left: Float) {
    fun center(month: Int, day: Int) = Offset(left + cell * (month - HALF_CELL), top + row * (day - HALF_CELL))
}

private fun DrawScope.drawLabels(textMeasurer: TextMeasurer, grid: BoardGrid) {
    val fontSize = (grid.cell * LABEL_SIZE / density).sp
    val style = TextStyle(color = Engraving, fontSize = fontSize, fontWeight = FontWeight.SemiBold)
    // 기기 언어의 짧은 월 이름: 영어 Jan…Dec, 한국어 1월…12월
    val locale = Locale.getDefault()
    Month.entries.map { it.getDisplayName(DateTextStyle.SHORT, locale) }.forEachIndexed { index, label ->
        val layout = textMeasurer.measure(label, style)
        val center = grid.center(index + 1, 0)
        drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
    }
    for (day in 1..MAX_DAYS) {
        val layout = textMeasurer.measure(day.toString(), style)
        val y = grid.center(1, day).y
        val x = grid.left - grid.cell * LABEL_GAP - layout.size.width
        drawText(layout, topLeft = Offset(x, y - layout.size.height / 2f))
    }
}

/** 구멍에 꽂힌 나무 막대: 그림자 → 몸통 → 잘린 끝면 순서로 그린다. */
private fun DrawScope.drawPeg(hole: Offset, cell: Float) {
    val radius = cell * HOLE_RATIO
    val tip = hole + Offset(cell * PEG_LENGTH_X, cell * PEG_LENGTH_Y)
    val shadowShift = Offset(cell * SHADOW_OFFSET, cell * SHADOW_OFFSET)
    val width = radius * PEG_WIDTH
    drawLine(PegShadow, hole + shadowShift, tip + shadowShift * 2f, strokeWidth = width, cap = StrokeCap.Round)
    drawLine(PegWood, hole, tip, strokeWidth = width, cap = StrokeCap.Round)
    drawCircle(PegEnd, radius = width / 2f, center = tip)
    drawCircle(PegWood, radius = width / 2f * PEG_END_RING, center = tip, alpha = 0.5f)
}

@Preview(widthDp = 360)
@Composable
private fun YearBoardPreview() {
    val beads = BeadDays((0 until 140).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }.toSet())
    YearBoard(year = 2026, beadDays = beads, modifier = Modifier.padding(16.dp))
}
