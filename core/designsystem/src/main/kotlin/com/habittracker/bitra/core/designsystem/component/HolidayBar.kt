package com.habittracker.bitra.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** 한 주 안에서 연휴 막대가 걸치는 칸: [first] 부터 [last] 까지. 앞뒤 주(달)로 이어지면 그쪽 끝을 둥글리지 않는다. */
data class HolidayBar(
    val first: Int,
    val last: Int,
    val fromEarlier: Boolean = false,
    val intoLater: Boolean = false,
)

/**
 * 이어진 연휴의 타일들에 걸치는 붉은 흙 막대 하나 (2026-12-23 사용자 요청). 긴 막대 그림에서 필요한 길이만큼 뜨고,
 * 양 끝이 다 둥글면 왼쪽 끝과 오른쪽 끝을 떠 와 가운데에서 잇는다.
 * [firstCell] 은 막대가 시작하는 칸의 가운데, [cell] 은 칸 폭(px), [unit] 은 달력 그림 단위 1의 px.
 */
fun DrawScope.drawHolidayBar(
    art: CalendarDayArt,
    bar: HolidayBar,
    firstCell: Offset,
    cell: Float,
    unit: Float,
) {
    val lastX = firstCell.x + cell * (bar.last - bar.first)
    // 타일의 양 끝에 맞추고, 이어지는 쪽은 칸 끝까지 내보낸다. 둥근 끝에는 그림자 여백까지 함께 그린다
    val left = firstCell.x - if (bar.fromEarlier) cell / 2 else (HALF_TILE + CAP_ROOM) * unit
    val right = lastX + if (bar.intoLater) cell / 2 else (HALF_TILE + CAP_ROOM) * unit
    val top = firstCell.y + (BAR_DOWN - BAR_ART_HEIGHT / 2) * unit
    val length = (right - left) / unit
    val capped = BAR_START - CAP_ROOM
    when {
        bar.fromEarlier && bar.intoLater ->
            drawBarPart(art, (BAR_ART_WIDTH - length) / 2, Offset(left, top), right, unit)
        bar.fromEarlier -> drawBarPart(art, BAR_ART_WIDTH - capped - length, Offset(left, top), right, unit)
        bar.intoLater -> drawBarPart(art, capped, Offset(left, top), right, unit)
        else -> {
            val middle = (left + right) / 2
            drawBarPart(art, capped, Offset(left, top), middle, unit)
            drawBarPart(art, BAR_ART_WIDTH - capped - length / 2, Offset(middle, top), right, unit)
        }
    }
}

/** 막대 그림의 [source](단위) 부터 떠서 [from] 에서 가로 [to] 까지 그린다. */
private fun DrawScope.drawBarPart(art: CalendarDayArt, source: Float, from: Offset, to: Float, unit: Float) {
    val scale = art.marks.bar.width / BAR_ART_WIDTH
    // 두 조각이 만나는 자리에 틈이 없게 끝자리도 같은 방식으로 반올림한다
    val start = from.x.roundToInt()
    val width = to.roundToInt() - start
    drawImage(
        image = art.marks.bar,
        srcOffset = IntOffset((source * scale).roundToInt(), 0),
        srcSize = IntSize((width / unit * scale).roundToInt(), art.marks.bar.height),
        dstOffset = IntOffset(start, from.y.roundToInt()),
        dstSize = IntSize(width, (BAR_ART_HEIGHT * unit).roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

// 막대 그림의 치수 (render_ceramic_calendar.py 의 BAR_ART_W 등과 같은 값)
private const val BAR_ART_WIDTH = 340f
private const val BAR_ART_HEIGHT = 14f
private const val BAR_START = 6f

/** 둥근 끝 바깥의 그림자 자리. */
private const val CAP_ROOM = 3f

/** 타일 폭의 절반과, 칸 가운데에서 막대까지. 숫자 아래 빈 자리에 걸친다. */
private const val HALF_TILE = 19f
private const val BAR_DOWN = 15.3f
