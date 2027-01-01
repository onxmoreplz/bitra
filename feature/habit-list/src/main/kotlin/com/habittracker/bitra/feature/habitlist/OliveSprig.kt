package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.DayNight
import kotlin.math.PI
import kotlin.math.atan2

/**
 * 다음 단계까지 온 만큼을 보이는 올리브 가지 (2027-01-01 사용자 요청, 밋밋하던 실을 바꿈). 왼쪽부터 잎이 하나씩 초록으로 차고,
 * 다 차면 가지 끝의 열매가 익는다. 창이 열릴 때 처음부터 지금까지 천천히 찬다.
 */
@Composable
internal fun OliveSprig(progress: Float, modifier: Modifier = Modifier) {
    val filled = remember { Animatable(0f) }
    LaunchedEffect(progress) { filled.animateTo(progress, tween(FILL_MILLIS, easing = FastOutSlowInEasing)) }
    val rest = Waiting.now
    val leaf = Grown.now
    val fruit = Ripe.now
    Canvas(modifier = modifier.size(SprigWidth, SprigHeight)) { drawSprig(filled.value, rest, leaf, fruit) }
}

private fun DrawScope.drawSprig(progress: Float, rest: Color, leaf: Color, fruit: Color) {
    drawStem(1f, rest)
    drawStem(progress, leaf)
    val length = LeafSide.toPx()
    val blade = leafPath(length)
    repeat(LEAVES) { index ->
        val side = if (index % 2 == 0) -1f else 1f
        val at = (index + LEAF_START) / LEAVES * STEM_END
        val share = (progress * LEAVES - index).coerceIn(0f, 1f)
        val root = stemAt(at)
        rotate(degrees = stemDegrees(at) + side * LEAF_LEAN, pivot = root) {
            val placed = Path().apply { addPath(blade, root + Offset(length / 2, 0f)) }
            drawPath(placed, rest)
            drawPath(placed, leaf, alpha = share)
        }
    }
    val end = stemAt(1f)
    val olive = Size(FruitWidth.toPx(), FruitHeight.toPx())
    val corner = end - Offset(olive.width / 2, olive.height / 2)
    drawOval(rest, topLeft = corner, size = olive)
    drawOval(fruit, topLeft = corner, size = olive, alpha = ((progress - RIPENS) / (1f - RIPENS)).coerceIn(0f, 1f))
}

/** 줄기의 처음부터 [until] 까지. */
private fun DrawScope.drawStem(until: Float, color: Color) {
    val path = Path().apply {
        val from = stemAt(0f)
        moveTo(from.x, from.y)
        for (step in 1..STEPS) stemAt(until * step / STEPS).let { lineTo(it.x, it.y) }
    }
    drawPath(path, color, style = Stroke(StemWidth.toPx(), cap = StrokeCap.Round))
}

/** 살짝 처졌다 올라가는 줄기 위의 한 점. */
private fun DrawScope.stemAt(t: Float): Offset {
    val inset = FruitWidth.toPx() / 2
    val sag = 4 * t * (1 - t) * SAG
    return Offset(t * (size.width - inset), size.height * (STEM_FROM + (STEM_TO - STEM_FROM) * t + sag))
}

private fun DrawScope.stemDegrees(t: Float): Float {
    val along = stemAt(t + NEAR) - stemAt(t)
    return atan2(along.y, along.x) * HALF_TURN / PI.toFloat()
}

private val SprigWidth = 216.dp
private val SprigHeight = 46.dp
private val StemWidth = 1.5.dp
private val LeafSide = 25.dp
private val FruitWidth = 10.dp
private val FruitHeight = 12.dp
private const val LEAVES = 10
private const val LEAF_START = 0.25f
private const val STEM_END = 0.93f
private const val LEAF_LEAN = 33f
private const val STEM_FROM = 0.56f
private const val STEM_TO = 0.42f
private const val SAG = 0.07f
private const val STEPS = 40
private const val NEAR = 0.01f
private const val HALF_TURN = 180f

/** 마지막 잎이 찰 때 열매도 익는다. */
private const val RIPENS = 0.9f
private const val FILL_MILLIS = 650

private val Waiting = DayNight(Color(0xFFE2DDD2), Color(0xFF757168))
private val Grown = DayNight(Color(0xFF6B7F5A), Color(0xFFB3C49D))
private val Ripe = DayNight(Color(0xFF4A3A4A), Color(0xFFE3D3B4))
