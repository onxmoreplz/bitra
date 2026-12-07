package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import kotlin.math.floor
import kotlin.random.Random

/** 구슬을 한 알이라도 담은 날들. 판은 날마다 담은 수가 아니라 담았는지만 보여준다 (하루 여러 알이어도 막대 하나). */
@Immutable
internal class BeadDays(private val days: Set<LocalDate>) {
    operator fun contains(day: LocalDate) = day in days
    fun countIn(year: Int) = days.count { it.year == year }
}

/** 날짜별 담은 구슬 수. Compose 가 안정적으로 다루도록 감싼다. */
@Immutable
internal class BeadCounts(private val counts: Map<LocalDate, Int>) {
    operator fun get(day: LocalDate): Int = counts[day] ?: 0
}

/**
 * 세로로 긴 나무 기록판: 위에 달(1~12월), 왼쪽에 날짜(1~31일). 없는 날짜(2월 30일 등)에는 구멍이 없다.
 * 담은 날엔 너도밤나무 막대가 꽂히고, 지나간 빈 날은 홈, 앞으로 올 날은 테두리만 있다.
 * 날짜를 누르면 [onSelectDay] 로 알린다 (앞으로 올 날은 알리지 않는다).
 */
@Composable
internal fun YearBoard(
    year: Int,
    beadDays: BeadDays,
    today: LocalDate,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val description = beadDays.countIn(year).let {
        pluralStringResource(R.plurals.habit_detail_board_description, it, it, year)
    }
    val currentOnSelectDay by rememberUpdatedState(onSelectDay)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val unit = widthPx / YearBoardGrid.WIDTH
        // 막대 그림은 판 크기가 바뀔 때만 다시 만든다
        val pegs = remember(unit) { PegSprite.createSet(unit) }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(YearBoardGrid.WIDTH / YearBoardGrid.HEIGHT)
                .shadow(BOARD_ELEVATION, RoundedCornerShape(BOARD_CORNER_DP), clip = false)
                .semantics { contentDescription = description }
                .pointerInput(year, beadDays) {
                    detectTapGestures { tap ->
                        // 막대가 꽂힌 날만 누를 수 있다
                        YearBoardGrid.dayAt(tap / unit, year)
                            ?.takeIf { it in beadDays }
                            ?.let(currentOnSelectDay)
                    }
                },
        ) {
            drawBoardBase(unit)
            drawLabels(textMeasurer, unit)
            // 고른 날: 칸 뒤에 은은한 원목색 판을 깔아 막대가 그 위에 서 있게 한다 (테두리 원은 막대와 겹쳐 어색해서 쓰지 않는다)
            selectedDay?.takeIf { it.year == year }?.let { day ->
                val center = YearBoardGrid.center(day.monthValue, day.dayOfMonth) * unit
                val half = Offset(SELECTION_HALF_W, SELECTION_HALF_H) * unit
                drawRoundRect(
                    SelectionFill,
                    topLeft = center - half,
                    size = Size(half.x * 2, half.y * 2),
                    cornerRadius = CornerRadius(SELECTION_CORNER * unit),
                )
            }
            drawDays(year, beadDays, today, pegs, unit)
        }
    }
}

/**
 * 판 단위 격자. 판 폭 [WIDTH] = 350 단위로 두고 화면 폭에 맞춰 늘린다.
 * 날짜 줄 간격은 22, 달 칸 간격은 남는 폭을 12로 나눈 값이다.
 */
internal object YearBoardGrid {
    const val WIDTH = 350f
    private const val LEFT = 36f
    private const val RIGHT = 12f
    const val TOP = 34f
    const val ROW = 22f
    private const val BOTTOM = 26f
    private const val HALF = 0.5f
    const val MONTHS = 12
    const val DAYS = 31
    const val HEIGHT = TOP + ROW * DAYS + BOTTOM
    const val COLUMN = (WIDTH - LEFT - RIGHT) / MONTHS
    const val MONTH_LABEL_Y = 26f
    const val DAY_LABEL_X = LEFT - 17f

    fun center(month: Int, day: Int) = Offset(LEFT + COLUMN * (month - HALF), TOP + ROW * (day - HALF))

    /** 판 단위 지점이 가리키는 날짜. 칸 밖이거나 없는 날짜면 null. */
    fun dayAt(point: Offset, year: Int): LocalDate? {
        val month = floor((point.x - LEFT) / COLUMN).toInt() + 1
        val day = floor((point.y - TOP) / ROW).toInt() + 1
        if (month !in 1..MONTHS || day < 1) return null
        return day.takeIf { it <= YearMonth.of(year, month).lengthOfMonth() }?.let { LocalDate.of(year, month, it) }
    }
}

/** 판 바탕: 밝은 자작나무 + 가는 세로결 + 가장자리 밝은 테. */
private fun DrawScope.drawBoardBase(unit: Float) {
    val corner = CornerRadius(BOARD_CORNER * unit)
    drawRoundRect(BoardWood, cornerRadius = corner)
    val random = Random(GRAIN_SEED)
    repeat(GRAIN_LINES) {
        val x = random.nextFloat() * size.width
        val sway = random.nextFloat() * GRAIN_SWAY * unit
        val path = Path().apply {
            moveTo(x, 0f)
            cubicTo(x + sway, size.height * GRAIN_BEND_1, x - sway, size.height * GRAIN_BEND_2, x, size.height)
        }
        val alpha = GRAIN_ALPHA_MIN + random.nextFloat() * GRAIN_ALPHA_RANGE
        val width = (GRAIN_WIDTH_MIN + random.nextFloat() * GRAIN_WIDTH_RANGE) * unit
        drawPath(path, BoardGrain.copy(alpha = alpha), style = Stroke(width = width))
    }
    val inset = EDGE_WIDTH * unit / 2
    drawRoundRect(
        BoardEdgeLight,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = corner,
        style = Stroke(width = EDGE_WIDTH * unit),
    )
}

/** 판에 새긴 글자: 아래쪽에 밝은 턱을 먼저 그리고 그 위에 어두운 글자를 얹는다. */
private fun DrawScope.drawLabels(textMeasurer: TextMeasurer, unit: Float) {
    val locale = Locale.getDefault()
    val monthStyle = TextStyle(color = Engraving, fontSize = MONTH_LABEL_SP.sp, fontWeight = FontWeight.Bold)
    val dayStyle = monthStyle.copy(fontSize = DAY_LABEL_SP.sp)
    // 기기 언어의 짧은 월 이름: 영어 Jan…Dec, 한국어 1월…12월
    Month.entries.forEachIndexed { index, month ->
        val x = YearBoardGrid.center(index + 1, 1).x * unit
        val label = month.getDisplayName(DateTextStyle.SHORT, locale)
        engrave(textMeasurer, label, monthStyle, Offset(x, YearBoardGrid.MONTH_LABEL_Y * unit), unit)
    }
    for (day in 1..YearBoardGrid.DAYS) {
        val y = YearBoardGrid.center(1, day).y * unit
        engrave(textMeasurer, day.toString(), dayStyle, Offset(YearBoardGrid.DAY_LABEL_X * unit, y), unit)
    }
}

/** [center] 를 글자 가운데로 새긴다. */
private fun DrawScope.engrave(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle,
    center: Offset,
    unit: Float,
) {
    val light = textMeasurer.measure(text, style.copy(color = EngravingLight))
    val topLeft = Offset(center.x - light.size.width / 2f, center.y - light.size.height / 2f)
    drawText(light, topLeft = topLeft + Offset(ENGRAVE_SHIFT_X, ENGRAVE_SHIFT_Y) * unit)
    drawText(textMeasurer.measure(text, style), topLeft = topLeft)
}

private fun DrawScope.drawDays(
    year: Int,
    beadDays: BeadDays,
    today: LocalDate,
    pegs: List<PegSprite>,
    unit: Float,
) {
    // 막대 그림자가 아래 칸으로 드리우므로 위 → 아래, 왼쪽 → 오른쪽 순서로 그린다
    for (day in 1..YearBoardGrid.DAYS) {
        for (month in 1..YearBoardGrid.MONTHS) {
            if (day > YearMonth.of(year, month).lengthOfMonth()) continue
            val date = LocalDate.of(year, month, day)
            val center = YearBoardGrid.center(month, day) * unit
            when {
                date in beadDays -> {
                    val peg = pegs[(month * YearBoardGrid.DAYS + day) % pegs.size]
                    drawImage(peg.image, topLeft = center - peg.anchor)
                }
                date.isAfter(today) -> drawCircle(
                    FutureRing,
                    radius = HOLE_RADIUS * unit,
                    center = center,
                    style = Stroke(width = FUTURE_STROKE * unit),
                )
                else -> drawHole(center, unit)
            }
        }
    }
}

/** 지나간 빈 날의 홈: 아래쪽 밝은 턱 → 안벽 → 왼쪽 위 그늘. */
private fun DrawScope.drawHole(center: Offset, unit: Float) {
    val radius = HOLE_RADIUS * unit
    drawOval(
        HoleLip,
        topLeft = center + Offset(-radius - LIP_LEFT * unit, -radius + LIP_TOP * unit),
        size = Size(radius * 2 + (LIP_LEFT + LIP_RIGHT) * unit, radius * 2 + (LIP_BOTTOM - LIP_TOP) * unit),
    )
    drawCircle(HoleWall, radius, center)
    drawOval(
        HoleShade,
        topLeft = center - Offset(radius, radius),
        size = Size(radius * (1 + SHADE_REACH), radius * (1 + SHADE_REACH)),
    )
}

private const val BOARD_CORNER = 18f
private val BOARD_CORNER_DP = 18.dp
private val BOARD_ELEVATION = 6.dp
private const val EDGE_WIDTH = 2f
private const val GRAIN_SEED = 3
private const val GRAIN_LINES = 90
private const val GRAIN_SWAY = 6f
private const val GRAIN_BEND_1 = 0.35f
private const val GRAIN_BEND_2 = 0.7f
private const val GRAIN_ALPHA_MIN = 0.03f
private const val GRAIN_ALPHA_RANGE = 0.07f
private const val GRAIN_WIDTH_MIN = 0.3f
private const val GRAIN_WIDTH_RANGE = 1.2f
private const val MONTH_LABEL_SP = 8.5f
private const val DAY_LABEL_SP = 9f
private const val ENGRAVE_SHIFT_X = 0.3f
private const val ENGRAVE_SHIFT_Y = 0.4f
private const val HOLE_RADIUS = 3.5f
private const val FUTURE_STROKE = 0.55f
private const val LIP_LEFT = 0.2f
private const val LIP_RIGHT = 0.5f
private const val LIP_TOP = 0.4f
private const val LIP_BOTTOM = 1.0f
private const val SHADE_REACH = 0.6f
private const val SELECTION_HALF_W = 12f
private const val SELECTION_HALF_H = 10.5f
private const val SELECTION_CORNER = 6f

private val BoardWood = Color(0xFFECDDC7)
private val BoardGrain = Color(0xFFA98A66)
private val BoardEdgeLight = Color(0xCCFAF2E6)
private val Engraving = Color(0xFF967A5C)
private val EngravingLight = Color(0xC8FFF8EE)
private val HoleLip = Color(0xE6FFFAF0)
private val HoleWall = Color(0xFF8C6E50)
private val HoleShade = Color(0xFF604832)
private val FutureRing = Color(0xFFBEA280)
private val SelectionFill = Color(0x3D8B6A50)

@Preview(widthDp = 360)
@Composable
private fun YearBoardPreview() {
    val today = LocalDate.of(2026, 12, 3)
    val beads = BeadDays((0 until 300 step 2).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }.toSet())
    YearBoard(
        year = 2026,
        beadDays = beads,
        today = today,
        selectedDay = today,
        onSelectDay = {},
        modifier = Modifier.padding(16.dp),
    )
}
