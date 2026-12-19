package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 담지 않은 날의 납작한 칩 (2026-12-18 시안): 못이 없고 두께가 거의 없는 크림색 원판 위에 점선 고리가 한 줄 돈다.
 * 담은 날의 도톰한 호두색 칩([drawChipDisc])과 한눈에 구분된다.
 */
internal fun DrawScope.drawFlatChip(tone: ChipTone) {
    val radius = size.minDimension / 2
    drawCircle(color = tone.side, radius = radius, center = Offset(center.x, center.y + FLAT_THICKNESS.toPx()))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(tone.top, tone.bottom),
            center = Offset(center.x - radius * FLAT_LIGHT, center.y - radius * FLAT_LIGHT),
            radius = radius * FLAT_REACH,
        ),
        radius = radius,
    )
    drawCircle(
        color = tone.edge,
        radius = radius - FLAT_RIM.toPx() / 2,
        style = Stroke(width = FLAT_RIM.toPx()),
    )
    val dash = FLAT_DASH.toPx()
    drawCircle(
        color = tone.grain.copy(alpha = FLAT_RING_ALPHA),
        radius = radius * FLAT_RING_AT,
        style = Stroke(
            width = FLAT_RING_WIDTH.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * FLAT_GAP_RATIO)),
        ),
    )
    drawCircle(
        color = Color.White.copy(alpha = FLAT_HIGHLIGHT),
        radius = radius - FLAT_RIM.toPx() * 1.5f,
        style = Stroke(width = FLAT_RIM.toPx() / 2),
    )
}

private const val FLAT_LIGHT = 0.35f
private const val FLAT_REACH = 1.6f
private const val FLAT_RING_AT = 0.78f
private const val FLAT_RING_ALPHA = 0.55f
private const val FLAT_GAP_RATIO = 0.8f
private const val FLAT_HIGHLIGHT = 0.5f
private val FLAT_THICKNESS = 0.4f.dp
private val FLAT_RIM = 1.dp
private val FLAT_RING_WIDTH = 1.dp
private val FLAT_DASH = 3.dp
