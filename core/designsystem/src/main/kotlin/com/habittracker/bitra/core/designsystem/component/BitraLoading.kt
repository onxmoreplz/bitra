package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * 불러오는 동안 보여주는 표시 (2026-12-10 새로 만듦). 나무·흰색·나무 구슬 세 알이 왼쪽부터 차례로 톡 튀어 올랐다 앉는
 * 물결이다. 구슬은 앱 안의 구슬 그림처럼 왼쪽 위에서 빛을 받고, 튀어 오를 때 바닥 그림자가 작아진다.
 *
 * - 시간은 0..1 로 선형으로만 흐르고, 올라갔다 내려오는 곡선은 그리는 쪽에서 계산한다. 반복 경계에서 속도가 튀지 않는다.
 * - 금방 끝나는 로딩에서 깜빡이지 않도록 [showAfterMillis] 동안은 아무것도 그리지 않고, 그 뒤 서서히 나타난다.
 * - [size] 는 세 알을 합친 가로 폭이다.
 */
@Composable
fun BitraLoadingIndicator(
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = DefaultSize,
    showAfterMillis: Long = SHOW_AFTER_MILLIS,
) {
    var shown by remember { mutableStateOf(showAfterMillis <= 0) }
    LaunchedEffect(showAfterMillis) {
        delay(showAfterMillis)
        shown = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(FADE_IN_MILLIS),
        label = "loadingFadeIn",
    )
    val time by rememberInfiniteTransition(label = "loadingBeads").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CYCLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "loadingTime",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.semantics { this.contentDescription = contentDescription },
    ) {
        Canvas(
            modifier = Modifier
                .width(size)
                .aspectRatio(ASPECT)
                .graphicsLayer { this.alpha = alpha },
        ) {
            LoadingFills.forEachIndexed { index, fill -> drawLoadingBead(index, time, fill) }
        }
    }
}

private fun DrawScope.drawLoadingBead(index: Int, time: Float, fill: List<Color>) {
    val width = size.width
    val radius = width * RADIUS
    val centerX = width / 2f + (index - 1) * radius * PITCH
    // 구슬마다 [STAGGER] 만큼 늦게 시작한다. 한 바퀴 중 앞 [ACTIVE] 구간에서만 튀고 나머지는 쉰다
    val phase = ((time - index * STAGGER) % 1f + 1f) % 1f
    val lift = if (phase < ACTIVE) sin(PI.toFloat() * phase / ACTIVE).let { it * it } else 0f
    val rest = size.height - radius - width * FLOOR_GAP
    val center = Offset(centerX, rest - width * HOP * lift)
    drawShadow(centerX, radius, lift)
    drawCircle(
        brush = Brush.radialGradient(
            colors = fill,
            center = center + Offset(-radius * LIGHT_SHIFT, -radius * LIGHT_SHIFT),
            radius = radius * LIGHT_REACH,
        ),
        radius = radius,
        center = center,
    )
}

/** 구슬 아래 바닥 그림자: 구슬이 높이 올라갈수록 작고 옅어진다. */
private fun DrawScope.drawShadow(centerX: Float, radius: Float, lift: Float) {
    val shadowWidth = radius * 2f * (1f - SHADOW_SHRINK * lift)
    val shadowHeight = shadowWidth * SHADOW_FLAT
    drawOval(
        color = LoadingShadow.copy(alpha = SHADOW_ALPHA * (1f - SHADOW_FADE * lift)),
        topLeft = Offset(centerX - shadowWidth / 2f, size.height - shadowHeight * SHADOW_BASE),
        size = Size(shadowWidth, shadowHeight),
    )
}

// 구슬 색: 빛 받는 쪽(왼쪽 위) → 그늘 쪽
private val LoadingWood = listOf(Color(0xFFE2C29C), Color(0xFFC59A6B), Color(0xFFA77C52))
private val LoadingWhite = listOf(Color(0xFFFFFFFF), Color(0xFFEEE9E0), Color(0xFFD3CBBE))
private val LoadingFills = listOf(LoadingWood, LoadingWhite, LoadingWood)
private val LoadingShadow = Color(0xFF6E503D)
private val DefaultSize = 64.dp

private const val ASPECT = 2f
private const val RADIUS = 0.13f
private const val PITCH = 2.6f
private const val HOP = 0.17f
private const val FLOOR_GAP = 0.05f
private const val LIGHT_SHIFT = 0.35f
private const val LIGHT_REACH = 1.6f
private const val STAGGER = 0.16f
private const val ACTIVE = 0.5f
private const val SHADOW_SHRINK = 0.35f
private const val SHADOW_FLAT = 0.28f
private const val SHADOW_ALPHA = 0.22f
private const val SHADOW_FADE = 0.6f
private const val SHADOW_BASE = 1.1f
private const val CYCLE_MILLIS = 1100
private const val FADE_IN_MILLIS = 250
private const val SHOW_AFTER_MILLIS = 300L

@Preview(widthDp = 120, heightDp = 120)
@Composable
internal fun BitraLoadingIndicatorPreview() {
    BitraLoadingIndicator(contentDescription = "Loading", showAfterMillis = 0)
}
