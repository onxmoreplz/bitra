package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * 오늘 구슬을 담은 병의 표시: 병목에 끈을 두르고 잎 그림이 든 종이 이름표를 걸어 둔다 (2026-12-10 시안).
 * 병 칸([size]) 폭을 단위로 삼아 크기·위치를 정하므로 칸 크기에 상관없이 같은 모양이다.
 */
internal fun DrawScope.drawJarTag() {
    val unit = size.width
    val neck = Offset(size.width / 2f, size.height * NECK_Y)
    drawTwine(neck, unit)
    val hole = Offset(neck.x + unit * TAG_X, neck.y + unit * TAG_Y)
    drawLine(
        color = Twine,
        start = Offset(neck.x + unit * KNOT_X, neck.y + unit * TWINE_RY),
        end = hole,
        strokeWidth = unit * TWINE_STROKE,
        cap = StrokeCap.Round,
    )
    withTransform({ rotate(TAG_TILT, pivot = hole) }) { drawTagBody(hole, unit) }
}

private fun DrawScope.drawTwine(neck: Offset, unit: Float) {
    val halfWidth = unit * TWINE_HALF_WIDTH
    val radiusY = unit * TWINE_RY
    val stroke = Stroke(width = unit * TWINE_STROKE, cap = StrokeCap.Round)
    repeat(TWINE_TURNS) { turn ->
        val y = neck.y + turn * unit * TWINE_GAP
        drawOval(Twine, Offset(neck.x - halfWidth, y - radiusY), Size(halfWidth * 2f, radiusY * 2f), style = stroke)
    }
}

private fun DrawScope.drawTagBody(hole: Offset, unit: Float) {
    val width = unit * TAG_WIDTH
    val height = unit * TAG_HEIGHT
    val topLeft = Offset(hole.x - width / 2f, hole.y - height * HOLE_FROM_TOP)
    val corner = CornerRadius(unit * TAG_CORNER)
    drawRoundRect(Kraft, topLeft, Size(width, height), corner)
    drawRoundRect(KraftEdge, topLeft, Size(width, height), corner, style = Stroke(width = unit * TWINE_STROKE))
    drawCircle(KraftEdge, radius = unit * HOLE_RADIUS, center = hole, style = Stroke(width = unit * TWINE_STROKE))
    drawSprig(Offset(hole.x, topLeft.y + height * SPRIG_Y), unit * SPRIG_SIZE)
}

/** 이름표에 그린 작은 잎 한 줄기: 줄기 하나와 양쪽 잎. */
private fun DrawScope.drawSprig(center: Offset, size: Float) {
    drawLine(
        color = LeafInk,
        start = Offset(center.x, center.y + size),
        end = Offset(center.x, center.y - size),
        strokeWidth = size * STEM_WIDTH,
        cap = StrokeCap.Round,
    )
    listOf(-1f, 1f).forEach { side ->
        val leaf = Path().apply {
            moveTo(center.x, center.y + size * LEAF_BASE)
            quadraticBezierTo(center.x + side * size * LEAF_BULGE, center.y, center.x, center.y - size * LEAF_TIP)
            quadraticBezierTo(
                center.x + side * size * LEAF_WAIST,
                center.y + size * LEAF_BASE,
                center.x,
                center.y + size * LEAF_BASE,
            )
        }
        drawPath(leaf, LeafInk)
    }
}

private val Twine = Color(0xFFB39A78)
private val Kraft = Color(0xFFEBDDC4)
private val KraftEdge = Color(0xFFC9B48F)
private val LeafInk = Color(0xFFB08F66)
private const val NECK_Y = 0.13f
private const val TWINE_HALF_WIDTH = 0.14f
private const val TWINE_RY = 0.028f
private const val TWINE_GAP = 0.02f
private const val TWINE_TURNS = 2
private const val TWINE_STROKE = 0.011f
private const val KNOT_X = 0.10f
private const val TAG_X = 0.27f
private const val TAG_Y = 0.20f
private const val TAG_TILT = 14f
private const val TAG_WIDTH = 0.17f
private const val TAG_HEIGHT = 0.25f
private const val TAG_CORNER = 0.02f
private const val HOLE_FROM_TOP = 0.12f
private const val HOLE_RADIUS = 0.012f
private const val SPRIG_Y = 0.58f
private const val SPRIG_SIZE = 0.05f
private const val STEM_WIDTH = 0.12f
private const val LEAF_BASE = 0.3f
private const val LEAF_BULGE = 0.9f
private const val LEAF_WAIST = 0.35f
private const val LEAF_TIP = 0.6f
