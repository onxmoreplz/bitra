package com.habittracker.bitra.core.designsystem.component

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
