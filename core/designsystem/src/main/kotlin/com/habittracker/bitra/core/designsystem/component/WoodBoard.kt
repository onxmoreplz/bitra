package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 3D 로 렌더링한 나무판 그림의 치수 (그림 단위, `scripts/record/render_record_boards.py`). 연간 기록판과 달력이 같이 쓴다.
 * 판 상자는 폭 [width] 이고, 둘레에 그림자 여백([side]·[top]·[below])이 있다.
 * 위 [capTop]·아래 [capBottom] 은 모서리·받침 선반이라 크기를 지키고, 그 사이만 세로 결을 따라 늘이거나 줄인다.
 */
@Immutable
class WoodBoard(
    val width: Float,
    val side: Float,
    val top: Float,
    val below: Float,
    val capBottom: Float,
) {
    val capTop: Float get() = CAP_TOP
}

private const val CAP_TOP = 40f

/** [board] 의 [image] 를 지금 크기에 맞춰 그린다. 그림자는 상자 밖으로 넘쳐 그린다. */
fun DrawScope.drawWoodBoard(board: WoodBoard, image: ImageBitmap) {
    val unit = size.width / board.width
    val pixel = image.width / (board.width + board.side * 2)
    val left = (-board.side * unit).roundToInt()
    val width = ((board.width + board.side * 2) * unit).roundToInt()
    val topEnd = (board.capTop * unit).roundToInt()
    val bottomStart = (size.height - board.capBottom * unit).roundToInt()
    val sourceTop = ((board.top + board.capTop) * pixel).roundToInt()
    val sourceBottom = image.height - ((board.below + board.capBottom) * pixel).roundToInt()
    fun band(from: Int, to: Int, top: Int, bottom: Int) = drawImage(
        image = image,
        srcOffset = IntOffset(0, from),
        srcSize = IntSize(image.width, to - from),
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(width, bottom - top),
        filterQuality = FilterQuality.Medium,
    )
    band(from = 0, to = sourceTop, top = (-board.top * unit).roundToInt(), bottom = topEnd)
    band(from = sourceTop, to = sourceBottom, top = topEnd, bottom = bottomStart)
    band(
        from = sourceBottom,
        to = image.height,
        top = bottomStart,
        bottom = (size.height + board.below * unit).roundToInt(),
    )
}

/** [image] 를 [center] 에 가운데를 맞춰 [target] 크기로 그린다. */
fun DrawScope.drawCentered(image: ImageBitmap, center: Offset, target: Size) = drawImage(
    image = image,
    dstOffset = IntOffset(
        (center.x - target.width / 2f).roundToInt(),
        (center.y - target.height / 2f).roundToInt(),
    ),
    dstSize = IntSize(target.width.roundToInt(), target.height.roundToInt()),
    filterQuality = FilterQuality.High,
)

/** 고른 날의 바탕: 옅은 그림자색으로 영역만 잡는다. [area] 를 주지 않으면 그리는 자리 전체다. */
fun DrawScope.drawPickedArea(corner: Float, area: Rect = Rect(Offset.Zero, size)) =
    drawRoundRect(PickedShade, area.topLeft, area.size, CornerRadius(corner))

private val PickedShade = Color(0x33301A0A)
