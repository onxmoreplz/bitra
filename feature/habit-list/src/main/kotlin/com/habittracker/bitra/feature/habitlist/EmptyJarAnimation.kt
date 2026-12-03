package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.JarArt
import com.habittracker.bitra.core.designsystem.component.JarThumbnail
import com.habittracker.bitra.core.model.BeadStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// 병이 비어 있을 때 보여주는 반복 애니메이션: 구슬이 하나씩 떨어져 쌓이고, 잠시 머문 뒤 사라지고 다시 시작한다.
// 좌표는 JarThumbnail 의 60×78 좌표계와 같아서 빈 병 위에 그대로 겹친다.
private const val CYCLE_MS = 9_000f
private const val SPAWN_MS = 330f
private const val FALL_MS = 520f
private const val BOUNCE_MS = 260f
private const val FADE_MS = 700f
private const val BEAD_RADIUS = 3.1f
private const val ROW_STEP = 5.4f
private const val COLUMN_STEP = 6.3f
private const val BOTTOM_ROW_Y = 66.2f
private const val CENTER_X = 30f
private const val DROP_START_Y = 2f
private const val FUNNEL = 0.3f // 떨어지는 동안 병 입구 쪽으로 모이는 정도
private const val BOUNCE_HEIGHT = 1.6f
private const val SHADE_SHIFT = 0.45f
private const val HIGHLIGHT_SHIFT = 0.9f
private const val HIGHLIGHT_SIZE = 0.28f
private const val HALF = 0.5f

// 아래 줄부터 4, 5, 4, 5, 4알: 한 칸씩 엇갈려 쌓인다
private val BeadHighlight = Color.White
private val RowCounts = listOf(4, 5, 4, 5, 4)

private class Slot(val x: Float, val y: Float, val wood: Boolean)

private val Slots: List<Slot> = buildList {
    RowCounts.forEachIndexed { row, count ->
        val y = BOTTOM_ROW_Y - ROW_STEP * row
        for (column in 0 until count) {
            val x = CENTER_X + (column - (count - 1) * HALF) * COLUMN_STEP
            add(Slot(x, y, wood = size % 2 == 1))
        }
    }
}

/** 빈 목록 화면의 병: 빈 유리병 위에 구슬이 떨어져 쌓이는 모습을 반복한다. */
@Composable
internal fun EmptyJarAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "emptyJar")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = CYCLE_MS,
        animationSpec = infiniteRepeatable(tween(CYCLE_MS.toInt(), easing = LinearEasing), RepeatMode.Restart),
        label = "emptyJarTime",
    )
    Box(modifier = modifier.aspectRatio(JarArt.VIEW_W / JarArt.VIEW_H)) {
        JarThumbnail(beadsInJar = 0, capacity = 1, beadStyle = BeadStyle.ALTERNATING)
        // 매 프레임 바뀌는 시간은 Draw 단계에서만 읽는다 (CMP-03)
        Canvas(modifier = Modifier.matchParentSize()) {
            val scale = size.width / JarArt.VIEW_W
            withTransform({ scale(scale, scale, pivot = Offset.Zero) }) { drawBeads(time) }
        }
    }
}

private fun DrawScope.drawBeads(time: Float) {
    val fadeStart = CYCLE_MS - FADE_MS
    val alpha = if (time > fadeStart) 1f - (time - fadeStart) / FADE_MS else 1f
    Slots.forEachIndexed { index, slot ->
        val elapsed = time - index * SPAWN_MS
        if (elapsed < 0f) return@forEachIndexed
        val position = beadPosition(slot, elapsed)
        drawBead(position, slot.wood, alpha)
    }
}

/** 떨어지는 동안은 가속하고, 닿으면 작게 한 번 튀었다가 자리에 앉는다. */
private fun beadPosition(slot: Slot, elapsed: Float): Offset {
    if (elapsed < FALL_MS) {
        val progress = elapsed / FALL_MS
        val x = CENTER_X + (slot.x - CENTER_X) * (FUNNEL + (1f - FUNNEL) * progress)
        return Offset(x, DROP_START_Y + (slot.y - DROP_START_Y) * progress * progress)
    }
    val bounce = ((elapsed - FALL_MS) / BOUNCE_MS).coerceIn(0f, 1f)
    val lift = abs(sin(bounce * PI.toFloat())) * BOUNCE_HEIGHT * (1f - bounce)
    return Offset(slot.x, slot.y - lift)
}

private fun DrawScope.drawBead(center: Offset, wood: Boolean, alpha: Float) {
    val base = if (wood) JarArt.WoodBead else JarArt.WhiteBead
    val shade = if (wood) JarArt.WoodBeadShade else JarArt.WhiteBeadShade
    drawCircle(shade, BEAD_RADIUS, center, alpha = alpha)
    val baseCenter = center + Offset(-SHADE_SHIFT, -SHADE_SHIFT)
    drawCircle(base, BEAD_RADIUS * (1f - SHADE_SHIFT * HALF), baseCenter, alpha = alpha)
    drawCircle(
        BeadHighlight,
        BEAD_RADIUS * HIGHLIGHT_SIZE,
        center + Offset(-HIGHLIGHT_SHIFT, -HIGHLIGHT_SHIFT),
        alpha = alpha * HALF,
    )
}

@Preview
@Composable
private fun EmptyJarAnimationPreview() {
    EmptyJarAnimation(modifier = Modifier.width(120.dp))
}
