package com.habittracker.bitra.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** [image] 를 [center] 에 가운데를 맞춰 [target] 크기로 그린다. */
fun DrawScope.drawCentered(
    image: ImageBitmap,
    center: Offset,
    target: Size,
    colorFilter: ColorFilter? = null,
) = drawImage(
    image = image,
    dstOffset = IntOffset(
        (center.x - target.width / 2f).roundToInt(),
        (center.y - target.height / 2f).roundToInt(),
    ),
    dstSize = IntSize(target.width.roundToInt(), target.height.roundToInt()),
    colorFilter = colorFilter,
    filterQuality = FilterQuality.High,
)
