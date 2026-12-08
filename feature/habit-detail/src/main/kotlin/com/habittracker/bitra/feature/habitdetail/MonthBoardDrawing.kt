package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// 월 달력의 판과 구슬을 그린다. 판은 무광, 구슬은 둥글게: 짧고 옅은 그림자만 쓴다.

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

/**
 * 담은 날: 판에 판 홈 위에 구슬이 얹혀 있다. 왼쪽 위에서 빛을 받는 구슬(밝은 점 → 본색 → 어두운 가장자리)과 오른쪽 아래의 짧은 그림자.
 * 구슬 색은 날짜마다 다르다. 고른 날은 진한 테.
 */
internal fun DrawScope.drawBeadInHole(tone: Int, selected: Boolean) {
    drawEngraved()
    val bead = size.minDimension / 2 * BEAD_SHARE
    val c = center - Offset(0f, BEAD_LIFT.toPx())
    val colors = BeadTones[tone % BeadTones.size]
    val shadowAt = c + Offset(SHADOW_X.toPx(), SHADOW_Y.toPx())
    drawCircle(color = ShadowInk.copy(alpha = SHADOW_ALPHA), radius = bead, center = shadowAt)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(colors.light, colors.base, colors.dark),
            center = c - Offset(bead * LIGHT_SHIFT_X, bead * LIGHT_SHIFT_Y),
            radius = bead * LIGHT_REACH,
        ),
        radius = bead,
        center = c,
    )
    if (selected) {
        val ring = size.minDimension / 2 - 1.dp.toPx()
        drawCircle(color = SelectedLine, radius = ring, style = Stroke(width = SELECT_BORDER.toPx()))
    }
}

private class BeadTone(val light: Color, val base: Color, val dark: Color)

private val BeadTones = listOf(
    BeadTone(Color(0xFFFFFFFF), Color(0xFFF1EEE9), Color(0xFFCFC8BE)),
    BeadTone(Color(0xFFF8E6CB), Color(0xFFE6C69E), Color(0xFFBA946A)),
    BeadTone(Color(0xFFEBB090), Color(0xFFCC7A5E), Color(0xFF9C503A)),
    BeadTone(Color(0xFFEFD2A2), Color(0xFFD2A878), Color(0xFFA37C4E)),
    BeadTone(Color(0xFFE9E6E1), Color(0xFFC8C3BC), Color(0xFF9A938A)),
)

/** 지났는데 담지 않은 날: 조각이 빠진 자리로 판을 살짝 판 홈. 위쪽 안쪽에 그늘, 아래쪽에 옅은 빛만 있다. */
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

/** 오늘 표시: 아직 담지 않은 오늘만 홈 위에 진한 테를 두른다. */
internal fun DrawScope.drawTodayMark() {
    val r = size.minDimension / 2
    drawCircle(
        color = BoardInk.copy(alpha = TODAY_ALPHA),
        radius = r - 1.dp.toPx(),
        style = Stroke(width = TODAY_RING.toPx()),
    )
}

internal const val BOARD_CORNER_PX = 6
private const val SHADOW_ALPHA = 0.26f
private const val BEAD_SHARE = 0.86f
private const val LIGHT_SHIFT_X = 0.35f
private const val LIGHT_SHIFT_Y = 0.4f
private const val LIGHT_REACH = 1.7f
private val BEAD_LIFT = 1.dp
private val SHADOW_X = 1.5f.dp
private val SHADOW_Y = 2.5f.dp
private const val TODAY_ALPHA = 0.75f
private val ENGRAVE_RIM = 2.dp
private val EngraveFill = Color(0xFF2A1C10).copy(alpha = 0.05f)
private val EngraveShade = Color(0xFF2A1C10).copy(alpha = 0.16f)
private val EngraveLight = Color.White.copy(alpha = 0.28f)
private val SELECT_BORDER = 2.dp
private val TODAY_RING = 1.5f.dp
internal val BoardInk = Color(0xFF3E2C1E)
internal val ShadowInk = Color(0xFF2A1C10)
private val EdgeLine = Color(0xFF2A1C10).copy(alpha = 0.18f)
private val BoardLightTop = Color.White.copy(alpha = 0.1f)
private val BoardShadeBottom = Color(0xFF2A1C10).copy(alpha = 0.09f)
private val BoardHighlight = Color.White.copy(alpha = 0.3f)
private val SelectedLine = Color(0xFF5B4330)
