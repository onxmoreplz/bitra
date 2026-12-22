package com.habittracker.bitra.feature.diary

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 고른 날에 찍힌 도장: 노트 표지와 같은 갈색 잉크. 가장자리에 잉크가 조금 더 고인다. */
internal fun DrawScope.drawInkStamp() {
    drawCircle(BitraWalnut.copy(alpha = STAMP_ALPHA), radius = MarkRadius.toPx())
    val edge = StampEdge.toPx()
    drawCircle(StampPool, radius = MarkRadius.toPx() - edge / 2, style = Stroke(edge))
}

/** 오늘에 연필로 두른 동그라미: 손으로 그려 조금 찌그러지고, 끝이 시작을 지나 겹친다. */
internal fun DrawScope.drawPencilRing() {
    val base = MarkRadius.toPx()
    val path = Path()
    for (step in 0..RING_STEPS) {
        val turn = step.toFloat() / RING_STEPS
        val angle = RING_START + turn * RING_TURNS * 2 * PI.toFloat()
        val wobble = 1f + RING_WOBBLE * sin(angle * 2 + 1f) - RING_CLOSE * turn
        val point = Offset(center.x + cos(angle) * base * wobble, center.y + sin(angle) * base * wobble * RING_SQUASH)
        if (step == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    drawPath(path, Graphite, style = Stroke(width = PencilWidth.toPx(), cap = StrokeCap.Round))
}

private val MarkRadius = 16.dp
private val StampEdge = 1.4.dp
private val StampPool = Color(0x2E3A1F10)
private val PencilWidth = 1.1.dp
private val Graphite = Color(0xB3444140)
private const val STAMP_ALPHA = 0.94f
private const val RING_STEPS = 72
private const val RING_TURNS = 1.09f
private const val RING_START = -2.2f
private const val RING_WOBBLE = 0.035f
private const val RING_CLOSE = 0.07f
private const val RING_SQUASH = 0.96f
