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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 불러오는 동안 보여주는 작은 유리병. 구슬이 한 알씩 입구로 떨어져 무더기 위에 톡 튕기며 앉고,
 * 다음 구슬이 떨어질 때 앞의 구슬은 무더기 속으로 가라앉듯 사라진다.
 *
 * 끊김 없이 돌도록 만든 방식:
 * - 무더기는 늘 같은 모양으로 두고, 움직이는 구슬은 두 알(원목·흰색)이 반 주기씩 엇갈려 같은 일생을 반복한다.
 *   한 바퀴가 끝나는 순간 두 알 모두 투명하므로 처음으로 돌아가도 이어 붙인 자리가 보이지 않는다.
 * - 시간은 선형으로만 흐르고 빠르기 변화(낙하 가속·튕김)는 그리는 쪽에서 계산한다. 그래서 반복 경계에서 속도가 튀지 않는다.
 * - 금방 끝나는 로딩에서 깜빡이지 않도록 [showAfterMillis] 동안은 아무것도 그리지 않고, 그 뒤 서서히 나타난다.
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
        targetValue = LIFE,
        animationSpec = infiniteRepeatable(tween(BEAD_MILLIS * 2, easing = LinearEasing), RepeatMode.Restart),
        label = "loadingTime",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.semantics { this.contentDescription = contentDescription },
    ) {
        Canvas(
            modifier = Modifier
                .width(size)
                .aspectRatio(JarArt.VIEW_W / JarArt.VIEW_H)
                .graphicsLayer { this.alpha = alpha },
        ) {
            val scale = this.size.width / JarArt.VIEW_W
            withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
                drawJarGlass(
                    inside = { PileBeads.forEach { drawBead(it.center, it.wood, 1f) } },
                    above = {
                        drawFallingBead(phase = time, landing = LandingLeft, wood = true)
                        drawFallingBead(phase = (time + 1f) % LIFE, landing = LandingRight, wood = false)
                    },
                )
            }
        }
    }
}

/**
 * 구슬 한 알의 일생. [phase] 는 0..2 (1 = 다음 구슬이 떨어지기 시작하는 때).
 * 떨어짐(중력처럼 점점 빨라짐) → 작게 두 번 튕김 → 잠시 머묾 → 무더기 속으로 가라앉으며 사라짐.
 */
private fun DrawScope.drawFallingBead(phase: Float, landing: Offset, wood: Boolean) {
    val y: Float
    val alpha: Float
    when {
        phase < FALL_END -> {
            val t = phase / FALL_END
            y = DROP_START_Y + (landing.y - DROP_START_Y) * t * t
            alpha = (phase / APPEAR).coerceAtMost(1f)
        }
        phase < BOUNCE_END -> {
            val t = (phase - FALL_END) / (BOUNCE_END - FALL_END)
            // 높이가 줄어드는 두 번의 튕김: |sin| 두 봉우리에 감쇠를 곱한다
            val hop = abs(sin(t * PI.toFloat() * 2)) * (1 - t)
            y = landing.y - BOUNCE_HEIGHT * hop
            alpha = 1f
        }
        phase < SINK_START -> {
            y = landing.y
            alpha = 1f
        }
        else -> {
            val t = (phase - SINK_START) / (LIFE - SINK_START)
            val eased = t * t * (SMOOTHSTEP_A - 2 * t) // smoothstep: 시작·끝에서 속도 0
            y = landing.y + SINK_DEPTH * eased
            alpha = 1 - eased
        }
    }
    drawBead(Offset(landing.x, y), wood, alpha)
}

/** 무광 구슬: 왼쪽 위가 밝은 방사형 그라데이션. */
private fun DrawScope.drawBead(center: Offset, wood: Boolean, alpha: Float) {
    if (alpha <= 0f) return
    val light = if (wood) JarArt.WoodBead else JarArt.WhiteBead
    val shade = if (wood) JarArt.WoodBeadShade else JarArt.WhiteBeadShade
    val highlight = if (wood) WoodHighlight else WhiteHighlight
    drawCircle(
        brush = Brush.radialGradient(
            0f to highlight,
            HIGHLIGHT_STOP to light,
            1f to shade,
            center = center + HighlightOffset,
            radius = BEAD_RADIUS * GRADIENT_REACH,
        ),
        radius = BEAD_RADIUS,
        center = center,
        alpha = alpha,
    )
}

private class PileBead(val center: Offset, val wood: Boolean)

// 60×78 병 좌표. 바닥 줄 4알, 그 위 3알을 엇갈려 쌓은 무더기 (늘 같은 모양)
private val PileBeads = listOf(
    PileBead(Offset(16.5f, 66.4f), wood = true),
    PileBead(Offset(25.5f, 66.4f), wood = false),
    PileBead(Offset(34.5f, 66.4f), wood = true),
    PileBead(Offset(43.5f, 66.4f), wood = false),
    PileBead(Offset(21f, 58.5f), wood = false),
    PileBead(Offset(30f, 58.5f), wood = true),
    PileBead(Offset(39f, 58.5f), wood = false),
)

// 떨어진 구슬이 앉는 자리: 윗줄 두 구슬 사이의 오목한 곳
private val LandingLeft = Offset(25.5f, 50.5f)
private val LandingRight = Offset(34.5f, 50.5f)
private val HighlightOffset = Offset(-1.6f, -1.8f)
private val WoodHighlight = Color(0xFFFAF1E8)
private val WhiteHighlight = Color(0xFFFFFFFF)
private val DefaultSize = 56.dp

private const val BEAD_RADIUS = 4.5f
private const val GRADIENT_REACH = 1.6f
private const val HIGHLIGHT_STOP = 0.45f
private const val DROP_START_Y = -4f
private const val BOUNCE_HEIGHT = 2.6f
private const val SINK_DEPTH = 3f

/** 한 알의 일생은 [LIFE] (= 구슬 간격 두 번). */
private const val LIFE = 2f
private const val APPEAR = 0.12f
private const val FALL_END = 0.42f
private const val BOUNCE_END = 0.72f
private const val SINK_START = 1.15f
private const val BEAD_MILLIS = 900
private const val FADE_IN_MILLIS = 250
private const val SHOW_AFTER_MILLIS = 300L
private const val SMOOTHSTEP_A = 3f

@Preview(widthDp = 120, heightDp = 120)
@Composable
internal fun BitraLoadingIndicatorPreview() {
    BitraLoadingIndicator(contentDescription = "Loading", showAfterMillis = 0)
}
