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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.floor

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
 * 담은 날엔 너도밤나무 막대가 꽂히고, 지나간 날은 모두 오목한 홈이고, 앞으로 올 날은 작은 점만 찍는다.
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
        val wood = ImageBitmap.imageResource(R.drawable.year_ash_board)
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
            drawBoardBase(wood, unit)
            drawLabels(textMeasurer, unit)
            drawGroupLines(unit)
            drawBrand(textMeasurer, unit)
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
    private const val BOTTOM = 28f
    private const val HALF = 0.5f
    const val MONTHS = 12
    const val DAYS = 31
    const val HEIGHT = TOP + ROW * DAYS + BOTTOM
    const val LINE_LEFT = 22f
    const val LINE_RIGHT = 10f
    const val BRAND_OFFSET = 13f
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

private val BOARD_CORNER_DP = 24.dp
private val BOARD_ELEVATION = 12.dp
private const val SELECTION_HALF_W = 12f
private const val SELECTION_HALF_H = 10.5f
private const val SELECTION_CORNER = 6f
private val SelectionFill = Color(0x2E8B6A50)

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
