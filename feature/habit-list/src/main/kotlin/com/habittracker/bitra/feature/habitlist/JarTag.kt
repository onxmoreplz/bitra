package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 오늘 구슬을 담은 병의 표시: 병목에 지푸라기(황마) 끈을 두르고 체크 표시가 든 종이 이름표를 건다 (2026-12-10 시안).
 * 이름표는 윗모서리를 비스듬히 자른 크래프트지에 구멍이 하나 있고, 끈은 꼬인 결이 보인다.
 * 병 칸([size]) 폭을 단위로 삼아 크기·위치를 정하므로 칸 크기에 상관없이 같은 모양이다.
 */
internal fun DrawScope.drawJarTag() {
    val unit = size.width
    val neck = Offset(size.width / 2f, size.height * NECK_Y)
    val halfWidth = unit * TWINE_HALF_WIDTH
    val radiusY = unit * TWINE_RY
    repeat(TWINE_TURNS) { turn ->
        val center = Offset(neck.x, neck.y + turn * unit * TWINE_GAP)
        drawJute(ellipsePoints(center, halfWidth, radiusY), unit * TWINE_STROKE)
    }
    val knot = Offset(neck.x + unit * KNOT_X, neck.y + unit * TWINE_RY)
    val hole = Offset(neck.x + unit * TAG_X, neck.y + unit * TAG_Y)
    // 매듭에서 이름표 구멍으로 내려가는 끈. 살짝 처지게 휘어 있다
    val hang = bezierPoints(knot, Offset(knot.x + unit * HANG_BEND, knot.y + unit * HANG_SAG), hole)
    drawJute(hang, unit * TWINE_STROKE)
    drawJute(listOf(knot, Offset(knot.x + unit * KNOT_TAIL_X, knot.y + unit * KNOT_TAIL_Y)), unit * TWINE_STROKE)
    withTransform({ rotate(TAG_TILT, pivot = hole) }) {
        drawTagBody(hole, unit)
        drawJute(listOf(hole, Offset(hole.x - unit * LOOP_X, hole.y - unit * LOOP_Y)), unit * TWINE_STROKE)
    }
}

/** 꼬인 끈 한 가닥: 바탕색 위에 비스듬한 결을 번갈아 얹는다. */
private fun DrawScope.drawJute(points: List<Offset>, width: Float) {
    val stroke = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(pathOf(points), JuteBase, style = stroke)
    for (i in 1 until points.size) {
        val dir = points[i] - points[i - 1]
        val length = dir.getDistance()
        if (length == 0f) continue
        val tangent = Offset(dir.x / length, dir.y / length)
        val normal = Offset(-tangent.y, tangent.x)
        val half = width * TWIST_REACH
        val slant = tangent * (width * TWIST_SLANT)
        val color = if (i % 2 == 0) JuteDark else JuteLight
        drawLine(
            color = color,
            start = points[i] - normal * half - slant,
            end = points[i] + normal * half + slant,
            strokeWidth = width * TWIST_WIDTH,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawTagBody(hole: Offset, unit: Float) {
    val width = unit * TAG_WIDTH
    val height = unit * TAG_HEIGHT
    val left = hole.x - width / 2f
    val top = hole.y - height * HOLE_FROM_TOP
    val cut = width * TAG_CUT
    val body = Path().apply {
        moveTo(left + cut, top)
        lineTo(left + width - cut, top)
        lineTo(left + width, top + cut)
        lineTo(left + width, top + height)
        lineTo(left, top + height)
        lineTo(left, top + cut)
        close()
    }
    withTransform({ translate(left = unit * SHADOW_SHIFT, top = unit * SHADOW_SHIFT) }) { drawPath(body, TagShadow) }
    drawPath(body, Kraft)
    val random = Random(SPECKLE_SEED)
    repeat(SPECKLES) {
        val at = Offset(left + random.nextFloat() * width, top + random.nextFloat() * height)
        drawCircle(Speckle, radius = unit * SPECKLE_RADIUS * (SPECKLE_MIN + random.nextFloat()), center = at)
    }
    drawPath(body, KraftEdge, style = Stroke(width = unit * EDGE_WIDTH, join = StrokeJoin.Round))
    drawCircle(Color.White, radius = unit * HOLE_RADIUS, center = hole)
    drawCircle(KraftEdge, radius = unit * HOLE_RADIUS, center = hole, style = Stroke(width = unit * EDGE_WIDTH))
    drawCheck(Offset(hole.x, top + height * CHECK_Y), unit * CHECK_SIZE)
}

/** 이름표에 그린 체크 표시: 오늘 이 습관을 했다는 뜻이다. */
private fun DrawScope.drawCheck(center: Offset, size: Float) {
    val check = Path().apply {
        moveTo(center.x - size * CHECK_LEFT, center.y + size * CHECK_LEFT_Y)
        lineTo(center.x - size * CHECK_BEND, center.y + size * CHECK_BEND_Y)
        lineTo(center.x + size * CHECK_RIGHT, center.y - size * CHECK_RIGHT_Y)
    }
    val stroke = Stroke(width = size * CHECK_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(check, CheckInk, style = stroke)
}

private fun ellipsePoints(center: Offset, rx: Float, ry: Float): List<Offset> =
    (0..ELLIPSE_STEPS).map {
        val angle = it * 2f * PI.toFloat() / ELLIPSE_STEPS
        Offset(center.x + rx * cos(angle), center.y + ry * sin(angle))
    }

private fun bezierPoints(from: Offset, control: Offset, to: Offset): List<Offset> =
    (0..CURVE_STEPS).map {
        val t = it / CURVE_STEPS.toFloat()
        val u = 1f - t
        Offset(
            u * u * from.x + 2f * u * t * control.x + t * t * to.x,
            u * u * from.y + 2f * u * t * control.y + t * t * to.y,
        )
    }

private fun pathOf(points: List<Offset>): Path = Path().apply {
    points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
}

private val JuteBase = Color(0xFFC9A66B)
private val JuteDark = Color(0xFF8E6B3A)
private val JuteLight = Color(0xFFE6CB93)
private val Kraft = Color(0xFFE9E0CE)
private val KraftEdge = Color(0xFFBBAA88)
private val Speckle = Color(0x338E6F49)
private val TagShadow = Color(0x26000000)
private val CheckInk = Color(0xFF8E6F49)
private const val NECK_Y = 0.13f
private const val TWINE_HALF_WIDTH = 0.14f
private const val TWINE_RY = 0.028f
private const val TWINE_GAP = 0.02f
private const val TWINE_TURNS = 2
private const val TWINE_STROKE = 0.016f
private const val TWIST_REACH = 0.5f
private const val TWIST_SLANT = 0.45f
private const val TWIST_WIDTH = 0.28f
private const val ELLIPSE_STEPS = 56
private const val CURVE_STEPS = 12
private const val KNOT_X = 0.10f
private const val KNOT_TAIL_X = 0.03f
private const val KNOT_TAIL_Y = 0.035f
private const val HANG_BEND = 0.14f
private const val HANG_SAG = 0.01f
private const val LOOP_X = 0.02f
private const val LOOP_Y = 0.045f
private const val TAG_X = 0.27f
private const val TAG_Y = 0.20f
private const val TAG_TILT = 14f
private const val TAG_WIDTH = 0.17f
private const val TAG_HEIGHT = 0.25f
private const val TAG_CUT = 0.28f
private const val SHADOW_SHIFT = 0.006f
private const val EDGE_WIDTH = 0.006f
private const val SPECKLES = 36
private const val SPECKLE_SEED = 7
private const val SPECKLE_MIN = 0.5f
private const val SPECKLE_RADIUS = 0.0035f
private const val HOLE_FROM_TOP = 0.15f
private const val HOLE_RADIUS = 0.013f
private const val CHECK_Y = 0.62f
private const val CHECK_SIZE = 0.05f
private const val CHECK_WIDTH = 0.34f
private const val CHECK_LEFT = 0.9f
private const val CHECK_LEFT_Y = 0.05f
private const val CHECK_BEND = 0.3f
private const val CHECK_BEND_Y = 0.65f
private const val CHECK_RIGHT = 0.95f
private const val CHECK_RIGHT_Y = 0.7f
