package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// 월 달력의 판과 칩을 그린다 (2026-12-14 시안 "월별 조회", 담백하게 덜어낸 판).
// 칩은 매트한 원판 하나와 위쪽의 작은 나무 못, 그리고 칩 아래 부드러운 그림자(Modifier.shadow)뿐이다.

/** 칩 재질: 구슬을 담은 날은 호두색, 그 밖의 날은 단풍나무색. 못은 칩보다 한 단계 밝은 나무색이다. */
internal enum class ChipTone(
    val top: Color,
    val bottom: Color,
    val edge: Color,
    val peg: Color,
    val pegShade: Color,
) {
    Walnut(top = WalnutTop, bottom = WalnutBottom, edge = WalnutEdge, peg = WalnutPeg, pegShade = WalnutPegShade),
    Maple(top = MapleTop, bottom = MapleBottom, edge = MapleEdge, peg = MaplePeg, pegShade = MaplePegShade),
}

/** 판 위쪽은 빛을 받아 밝고 아래쪽은 살짝 그늘진다. */
internal fun DrawScope.drawBoardShade() {
    drawRect(brush = Brush.verticalGradient(listOf(BoardLightTop, Color.Transparent, BoardShadeBottom)))
}

/** 칩 원판: 왼쪽 위가 조금 밝은 매트한 면에 가는 가장자리 선. 칸 가운데에 그린다. */
internal fun DrawScope.drawChipDisc(tone: ChipTone) {
    val radius = size.minDimension / 2
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(tone.top, tone.bottom),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius),
        ),
        radius = radius,
    )
    val edge = EDGE_WIDTH.toPx()
    drawCircle(color = tone.edge, radius = radius - edge / 2, style = Stroke(width = edge))
}

/** 칩 위쪽에 박힌 나무 못. 칩 가장자리 안쪽으로 조금 들어가 보이게 칩 위에 얹는다. */
internal fun DrawScope.drawChipPeg(tone: ChipTone) {
    val width = PEG_WIDTH.toPx()
    val left = center.x - width / 2
    val top = center.y - size.minDimension / 2 - PEG_RISE.toPx()
    val shadow = PEG_SHADOW_SHIFT.toPx()
    drawRoundRect(
        color = PegShadow,
        topLeft = Offset(left + shadow, top + shadow),
        size = Size(width, PEG_HEIGHT.toPx()),
        cornerRadius = CornerRadius(width / 2),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(tone.peg, tone.pegShade), startX = left, endX = left + width),
        topLeft = Offset(left, top),
        size = Size(width, PEG_HEIGHT.toPx()),
        cornerRadius = CornerRadius(width / 2),
    )
}

/** 오늘 표시: 숫자 바로 아래의 작은 점. 칩 색에 맞춰 [color] 로 찍는다. */
internal fun DrawScope.drawTodayDot(color: Color) {
    val radius = size.minDimension / 2
    drawCircle(color = color, radius = DOT_RADIUS.toPx(), center = Offset(center.x, center.y + radius * DOT_DROP))
}

/** 지금 보는 날: 칩 바깥에 가는 겹테 두 줄 (안쪽이 진하고 바깥쪽은 옅다). 칩 위는 건드리지 않는다. */
internal fun DrawScope.drawSelectedRings() {
    val radius = size.minDimension / 2
    drawCircle(
        color = SelectInk,
        radius = radius + INNER_RING_GAP.toPx(),
        style = Stroke(width = INNER_RING_WIDTH.toPx()),
    )
    drawCircle(
        color = SelectInk.copy(alpha = OUTER_RING_ALPHA),
        radius = radius + OUTER_RING_GAP.toPx(),
        style = Stroke(width = OUTER_RING_WIDTH.toPx()),
    )
}

private const val DOT_DROP = 0.58f
private const val OUTER_RING_ALPHA = 0.55f
private val EDGE_WIDTH = 0.8f.dp
private val PEG_WIDTH = 6.dp
private val PEG_HEIGHT = 14.dp
private val PEG_RISE = 10.5f.dp
private val PEG_SHADOW_SHIFT = 0.8f.dp
private val DOT_RADIUS = 1.6f.dp
private val INNER_RING_GAP = 2.6f.dp
private val INNER_RING_WIDTH = 1.5f.dp
private val OUTER_RING_GAP = 5.6f.dp
private val OUTER_RING_WIDTH = 1.dp
internal val ShadowInk = Color(0xFF2A1C10)
private val WalnutTop = Color(0xFF875E45)
private val WalnutBottom = Color(0xFF72492F)
private val WalnutEdge = Color(0xFF5A3822)
private val WalnutPeg = Color(0xFFC4A57E)
private val WalnutPegShade = Color(0xFFA98A62)
private val MapleTop = Color(0xFFF6EAD3)
private val MapleBottom = Color(0xFFEBD8B8)
private val MapleEdge = Color(0xFFD3BC96)
private val MaplePeg = Color(0xFFDCC49C)
private val MaplePegShade = Color(0xFFC3A87C)
private val PegShadow = Color(0xFF2A1C10).copy(alpha = 0.22f)
private val SelectInk = Color(0xFF7A4E33)
private val BoardLightTop = Color.White.copy(alpha = 0.08f)
private val BoardShadeBottom = Color(0xFF2A1C10).copy(alpha = 0.08f)
