package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 떨어지는 올리브 잎 한 장. 자리·흔들림·뒤집힘은 0~1 비율이다. */
internal class OliveLeaf(val x: Float, val start: Float, val phase: Float, val size: Float)

internal fun oliveLeaves(seed: Int): List<OliveLeaf> {
    val random = Random(seed)
    return List(LEAF_COUNT) { index ->
        OliveLeaf(
            x = random.nextFloat(),
            // 한꺼번에 쏟아지지 않게 떨어지는 때를 고르게 나눈다
            start = (index + random.nextFloat()) / LEAF_COUNT,
            phase = random.nextFloat(),
            size = SIZE_MIN + random.nextFloat() * SIZE_SPREAD,
        )
    }
}

/** [progress] 는 한 바퀴(0~1). 올리브 잎은 앞이 짙은 초록, 뒤가 은빛이라 뒤집힐 때마다 색이 바뀐다. */
internal fun DrawScope.drawLeaves(leaves: List<OliveLeaf>, progress: Float) {
    val length = LeafLength.toPx()
    val blade = leafPath(length)
    leaves.forEach { leaf ->
        val t = (progress + leaf.start) % 1f
        val turn = (t * TURNS + leaf.phase) * 2f * PI.toFloat()
        val at = Offset(leaf.x * size.width + sin(turn) * SWAY.toPx(), t * (size.height + length * 2) - length)
        val facing = cos(turn * FLIP)
        val alpha = (minOf(t, 1f - t) / FADE).coerceAtMost(1f)
        rotate(degrees = LEAN + sin(turn) * TILT, pivot = at) {
            scale(scaleX = leaf.size, scaleY = leaf.size * abs(facing).coerceAtLeast(THIN), pivot = at) {
                drawLeaf(blade, at, length, front = facing > 0f, alpha = alpha)
            }
        }
    }
}

private fun DrawScope.drawLeaf(blade: Path, at: Offset, length: Float, front: Boolean, alpha: Float) {
    val placed = Path().apply { addPath(blade, at) }
    drawPath(placed, if (front) LeafFront else LeafBack, alpha = alpha)
    drawLine(
        color = if (front) LeafBack else LeafFront,
        start = at - Offset(length / 2, 0f),
        end = at + Offset(length / 2, 0f),
        strokeWidth = VEIN.toPx(),
        alpha = alpha * VEIN_ALPHA,
    )
}

/** 가늘고 긴 잎: 가운데보다 조금 끝쪽이 넓다. 가운데가 원점이다. */
internal fun leafPath(length: Float) = Path().apply {
    val half = length / 2
    val wide = length * LEAF_WIDTH
    moveTo(-half, 0f)
    cubicTo(half * STEM_BEND, -wide, half * TIP_BEND, -wide, half, 0f)
    cubicTo(half * TIP_BEND, wide, half * STEM_BEND, wide, -half, 0f)
    close()
}

private val LeafLength = 15.dp
private val SWAY = 16.dp
private val VEIN = 0.6.dp
private val LeafFront = Color(0xFF5F7152)
private val LeafBack = Color(0xFFB4BFA6)
private const val LEAF_COUNT = 9
private const val LEAF_WIDTH = 0.17f
private const val STEM_BEND = -0.3f
private const val TIP_BEND = 0.5f
private const val SIZE_MIN = 0.7f
private const val SIZE_SPREAD = 0.5f
private const val TURNS = 1.5f
private const val FLIP = 1.6f
private const val LEAN = 24f
private const val TILT = 38f
private const val THIN = 0.18f
private const val FADE = 0.12f
private const val VEIN_ALPHA = 0.6f
