package com.habittracker.bitra.feature.habitdetail

import androidx.annotation.DrawableRes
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

/*
 * 월·연 기록 화면의 나무판 (2026-12-22). 그림은 모두 `scripts/record/render_record_boards.py` 가 3D 로 만들어 렌더링한다:
 * 판과 그 위의 소품이 같은 왼쪽 위 빛을 받는다.
 */

/**
 * 판 그림의 치수 (그림 단위). 판 상자는 폭 [width] 이고, 둘레에 그림자 여백([side]·[top]·[below])이 있다.
 * 위 [capTop]·아래 [capBottom] 은 모서리·받침 선반이라 크기를 지키고, 그 사이만 세로 결을 따라 늘이거나 줄인다.
 */
internal enum class RecordBoard(
    @DrawableRes val image: Int,
    val width: Float,
    val side: Float,
    val top: Float,
    val below: Float,
    val capBottom: Float,
) {
    /** 월 보기: 아래에 받침 선반(윗면 30 + 앞면 15)이 달린 판. 선반은 판 상자보다 양옆으로 23 씩 넓다. */
    Month(R.drawable.month_board, width = 345f, side = 40f, top = 10f, below = 40f, capBottom = 85f),

    /** 연 보기: 모서리가 둥근 판. */
    Year(R.drawable.record_board, width = 360f, side = 20f, top = 14f, below = 40f, capBottom = 60f),
    ;

    val capTop: Float get() = CAP_TOP
}

private const val CAP_TOP = 40f

/** [board] 의 [image] 를 지금 크기에 맞춰 그린다. 그림자는 상자 밖으로 넘쳐 그린다. */
internal fun DrawScope.drawRecordBoard(board: RecordBoard, image: ImageBitmap) {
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
internal fun DrawScope.drawCentered(image: ImageBitmap, center: Offset, target: Size) = drawImage(
    image = image,
    dstOffset = IntOffset(
        (center.x - target.width / 2f).roundToInt(),
        (center.y - target.height / 2f).roundToInt(),
    ),
    dstSize = IntSize(target.width.roundToInt(), target.height.roundToInt()),
    filterQuality = FilterQuality.High,
)

/** 고른 날의 바탕: 옅은 그림자색으로 영역만 잡는다. [area] 를 주지 않으면 그리는 자리 전체다. */
internal fun DrawScope.drawPickedArea(corner: Float, area: Rect = Rect(Offset.Zero, size)) =
    drawRoundRect(PickedShade, area.topLeft, area.size, CornerRadius(corner))

private val PickedShade = Color(0x33301A0A)
