package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import com.habittracker.bitra.core.jarscene.EventBeadPicture

/** 오늘이거나 다음에 올, 아직 받지 못한 구슬의 칸. 지난해의 장에는 없다. */
internal fun BeadCabinet.nextIndex(): Int = slots.indexOfFirst { !it.isEarned && it.day.date >= today }

/** 다음에 올 구슬의 칸. 숨 쉬는 빛 때문에 장 전체를 다시 그리지 않게 따로 얹는다. */
@Composable
internal fun BoxScope.AwaitedSlot(art: BeadCabinetArt, index: Int, bead: EventBeadPicture?) {
    val breath = rememberInfiniteTransition(label = "awaited").animateFloat(
        initialValue = BREATH_FROM,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(BREATH_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    Spacer(
        modifier = Modifier.matchParentSize().graphicsLayer().drawBehind {
            scale(size.width / art.picture.width, pivot = Offset.Zero) {
                drawAwaited(art.cell(index), art.round, breath.value)
                bead?.let { drawBead(it.image, it.foot, art, index, Awaited) }
            }
        },
    )
}

/** 다음 구슬의 칸: 구슬 뒤에서 따뜻한 빛이 [breath] 만큼 번지고 가는 금빛 테가 돈다. */
private fun DrawScope.drawAwaited(cell: Rect, round: Float, breath: Float) {
    val carved = Path().apply { addRoundRect(RoundRect(cell, CornerRadius(round))) }
    val radius = cell.width * AWAITED_REACH
    clipPath(carved) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to AwaitedLight.copy(alpha = breath),
                1f to AwaitedLight.copy(alpha = 0f),
                center = cell.center,
                radius = radius,
            ),
            radius = radius,
            center = cell.center,
        )
    }
    val inside = cell.deflate(RIM / 2)
    val rim = AwaitedLight.copy(alpha = breath)
    drawRoundRect(rim, inside.topLeft, inside.size, CornerRadius(round), Stroke(RIM))
}

/** 다음에 올 구슬은 빛 앞에서 제 색이 반쯤 드러난다. */
private val Awaited = dimmed(saturation = 0.8f, brightness = 0.72f)

private val AwaitedLight = Color(0xFFFFC872)
private const val AWAITED_REACH = 0.72f
private const val BREATH_FROM = 0.45f
private const val BREATH_MILLIS = 2_400
private const val RIM = 1.4f
