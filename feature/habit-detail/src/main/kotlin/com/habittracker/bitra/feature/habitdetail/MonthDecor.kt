package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.atan2

/**
 * 선반 위 소품: 왼쪽에 화분(필레아), 그 옆에 끈 달린 황동 판, 오른쪽에 연필. 좌표는 시안 그림(너비 916px) 위의 점을
 * 화면 너비에 맞춰 줄여 쓴다. 선반 윗면의 앞쪽 가까이에 놓인다. 장식이라 눌러도 아무 일이 없고 읽어 주지도 않는다.
 */
@Composable
internal fun MonthDecor(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val ledgeTop = size.height - (LEDGE_TOP_HEIGHT + LEDGE_FRONT_HEIGHT).toPx()
        val standY = ledgeTop + LEDGE_TOP_HEIGHT.toPx() * STAND_SHARE
        val space = MockSpace(scale = size.width / MOCK_WIDTH, standY = standY)
        drawPencil(space)
        drawBrassDisc(space)
        drawPilea(space)
    }
}

/** 시안 그림의 점을 이 화면의 점으로 바꾼다. 화분 바닥이 선 높이([MOCK_STAND_Y])를 [standY] 에 맞춘다. */
internal class MockSpace(val scale: Float, private val standY: Float) {
    fun at(point: Offset): Offset = Offset(point.x * scale, standY + (point.y - MOCK_STAND_Y) * scale)

    fun len(value: Float): Float = value * scale
}

private fun DrawScope.drawPencil(space: MockSpace) {
    val start = space.at(PencilStart)
    val end = space.at(PencilEnd)
    val length = (end - start).getDistance()
    val angle = (atan2(end.y - start.y, end.x - start.x) * DEGREES_PER_RADIAN).toFloat()
    val half = space.len(PENCIL_THICKNESS) / 2
    val tipFrom = length - space.len(PENCIL_TIP)
    rotate(degrees = angle, pivot = start) {
        drawRoundRect(
            color = ShadowInk.copy(alpha = PENCIL_SHADOW_ALPHA),
            topLeft = Offset(start.x, start.y - half + half * PENCIL_SHADOW_DROP),
            size = Size(tipFrom + half, half * 2),
            cornerRadius = CornerRadius(half),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(PencilLight, PencilDark),
                startY = start.y - half,
                endY = start.y + half,
            ),
            topLeft = Offset(start.x, start.y - half),
            size = Size(tipFrom + half, half * 2),
            cornerRadius = CornerRadius(half),
        )
        val tip = Path().apply {
            moveTo(start.x + tipFrom, start.y - half)
            lineTo(start.x + length, start.y)
            lineTo(start.x + tipFrom, start.y + half)
            close()
        }
        drawPath(path = tip, color = PencilTip)
        drawCircle(
            color = Graphite,
            radius = half * LEAD_SHARE,
            center = Offset(start.x + length - half * LEAD_SHARE, start.y),
        )
    }
}

/** 끈이 달린 황동 판: 화분에서 늘어진 가죽 끈이 매듭을 지어 판에 이어진다. */
private fun DrawScope.drawBrassDisc(space: MockSpace) {
    val center = space.at(DiscCenter)
    val rx = space.len(DISC_RX)
    val ry = space.len(DISC_RY)
    val string = Path().apply {
        moveTo(space.at(StringStart).x, space.at(StringStart).y)
        cubicTo(
            space.at(StringBend1).x, space.at(StringBend1).y,
            space.at(StringBend2).x, space.at(StringBend2).y,
            space.at(StringKnot).x, space.at(StringKnot).y,
        )
        cubicTo(
            space.at(LoopTop1).x, space.at(LoopTop1).y,
            space.at(LoopTop2).x, space.at(LoopTop2).y,
            center.x, center.y,
        )
    }
    drawPath(path = string, color = Leather, style = Stroke(width = space.len(STRING_WIDTH), cap = StrokeCap.Round))
    drawCircle(color = LeatherKnot, radius = space.len(KNOT_RADIUS), center = space.at(StringKnot))
    drawOval(
        color = BrassEdge,
        topLeft = Offset(center.x - rx, center.y - ry + space.len(DISC_THICKNESS)),
        size = Size(rx * 2, ry * 2),
    )
    drawOval(
        brush = Brush.linearGradient(
            colors = listOf(DiscLight, DiscDark),
            start = Offset(center.x - rx, center.y - ry),
            end = Offset(center.x + rx, center.y + ry),
        ),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2, ry * 2),
    )
}

private const val MOCK_WIDTH = 916f
private const val MOCK_STAND_Y = 1135f
private const val STAND_SHARE = 0.8f
private const val DEGREES_PER_RADIAN = 180.0 / PI
private const val PENCIL_THICKNESS = 15f
private const val PENCIL_TIP = 60f
private const val PENCIL_SHADOW_ALPHA = 0.22f
private const val PENCIL_SHADOW_DROP = 1.7f
private const val LEAD_SHARE = 0.4f
private const val DISC_RX = 36f
private const val DISC_RY = 10f
private const val DISC_THICKNESS = 3f
private const val STRING_WIDTH = 2.6f
private const val KNOT_RADIUS = 5f
private val PencilStart = Offset(477f, 1112f)
private val PencilEnd = Offset(757f, 1133f)
private val DiscCenter = Offset(389f, 1129f)
private val StringStart = Offset(262f, 1087f)
private val StringBend1 = Offset(285f, 1096f)
private val StringBend2 = Offset(298f, 1104f)
private val StringKnot = Offset(307f, 1111f)
private val LoopTop1 = Offset(330f, 1098f)
private val LoopTop2 = Offset(378f, 1100f)
private val PencilLight = Color(0xFFEBCDA4)
private val PencilDark = Color(0xFFC99E6C)
private val PencilTip = Color(0xFFD9B084)
private val Graphite = Color(0xFF3B342D)
private val Leather = Color(0xFFB59468)
private val LeatherKnot = Color(0xFF7A5A38)
private val BrassEdge = Color(0xFF8A6428)
private val DiscLight = Color(0xFFE2C376)
private val DiscDark = Color(0xFFB08A3C)
