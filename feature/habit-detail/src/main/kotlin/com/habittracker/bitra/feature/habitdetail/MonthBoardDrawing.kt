package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// 월 달력의 판·못·조각을 그린다. 사진처럼 납작하고 무광으로: 광택·비네트 없이 짧고 옅은 그림자와 얇은 단면만 쓴다.

/** 판 가장자리: 바깥에 가는 어두운 선 하나. */
internal fun DrawScope.drawBoardEdge() {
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
internal fun DrawScope.drawPeg(faded: Boolean) {
    val w = PEG_W.toPx()
    val h = PEG_H.toPx()
    val topLeft = Offset(center.x - w / 2, PEG_TOP.toPx())
    val radius = CornerRadius(h / 2)
    val alpha = if (faded) FADED_ALPHA else 1f
    drawRoundRect(
        color = ShadowInk.copy(alpha = PEG_SHADOW_ALPHA * alpha),
        topLeft = topLeft + Offset(1.dp.toPx(), 1.5f.dp.toPx()),
        size = Size(w, h),
        cornerRadius = radius,
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(PegLight, PegDark), startY = topLeft.y, endY = topLeft.y + h),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = radius,
        alpha = alpha,
    )
}

/**
 * 담은 날의 조각: 납작한 크림 원판. 오른쪽 아래로 얇은 나무 단면(두께)과 짧고 옅은 그림자.
 * 윗면은 나뭇결 사진 위에 크림색을 덮어 밝고 결이 살짝만 비친다. 고른 날은 진한 테.
 */
internal fun DrawScope.drawToken(wood: Brush, selected: Boolean) {
    val r = size.minDimension / 2
    val depth = Offset(THICKNESS.toPx(), THICKNESS.toPx())
    val shadowShift = Offset(SHADOW_OFFSET.toPx(), SHADOW_OFFSET.toPx())
    drawCircle(color = ShadowInk.copy(alpha = SHADOW_ALPHA), radius = r, center = center + depth + shadowShift)
    drawCircle(color = TokenEdge, radius = r, center = center + depth)
    drawCircle(brush = wood, radius = r)
    drawCircle(color = TokenCream, radius = r)
    if (selected) {
        drawCircle(color = SelectedLine, radius = r - 1.dp.toPx(), style = Stroke(width = SELECT_BORDER.toPx()))
    }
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
private const val FADED_ALPHA = 0.35f
private const val PEG_SHADOW_ALPHA = 0.25f
private const val SHADOW_ALPHA = 0.16f
private const val TODAY_ALPHA = 0.75f
private val PEG_W = 12.dp
private val PEG_H = 6.dp
private val PEG_TOP = 1.dp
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
private val TokenCream = Color(0xFFF5EBDA).copy(alpha = 0.72f)
private val TokenEdge = Color(0xFFC7A57A)
private val PressedFill = Color(0xFF2A1C10).copy(alpha = 0.035f)
private val PressedShade = Color(0xFF2A1C10).copy(alpha = 0.10f)
private val PressedLight = Color.White.copy(alpha = 0.14f)
private val SelectedLine = Color(0xFF5B4330)
