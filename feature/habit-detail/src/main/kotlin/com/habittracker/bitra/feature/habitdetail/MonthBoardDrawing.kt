package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

// 월 달력의 판·못·조각을 그린다. 사진처럼 납작하고 무광으로: 광택·비네트 없이 짧고 옅은 그림자와 얇은 단면만 쓴다.

/** 판 가장자리: 위에서 비추는 빛(위는 밝고 아래는 어둡게)과 윗변의 밝은 선, 바깥에 가는 어두운 선. */
internal fun DrawScope.drawBoardEdge() {
    drawRect(brush = Brush.verticalGradient(listOf(BoardLightTop, Color.Transparent, BoardShadeBottom)))
    drawLine(
        color = BoardHighlight,
        start = Offset(BOARD_CORNER_PX.dp.toPx(), 1.dp.toPx()),
        end = Offset(size.width - BOARD_CORNER_PX.dp.toPx(), 1.dp.toPx()),
        strokeWidth = 1.dp.toPx(),
    )
    val stroke = 1.dp.toPx()
    drawRoundRect(
        color = EdgeLine,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = size.copy(width = size.width - stroke, height = size.height - stroke),
        cornerRadius = CornerRadius(BOARD_CORNER_PX.dp.toPx()),
        style = Stroke(width = stroke),
    )
}

/** 못: 판보다 한 톤 어두운 짧은 나무 막대. 오른쪽 아래로 옅은 그림자, 위는 살짝 밝다. */
internal fun DrawScope.drawPeg() {
    val w = PEG_W.toPx()
    val h = PEG_H.toPx()
    val topLeft = Offset(center.x - w / 2, PEG_TOP.toPx())
    val radius = CornerRadius(h / 2)
    // 못이 박힌 구멍: 막대보다 조금 넓은 어두운 홈이 막대 뒤에 보인다
    val rim = HOLE_RIM.toPx()
    drawRoundRect(
        color = ShadowInk.copy(alpha = HOLE_ALPHA),
        topLeft = topLeft - Offset(rim, rim),
        size = Size(w + 2 * rim, h + 2 * rim),
        cornerRadius = CornerRadius(h / 2 + rim),
    )
    drawRoundRect(
        color = ShadowInk.copy(alpha = PEG_SHADOW_ALPHA),
        topLeft = topLeft + Offset(1.dp.toPx(), 1.5f.dp.toPx()),
        size = Size(w, h),
        cornerRadius = radius,
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(PegLight, PegDark), startY = topLeft.y, endY = topLeft.y + h),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = radius,
    )
}

/**
 * 담은 날의 조각: 납작한 크림 원판. 오른쪽 아래로 얇은 나무 단면(두께)과 짧고 옅은 그림자.
 * 윗면은 나뭇결 사진 위에 크림색을 덮어 밝고 결이 살짝만 비친다. 고른 날은 진한 테.
 */
internal fun DrawScope.drawToken(wood: ImageBitmap, grainSeed: Int, selected: Boolean) {
    val r = size.minDimension / 2
    val depth = Offset(THICKNESS.toPx(), THICKNESS.toPx())
    val shadowShift = Offset(SHADOW_OFFSET.toPx(), SHADOW_OFFSET.toPx())
    drawCircle(color = ShadowInk.copy(alpha = SHADOW_ALPHA), radius = r, center = center + depth + shadowShift)
    drawCircle(color = TokenEdge, radius = r, center = center + depth)
    // 조각마다 나뭇결 사진의 다른 자리를 오려 쓴다 (모든 조각이 같은 무늬면 찍어낸 것처럼 보인다)
    val face = Path().apply { addOval(Rect(center, r)) }
    val src = (size.minDimension * GRAIN_SCALE).toInt().coerceAtMost(wood.width)
    val ox = (grainSeed * GRAIN_STEP_X) % (wood.width - src).coerceAtLeast(1)
    val oy = (grainSeed * GRAIN_STEP_Y) % (wood.height - src).coerceAtLeast(1)
    clipPath(face) {
        drawImage(
            image = wood,
            srcOffset = IntOffset(ox, oy),
            srcSize = IntSize(src, src),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
        )
        drawRect(color = TokenCream)
        val corner = Offset(size.width, size.height)
        drawRect(brush = Brush.linearGradient(listOf(TokenLight, Color.Transparent), end = corner))
    }
    if (selected) {
        drawCircle(color = SelectedLine, radius = r - 1.dp.toPx(), style = Stroke(width = SELECT_BORDER.toPx()))
    }
}

/** 아직 오지 않은 날: 판을 살짝 판 홈. 위쪽 안쪽에 그늘, 아래쪽에 옅은 빛만 있어 조각이 놓일 자리처럼 보인다. */
internal fun DrawScope.drawEngraved() {
    val r = size.minDimension / 2
    val rim = ENGRAVE_RIM.toPx()
    drawCircle(color = EngraveFill, radius = r)
    drawCircle(
        brush = Brush.verticalGradient(listOf(EngraveShade, Color.Transparent, EngraveLight)),
        radius = r - rim / 2,
        style = Stroke(width = rim),
    )
}

/** 담지 않은 지난 날: 판과 비슷한 색으로 눌린 조각. 위쪽 안쪽에 얇은 그늘, 아래쪽에 얇은 빛. 오늘은 진한 테. */
internal fun DrawScope.drawPressed(isToday: Boolean) {
    val r = size.minDimension / 2
    val line = 1.dp.toPx()
    drawCircle(color = PressedFill, radius = r)
    drawCircle(
        brush = Brush.verticalGradient(listOf(PressedShade, Color.Transparent, PressedLight)),
        radius = r - line / 2,
        style = Stroke(width = line),
    )
    if (isToday) {
        drawCircle(
            color = BoardInk.copy(alpha = TODAY_ALPHA),
            radius = r - line,
            style = Stroke(width = TODAY_RING.toPx()),
        )
    }
}

internal const val BOARD_CORNER_PX = 6
private const val HOLE_ALPHA = 0.3f
private const val GRAIN_SCALE = 1.1f
private const val GRAIN_STEP_X = 53
private const val GRAIN_STEP_Y = 97
private const val PEG_SHADOW_ALPHA = 0.25f
private const val SHADOW_ALPHA = 0.16f
private const val TODAY_ALPHA = 0.75f
private val PEG_W = 12.dp
private val PEG_H = 6.dp
private val PEG_TOP = 2.dp
private val HOLE_RIM = 1.5f.dp
private val ENGRAVE_RIM = 2.dp
private val EngraveFill = Color(0xFF2A1C10).copy(alpha = 0.05f)
private val EngraveShade = Color(0xFF2A1C10).copy(alpha = 0.16f)
private val EngraveLight = Color.White.copy(alpha = 0.28f)
private val THICKNESS = 1.5f.dp
private val SHADOW_OFFSET = 2.dp
private val SELECT_BORDER = 2.dp
private val TODAY_RING = 1.5f.dp
internal val BoardInk = Color(0xFF3E2C1E)
internal val TokenInk = Color(0xFF2B2118)
internal val ShadowInk = Color(0xFF2A1C10)
private val EdgeLine = Color(0xFF2A1C10).copy(alpha = 0.18f)
private val PegLight = Color(0xFFB48B5C)
private val PegDark = Color(0xFF8F6740)
private val TokenCream = Color(0xFFF5EBDA).copy(alpha = 0.42f)
private val TokenLight = Color.White.copy(alpha = 0.2f)
private val BoardLightTop = Color.White.copy(alpha = 0.1f)
private val BoardShadeBottom = Color(0xFF2A1C10).copy(alpha = 0.09f)
private val BoardHighlight = Color.White.copy(alpha = 0.3f)
private val TokenEdge = Color(0xFFC7A57A)
private val PressedFill = Color(0xFF2A1C10).copy(alpha = 0.035f)
private val PressedShade = Color(0xFF2A1C10).copy(alpha = 0.10f)
private val PressedLight = Color.White.copy(alpha = 0.14f)
private val SelectedLine = Color(0xFF5B4330)
