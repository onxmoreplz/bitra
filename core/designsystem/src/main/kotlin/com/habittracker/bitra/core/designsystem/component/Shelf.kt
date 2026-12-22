package com.habittracker.bitra.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** 벽 선반 판자의 치수. 메인·안내·보관함 화면이 같은 값을 쓴다. */
val PlankFace = 12.dp
val PlankFront = 8.dp
val PlankHeight = PlankFace + PlankFront

/**
 * 3D 로 렌더링한 선반 한 장(`scripts/main/render_props.py`)을 판자 폭 [width] 에 맞춰 그린다 (2026-12-22).
 * 그림은 판자 폭이 [nativeWidth] 일 때의 크기이고, 양옆 [margin] 과 아래쪽에는 벽에 지는 그림자가 들어 있다.
 * 양 끝(마구리·모따기)은 크기를 지키고 가운데만 결을 따라 늘이거나 줄여, 화면 폭이 달라도 끝이 찌그러지지 않는다.
 * [topLeft] 는 판자 상자(그림자 제외)의 왼쪽 위다.
 */
fun DrawScope.drawPlankImage(
    image: ImageBitmap,
    nativeWidth: Dp,
    margin: Dp,
    width: Float,
    topLeft: Offset = Offset.Zero,
) {
    val unit = (nativeWidth + margin * 2).toPx() / image.width
    val end = image.width / PLANK_SLICES
    val endWidth = (end * unit).roundToInt()
    val height = (image.height * unit).roundToInt()
    val left = (topLeft.x - margin.toPx()).roundToInt()
    val right = (topLeft.x + width + margin.toPx()).roundToInt()
    val top = topLeft.y.roundToInt()
    fun slice(from: Int, count: Int, x: Int, shown: Int) = drawImage(
        image = image,
        srcOffset = IntOffset(from, 0),
        srcSize = IntSize(count, image.height),
        dstOffset = IntOffset(x, top),
        dstSize = IntSize(shown, height),
        filterQuality = FilterQuality.Medium,
    )
    slice(from = end, count = image.width - end * 2, x = left + endWidth, shown = right - left - endWidth * 2)
    slice(from = 0, count = end, x = left, shown = endWidth)
    slice(from = image.width - end, count = end, x = right - endWidth, shown = endWidth)
}

/** 판자 그림을 가로로 나누는 수: 양 끝 한 칸씩은 그대로, 나머지는 늘인다. */
private const val PLANK_SLICES = 4
