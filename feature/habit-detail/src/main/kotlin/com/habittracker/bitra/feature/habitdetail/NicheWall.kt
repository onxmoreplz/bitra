package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.component.RoomLight
import kotlin.math.roundToInt

/** 벽을 위에서부터 셋으로 나눈 자리. 가운데만 벽감의 높이에 맞춰 늘이고 줄인다. */
internal enum class NicheSlice { CROWN, BAND, FOOT }

/** 낮과 밤의 벽. 밤 그림은 어두워질 때만 읽는다. */
@Immutable
internal class NicheScenery(val kind: NicheKind, val day: List<NichePlate>, val night: List<NichePlate>)

@Composable
internal fun rememberNicheScenery(kind: NicheKind, light: RoomLight): NicheScenery {
    val dark by remember(light) { derivedStateOf { light.darkness > 0f } }
    val day = platesOf(kind, kind.day)
    val night = if (dark) platesOf(kind, kind.night) else emptyList()
    return remember(kind, day, night) { NicheScenery(kind, day, night) }
}

@Composable
private fun platesOf(kind: NicheKind, pictures: NichePictures): List<NichePlate> {
    val wall = ImageBitmap.imageResource(pictures.wall)
    val niche = ImageBitmap.imageResource(pictures.niche)
    return remember(wall, niche) { listOf(NichePlate(wall, kind.wallBounds), NichePlate(niche, kind.nicheBounds)) }
}

/**
 * 벽의 한 조각. 위쪽은 아래 끝에, 아래쪽은 위 끝에 맞추고 모자라면 그림의 맨 끝 줄을 늘인다.
 * 밤에는 해가 지고 벽감의 숨은 등만 켜진 그림이 서서히 겹쳐 나타난다.
 */
internal fun Modifier.nicheWall(scenery: NicheScenery, slice: NicheSlice, light: RoomLight): Modifier = drawBehind {
    val darkness = light.darkness
    if (darkness < 1f) scenery.day.forEach { drawSlice(it, scenery.kind, slice, SliceTone(light.filter())) }
    if (darkness > 0f) scenery.night.forEach { drawSlice(it, scenery.kind, slice, SliceTone(alpha = darkness)) }
}

/** 병 그림자. 이 상자의 아래 끝이 돌 앞 모서리다. */
internal fun Modifier.nicheJarShadow(image: ImageBitmap, kind: NicheKind): Modifier = drawBehind {
    val unit = size.width / kind.width
    val bounds = Rect(kind.opening.left, 0f, kind.opening.right, NicheArt.SHADOW_HEIGHT)
    val rows = 0f..NicheArt.SHADOW_HEIGHT
    drawRows(NichePlate(image, bounds), rows, size.height - NicheArt.SHADOW_HEIGHT * unit..size.height, SliceTone())
}

/** 그림에 입히는 빛. */
private class SliceTone(val filter: ColorFilter? = null, val alpha: Float = 1f)

private fun DrawScope.drawSlice(plate: NichePlate, kind: NicheKind, slice: NicheSlice, tone: SliceTone) {
    val unit = size.width / kind.width
    val crown = kind.above + NicheArt.CROWN
    val foot = kind.stone - NicheArt.FOOT
    val end = kind.stone + kind.below
    when (slice) {
        NicheSlice.CROWN -> {
            val top = size.height - crown * unit
            if (top > 0f && plate.bounds.top == 0f) {
                drawRows(plate, 0f..NicheArt.STRETCH_ROWS, 0f..top + 1f, tone)
            }
            drawRows(plate, 0f..crown, top..size.height, tone)
        }
        NicheSlice.BAND -> drawRows(plate, crown..foot, 0f..size.height, tone)
        NicheSlice.FOOT -> {
            val bottom = (end - foot) * unit
            if (bottom < size.height && plate.bounds.bottom == end) {
                drawRows(plate, end - NicheArt.STRETCH_ROWS..end, bottom - 1f..size.height, tone)
            }
            drawRows(plate, foot..end, 0f..bottom, tone)
        }
    }
}

/** 그림의 [rows] 줄(그림 dp)을 [onto] 높이(px)에 맞춰 그린다. 그림이 담지 않은 줄은 건너뛴다. */
private fun DrawScope.drawRows(
    plate: NichePlate,
    rows: ClosedFloatingPointRange<Float>,
    onto: ClosedFloatingPointRange<Float>,
    tone: SliceTone,
) {
    val area = plate.bounds
    val from = maxOf(rows.start, area.top)
    val to = minOf(rows.endInclusive, area.bottom)
    if (from >= to) return
    val stretch = (onto.endInclusive - onto.start) / (rows.endInclusive - rows.start)
    fun row(y: Float) = ((y - area.top) * plate.image.height / area.height).roundToInt()
    fun place(y: Float) = (onto.start + (y - rows.start) * stretch).roundToInt()
    val unit = size.width / plate.artWidth()
    val left = (area.left * unit).roundToInt()
    drawImage(
        image = plate.image,
        srcOffset = IntOffset(0, row(from)),
        srcSize = IntSize(plate.image.width, row(to) - row(from)),
        dstOffset = IntOffset(left, place(from)),
        dstSize = IntSize((area.right * unit).roundToInt() - left, place(to) - place(from)),
        alpha = tone.alpha,
        colorFilter = tone.filter,
        filterQuality = FilterQuality.Medium,
    )
}

/** 벽감이 그림 한가운데에 있어, 그림이 담은 자리의 양옆을 더하면 그림 전체의 폭이다. */
private fun NichePlate.artWidth(): Float = bounds.left + bounds.right
