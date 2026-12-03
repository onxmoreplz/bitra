package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

private const val LID_PAUSE_MS = 500L
private const val MOVE_MS = 900
private const val END_SCALE = 0.16f
private const val MOVE_DOWN = 0.62f
private const val MOVE_LEFT = 0.38f
private val BottomCenter = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 1f)

/**
 * 봉인 연출: 뚜껑이 얹힌 걸 잠깐 보여준 뒤, 병을 작게 줄이며 아래 시트의 선반 쪽으로 옮긴다.
 * 연출 값은 UI가 소유하고 State 에는 "봉인 중"만 있다 (MVI-05). 끝나면 [onFinish] 로 알린다.
 * 진행값은 graphicsLayer 람다(그리기 단계)에서만 읽어 매 프레임 리컴포지션하지 않는다 (CMP-03).
 */
@Composable
internal fun SealingBox(
    isSealing: Boolean,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val currentOnFinished by rememberUpdatedState(onFinish)
    LaunchedEffect(isSealing) {
        if (!isSealing) return@LaunchedEffect
        delay(LID_PAUSE_MS)
        progress.animateTo(1f, tween(durationMillis = MOVE_MS, easing = FastOutSlowInEasing))
        currentOnFinished()
        progress.snapTo(0f)
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            transformOrigin = BottomCenter
            val scale = 1f - (1f - END_SCALE) * p
            scaleX = scale
            scaleY = scale
            translationY = size.height * MOVE_DOWN * p
            translationX = -size.width * MOVE_LEFT * p
        },
    ) {
        content()
    }
}
