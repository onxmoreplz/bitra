package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/*
 * 월·연 기록 화면이 함께 쓰는 나무판 (2026-12-22). 그림은 모두 `scripts/record/render_record_boards.py` 가
 * 3D 로 만들어 렌더링한다: 판·칩·홈·구슬·파인 자리가 같은 왼쪽 위 빛을 받는다.
 */

@Composable
internal fun rememberRecordBoard(): ImageBitmap = ImageBitmap.imageResource(R.drawable.record_board)

/**
 * 세로 결 오크 판을 지금 크기에 맞춰 그린다. 위아래 [CAP] 은 모서리·모따기라 크기를 지키고, 가운데만 결을 따라
 * 세로로 늘이거나 줄인다 (월 보기는 주 수에 따라, 연 보기는 더 길게). 그림자는 상자 밖으로 넘쳐 그린다.
 */
internal fun DrawScope.drawRecordBoard(board: ImageBitmap) {
    val unit = size.width / ART_WIDTH
    val pixel = board.width / (ART_WIDTH + SIDE * 2)
    val left = (-SIDE * unit).roundToInt()
    val width = ((ART_WIDTH + SIDE * 2) * unit).roundToInt()
    val topEnd = (CAP * unit).roundToInt()
    val bottomStart = (size.height - CAP * unit).roundToInt()
    val sourceTop = ((TOP + CAP) * pixel).roundToInt()
    val sourceBottom = board.height - ((BELOW + CAP) * pixel).roundToInt()
    fun band(from: Int, to: Int, top: Int, bottom: Int) = drawImage(
        image = board,
        srcOffset = IntOffset(0, from),
        srcSize = IntSize(board.width, to - from),
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(width, bottom - top),
        filterQuality = FilterQuality.Medium,
    )
    band(from = 0, to = sourceTop, top = (-TOP * unit).roundToInt(), bottom = topEnd)
    band(from = sourceTop, to = sourceBottom, top = topEnd, bottom = bottomStart)
    band(from = sourceBottom, to = board.height, top = bottomStart, bottom = (size.height + BELOW * unit).roundToInt())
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

// 판 그림의 치수: 판 360×600, 둘레 그림자 여백은 양옆 20 · 위 14 · 아래 40
private const val ART_WIDTH = 360f
private const val SIDE = 20f
private const val TOP = 14f
private const val BELOW = 40f
private const val CAP = 60f
