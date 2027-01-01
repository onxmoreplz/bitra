package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.designsystem.component.drawOliveOmen
import com.habittracker.bitra.core.designsystem.component.drawOliveStage
import com.habittracker.bitra.core.designsystem.component.drawOliveStageContactShadow
import com.habittracker.bitra.core.designsystem.component.drawOliveWallShadow
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.rememberOliveStage
import com.habittracker.bitra.core.designsystem.component.rememberOliveWallShadow
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.isNight
import com.habittracker.bitra.core.model.DayPart

/**
 * 올리브나무 팝업의 윗부분 (2026-12-26): 메인 화면의 방 한구석을 가까이 당겨 본 모습이다. 같은 벽 햇살·걸레받이·마루에 나무가 선다.
 * 성장 알림에서는 [growth] 가 0 에서 1 로 가는 동안 전 단계 나무가 그 자리에서 새 나무로 자란다. 그리기 단계에서만 읽는다 (CMP-03).
 * [ahead] 를 주면 지금 나무의 그림자 대신, 아직 오지 않은 그 단계의 그림자가 오른쪽 벽에 비쳐 천천히 숨 쉰다 (2027-01-01).
 * [treeAt] 은 나무가 서는 가로 자리(폭의 비율), [height] 는 장면 높이다.
 */
@Composable
internal fun OliveScene(
    stage: Int,
    height: Dp,
    modifier: Modifier = Modifier,
    treeAt: Float = 0.5f,
    ahead: Int? = null,
    growth: () -> Float = { 1f },
    content: @Composable () -> Unit = {},
) {
    val room = rememberRoomArt()
    val now = rememberOliveTree(stage, castsShadow = ahead == null)
    val before = rememberOliveTree((stage - 1).coerceAtLeast(0))
    val omen = ahead?.let { rememberOliveOmen(it) }
    // 밤에는 나무 곁에 등 하나가 켜진 방이다 (2026-12-28)
    val light = rememberCloseUpLight(if (MaterialTheme.colorScheme.isNight) DayPart.NIGHT else null)
    Box(modifier = modifier.fillMaxWidth().height(height).clipToBounds()) {
        Box(
            modifier = Modifier.matchParentSize().lampLit(light) {
                val at = if (ahead == null) treeAt else OMEN_AT
                Lamp(center = Offset(size.width * at, size.height * LAMP_HEIGHT), radius = size.height)
            },
        ) {
            WallBackdrop(modifier = Modifier.matchParentSize())
            Canvas(modifier = Modifier.matchParentSize()) {
                val floorTop = size.height - FloorShown.toPx()
                val base = Offset(size.width * treeAt, floorTop + PotAhead.toPx())
                val grown = growth().coerceIn(0f, 1f)
                drawGlow(base, now, grown)
                drawRoom(room, floorTop)
                omen?.let { drawOmen(it, floorTop) }
                // 자라는 동안 두 나무는 늘 같은 키로 겹쳐 있고, 앞의 것이 옅어지며 새 잎이 드러난다
                val tall = before.height + (now.height - before.height) * grown
                if (grown < 1f) drawTree(before, base, floorTop, tall, alpha = 1f - grown)
                if (grown > 0f) drawTree(now, base, floorTop, tall, alpha = grown)
            }
        }
        content()
    }
}

/** 한 단계의 나무 그림과 벽 그림자, 장면에서의 키. */
private class OliveTree(val stage: Int, val plant: ImageBitmap, val shadow: ImageBitmap, val castsShadow: Boolean) {
    /** 단계가 오르면 키도 커진다. 방에 선 비율보다 눌러, 첫 묘목도 작아 보이지 않게 한다. */
    val height: Dp = SceneTreeMin + (SceneTreeMax - SceneTreeMin) * (stage / (OliveStages.COUNT - 1f))
}

@Composable
private fun rememberOliveTree(stage: Int, castsShadow: Boolean = true): OliveTree {
    val plant = rememberOliveStage(stage)
    return OliveTree(stage, plant, rememberOliveWallShadow(plant), castsShadow)
}

/** 벽에 먼저 비친 다음 모습. [breath] 는 0 에서 1 을 천천히 오간다. */
private class OliveOmen(val plant: ImageBitmap, val shadow: ImageBitmap, val tint: Color, val breath: State<Float>)

@Composable
private fun rememberOliveOmen(stage: Int): OliveOmen {
    val plant = rememberOliveStage(stage)
    val shadow = rememberOliveWallShadow(plant)
    val breath = rememberInfiniteTransition(label = "omen").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(BREATH_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    return OliveOmen(plant, shadow, OmenTint.now, breath)
}

private fun DrawScope.drawOmen(omen: OliveOmen, floorTop: Float) {
    val breath = omen.breath.value
    val foot = Offset(size.width * OMEN_AT + OmenSway.toPx() * (breath - HALF), floorTop + OmenSink.toPx())
    val tint = omen.tint.copy(alpha = omen.tint.alpha * (OMEN_FAINT + (1f - OMEN_FAINT) * breath))
    clipRect(bottom = floorTop) { drawOliveOmen(omen.shadow, omen.plant, foot, OmenHeight.toPx(), tint) }
}

private fun DrawScope.drawTree(
    tree: OliveTree,
    base: Offset,
    floorTop: Float,
    tall: Dp,
    alpha: Float,
) {
    val shrink = tall / OliveStages.heightDp(tree.stage).dp
    val fades = alpha < 1f
    if (fades) drawIntoCanvas { it.saveLayer(Rect(Offset.Zero, size), Paint().apply { this.alpha = alpha }) }
    if (tree.castsShadow) {
        clipRect(bottom = floorTop) {
            scale(shrink, pivot = base) { drawOliveWallShadow(tree.shadow, tree.plant, base, tree.stage) }
        }
    }
    scale(shrink, pivot = base) {
        drawFloorShadow(base, OliveStages.potWidthDp(tree.stage).dp.toPx())
        drawOliveStageContactShadow(base, tree.stage)
        drawOliveStage(tree.plant, base, tree.stage)
    }
    if (fades) drawIntoCanvas { it.restore() }
}

/** 자라는 순간 나무 뒤로 볕이 잠깐 짙어졌다 가라앉는다. 다 자란 뒤와 현황 창에서는 보이지 않는다. */
private fun DrawScope.drawGlow(base: Offset, tree: OliveTree, grown: Float) {
    val strength = grown * (1f - grown) * GLOW_PEAK
    if (strength <= 0f) return
    val center = base.copy(y = base.y - tree.height.toPx() * GLOW_RISE)
    val radius = tree.height.toPx()
    val brush = Brush.radialGradient(
        colors = listOf(Glow.copy(alpha = strength), Color.Transparent),
        center = center,
        radius = radius,
    )
    drawCircle(brush = brush, radius = radius, center = center)
}

/** 그림자가 비치는 가로 자리(폭의 비율)와 키. 지금 나무보다 늘 크다. */
private const val OMEN_AT = 0.67f
private val OmenHeight = 246.dp
private val OmenSink = 12.dp
private val OmenSway = 5.dp
private val OmenTint = DayNight(Color(0x5E2A1F16), Color(0x8C120D09))
private const val HALF = 0.5f
private const val OMEN_FAINT = 0.68f
private const val BREATH_MILLIS = 3_600

private val SceneTreeMin = 150.dp
private val SceneTreeMax = 216.dp

/** 장면 아래쪽에 보이는 마루의 높이. */
private val FloorShown = 44.dp

/** 벽 모서리에서 화분 바닥까지. */
private val PotAhead = 22.dp
private const val LAMP_HEIGHT = 0.42f
private val Glow = Color(0xFFFFD58A)
private const val GLOW_PEAK = 2.4f
private const val GLOW_RISE = 0.6f
