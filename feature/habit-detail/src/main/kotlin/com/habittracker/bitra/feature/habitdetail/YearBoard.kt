package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.sin
import kotlin.random.Random
import java.time.LocalDate
import java.util.Locale
import java.time.format.TextStyle as DateTextStyle
import java.time.Month
import java.time.YearMonth

private const val MONTHS = 12
private const val MAX_DAYS = 31

// 판은 가로로 긴 12 × 31: 달이 줄(위→아래 1~12월), 날짜가 칸(왼→오 1~31일)이다. 칸은 정사각형이다.
// 사진으로 바꿀 때도 같은 격자를 쓴다 (BoardSkin 설명 참고).
private const val LABEL_COLUMN = 2.4f // 월 이름 칸 폭 (구멍 칸 = 1)
private const val HEADER_ROWS = 1.6f // 날짜 숫자 줄 높이 (구멍 줄 = 1)
private const val MARGIN = 0.6f
private const val HOLE_RATIO = 0.22f // 칸 대비 구멍 반지름
private const val CORNER_RATIO = 0.7f
private const val HALF_CELL = 0.5f
private const val LABEL_SP = 9f // 칸이 작아 글자는 칸 크기가 아니라 고정 크기로 쓴다
private const val LABEL_GAP = 0.35f
private const val DAY_LABEL_STEP = 5
private const val BOARD_ASPECT =
    (MARGIN * 2 + LABEL_COLUMN + MAX_DAYS) / (MARGIN * 2 + HEADER_ROWS + MONTHS)

// 막대: 구멍에서 왼쪽 아래로 비스듬히 튀어나온 나무 막대 (빛이 오른쪽 위에서 온다)
private const val PEG_LENGTH_X = -0.5f
private const val PEG_LENGTH_Y = 0.22f
private const val PEG_WIDTH = 2.0f // 구멍 반지름 대비
private const val SHADOW_OFFSET = 0.08f
private const val PEG_END_RING = 0.7f
private const val PEG_END_ALPHA = 0.5f

// 결: 가로로 흐르는 가는 선들. 시드를 고정해 그릴 때마다 같은 모양이 나온다
private const val GRAIN_LINES = 34
private const val GRAIN_SEED = 7
private const val GRAIN_STEPS = 24
private const val GRAIN_WAVE = 0.35f
private const val GRAIN_AMPLITUDE = 0.01f
private const val GRAIN_WIDTH_RANGE = 1.5f
private const val FULL_TURN = 6.2831855f
private const val GRAIN_ALPHA_MIN = 0.05f
private const val GRAIN_ALPHA_RANGE = 0.1f
private const val LIGHT_ALPHA = 0.22f
private const val HOLE_LIP_OFFSET = 0.06f

private val BoardWood = Color(0xFFEBD9C7)
private val BoardEdge = Color(0xFFD6BCA5)
private val GrainColor = Color(0xFF9C7764)
private val Engraving = Color(0xFF8F7766)
private val Hole = Color(0xFF2E2822)
private val HoleLip = Color(0xFFFFFFFF)
private val PegWood = Color(0xFFE3C6AC)
private val PegLight = Color(0xFFFAF1E8)
private val PegEnd = Color(0xFFEAD2BC)
private val PegShadow = Color(0x33000000)

/**
 * 판의 바탕. 기본은 코드로 그린 나무판이다.
 * [photo]를 주면 그 사진을 판 전체에 맞춰 깔고 구멍·막대만 위에 그린다. 사진은 판 가장자리까지 잘려 있고,
 * 가로 [MAX_DAYS]칸 × 세로 [MONTHS]줄 격자가 위의 마진·라벨 칸 비율에 맞아야 한다
 * (가로 2×MARGIN+LABEL_COLUMN+31칸, 세로 2×MARGIN+HEADER_ROWS+12줄).
 */
@Immutable
internal class BoardSkin(val photo: ImageBitmap? = null)

/** 구슬을 한 알이라도 담은 날들. 판은 날마다 담은 수가 아니라 담았는지만 보여준다. */
@Immutable
internal class BeadDays(private val days: Set<LocalDate>) {
    fun monthDaysIn(year: Int): Set<Pair<Int, Int>> =
        days.filter { it.year == year }.map { it.monthValue to it.dayOfMonth }.toSet()
}

/** 연간 기록판을 띄운다. 구슬을 한 알이라도 담은 날에 나무 막대가 꽂히고, 아래에 담은 날짜·시간 내역이 쪽으로 나온다. */
@Composable
internal fun YearBoardDialog(
    state: HabitDetailState,
    beadDays: BeadDays,
    onIntent: (HabitDetailIntent) -> Unit,
) {
    val year = state.boardYear ?: return
    // 판이 가로로 길어서 기본 대화상자 폭 대신 화면 폭을 거의 다 쓴다
    Dialog(
        onDismissRequest = { onIntent(HabitDetailIntent.CloseYearBoard) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BitraRoundButton(
                        symbol = "‹",
                        contentDescription = stringResource(R.string.habit_detail_board_previous),
                        onClick = { onIntent(HabitDetailIntent.ShowPreviousYear) },
                        enabled = year > (state.firstBoardYear ?: year),
                    )
                    Text(
                        text = stringResource(R.string.habit_detail_board_year, year),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    BitraRoundButton(
                        symbol = "›",
                        contentDescription = stringResource(R.string.habit_detail_board_next),
                        onClick = { onIntent(HabitDetailIntent.ShowNextYear) },
                        enabled = year < (state.today?.year ?: year),
                    )
                }
                YearBoard(year = year, beadDays = beadDays, modifier = Modifier.fillMaxWidth())
                BeadHistory(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 16.dp))
            }
        }
    }
}

@Composable
internal fun YearBoard(
    year: Int,
    beadDays: BeadDays,
    modifier: Modifier = Modifier,
    skin: BoardSkin = BoardSkin(),
) {
    val textMeasurer = rememberTextMeasurer()
    val filled = beadDays.monthDaysIn(year)
    val description = pluralStringResource(R.plurals.habit_detail_board_description, filled.size, filled.size, year)
    Canvas(modifier = modifier.aspectRatio(BOARD_ASPECT).semantics { contentDescription = description }) {
        val cell = size.width / (MARGIN * 2 + LABEL_COLUMN + MAX_DAYS)
        val grid = BoardGrid(
            cell = cell,
            top = cell * (MARGIN + HEADER_ROWS),
            left = cell * (MARGIN + LABEL_COLUMN),
        )
        drawBoardBase(skin, cell)
        drawLabels(textMeasurer, grid)
        for (month in 1..MONTHS) {
            val days = YearMonth.of(year, month).lengthOfMonth()
            for (day in 1..days) {
                val center = grid.center(month, day)
                if ((month to day) in filled) drawPeg(center, cell) else drawHole(center, cell)
            }
        }
    }
}

private class BoardGrid(val cell: Float, val top: Float, val left: Float) {
    /** [month] 줄, [day] 칸의 중심. 0번 줄·0번 칸은 라벨 자리다. */
    fun center(month: Int, day: Int) = Offset(left + cell * (day - HALF_CELL), top + cell * (month - HALF_CELL))
}

/** 판 바탕: 사진이 있으면 사진, 없으면 가장자리 → 결 → 윗왼쪽 빛 순서로 그린다. */
private fun DrawScope.drawBoardBase(skin: BoardSkin, cell: Float) {
    val corner = CornerRadius(cell * CORNER_RATIO)
    val photo = skin.photo
    if (photo != null) {
        drawImage(photo, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
        return
    }
    drawRoundRect(BoardEdge, cornerRadius = corner)
    val inset = cell * SHADOW_OFFSET
    drawRoundRect(
        BoardWood,
        topLeft = Offset(inset, inset),
        size = size.copy(width = size.width - inset * 2, height = size.height - inset * 2),
        cornerRadius = corner,
    )
    drawGrain()
    val light = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = LIGHT_ALPHA), Color.Transparent),
        end = Offset(size.width, size.height),
    )
    drawRoundRect(light, cornerRadius = corner)
}

private fun DrawScope.drawGrain() {
    val random = Random(GRAIN_SEED)
    repeat(GRAIN_LINES) {
        val y = random.nextFloat() * size.height
        val phase = random.nextFloat() * FULL_TURN
        val amplitude = size.height * GRAIN_AMPLITUDE * (1f + random.nextFloat())
        val path = Path().apply {
            for (step in 0..GRAIN_STEPS) {
                val x = size.width * step / GRAIN_STEPS
                val dy = amplitude * sin(phase + step * GRAIN_WAVE)
                if (step == 0) moveTo(x, y + dy) else lineTo(x, y + dy)
            }
        }
        val alpha = GRAIN_ALPHA_MIN + random.nextFloat() * GRAIN_ALPHA_RANGE
        val width = 1f + random.nextFloat() * GRAIN_WIDTH_RANGE
        drawPath(path, GrainColor.copy(alpha = alpha), style = Stroke(width = width))
    }
}

private fun DrawScope.drawLabels(textMeasurer: TextMeasurer, grid: BoardGrid) {
    val style = TextStyle(color = Engraving, fontSize = LABEL_SP.sp, fontWeight = FontWeight.SemiBold)
    // 기기 언어의 짧은 월 이름: 영어 Jan…Dec, 한국어 1월…12월
    val locale = Locale.getDefault()
    Month.entries.map { it.getDisplayName(DateTextStyle.SHORT, locale) }.forEachIndexed { index, label ->
        val layout = textMeasurer.measure(label, style)
        val y = grid.center(index + 1, 1).y
        val x = grid.left - grid.cell * LABEL_GAP - layout.size.width
        drawText(layout, topLeft = Offset(x, y - layout.size.height / 2f))
    }
    // 31칸에 숫자를 다 쓰면 겹치므로 1과 5의 배수만 쓴다
    for (day in 1..MAX_DAYS) {
        if (day != 1 && day % DAY_LABEL_STEP != 0) continue
        val layout = textMeasurer.measure(day.toString(), style)
        val x = grid.center(1, day).x
        val y = grid.top - grid.cell * LABEL_GAP - layout.size.height
        drawText(layout, topLeft = Offset(x - layout.size.width / 2f, y))
    }
}

/** 빈 날의 구멍: 안쪽이 어둡고 아래쪽 가장자리에 빛이 걸린다. */
private fun DrawScope.drawHole(center: Offset, cell: Float) {
    val radius = cell * HOLE_RATIO
    drawCircle(HoleLip, radius, center + Offset(0f, cell * HOLE_LIP_OFFSET))
    drawCircle(Hole, radius, center)
}

/** 구멍에 꽂힌 나무 막대: 그림자 → 몸통 → 윗면 빛 → 잘린 끝면 순서로 그린다. */
private fun DrawScope.drawPeg(hole: Offset, cell: Float) {
    val radius = cell * HOLE_RATIO
    val tip = hole + Offset(cell * PEG_LENGTH_X, cell * PEG_LENGTH_Y)
    val shadowShift = Offset(cell * SHADOW_OFFSET, cell * SHADOW_OFFSET)
    val width = radius * PEG_WIDTH
    drawLine(PegShadow, hole + shadowShift, tip + shadowShift * 2f, strokeWidth = width, cap = StrokeCap.Round)
    drawLine(PegWood, hole, tip, strokeWidth = width, cap = StrokeCap.Round)
    val lift = Offset(0f, -width * HALF_CELL * HALF_CELL)
    drawLine(PegLight, hole + lift, tip + lift, strokeWidth = width * HALF_CELL, cap = StrokeCap.Round)
    drawCircle(PegEnd, radius = width / 2f, center = tip)
    drawCircle(PegWood, radius = width / 2f * PEG_END_RING, center = tip, alpha = PEG_END_ALPHA)
}

@Preview(widthDp = 360)
@Composable
private fun YearBoardPreview() {
    val beads = BeadDays((0 until 140).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }.toSet())
    YearBoard(year = 2026, beadDays = beads, modifier = Modifier.padding(16.dp))
}
