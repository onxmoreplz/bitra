package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** [image] 를 가로세로 비율대로 [width] 폭으로 그린다. */
internal fun DrawScope.drawArt(
    image: ImageBitmap,
    topLeft: Offset,
    width: Float,
    tone: SliceTone = SliceTone(),
) = drawImage(
    image = image,
    dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
    dstSize = IntSize(width.roundToInt(), (width * image.height / image.width).roundToInt()),
    alpha = tone.alpha,
    colorFilter = tone.filter,
    filterQuality = FilterQuality.Medium,
)

/**
 * 폭과 높이를 늘여 쓰는 그림 (벽감, 책의 그림자). 단위는 그림의 dp 다.
 * [part] 는 그림에서 쓸 자리이고, 그 네 변에서 [keep] 의 값만큼은 늘이지 않고 가운데만 늘이고 줄인다.
 */
@Immutable
internal class SlicedArt(val width: Float, val part: Rect, val keep: Rect)

/** 그림에 입히는 빛과 짙기. */
@Immutable
internal class SliceTone(val alpha: Float = 1f, val filter: ColorFilter? = null)

/** [art] 를 [place] 에 맞춰 그린다. 늘이지 않는 자리는 그림의 1dp 를 [unit] px 로 그린다. */
internal fun DrawScope.drawSliced(
    image: ImageBitmap,
    art: SlicedArt,
    place: Rect,
    unit: Float,
    tone: SliceTone = SliceTone(),
) {
    val density = image.width / art.width
    val (part, keep) = art.part to art.keep
    val fromX = cuts(part.left * density, part.right * density, keep.left * density, keep.right * density)
    val fromY = cuts(part.top * density, part.bottom * density, keep.top * density, keep.bottom * density)
    val toX = cuts(place.left, place.right, keep.left * unit, keep.right * unit)
    val toY = cuts(place.top, place.bottom, keep.top * unit, keep.bottom * unit)
    for (row in 0 until BANDS) {
        for (column in 0 until BANDS) {
            val from = IntSize(fromX[column + 1] - fromX[column], fromY[row + 1] - fromY[row])
            val to = IntSize(toX[column + 1] - toX[column], toY[row + 1] - toY[row])
            // 늘이지 않는 자리만으로 꽉 차면 가운데 토막은 비어 있다
            if (minOf(from.width, from.height, minOf(to.width, to.height)) > 0) {
                drawImage(
                    image = image,
                    srcOffset = IntOffset(fromX[column], fromY[row]),
                    srcSize = from,
                    dstOffset = IntOffset(toX[column], toY[row]),
                    dstSize = to,
                    alpha = tone.alpha,
                    colorFilter = tone.filter,
                    filterQuality = FilterQuality.Medium,
                )
            }
        }
    }
}

/** 세 토막으로 나누는 네 자리. 이웃한 토막이 같은 픽셀에서 만나야 이음매가 비치지 않는다. */
private fun cuts(start: Float, end: Float, first: Float, last: Float): IntArray =
    intArrayOf(start.roundToInt(), (start + first).roundToInt(), (end - last).roundToInt(), end.roundToInt())

private const val BANDS = 3
