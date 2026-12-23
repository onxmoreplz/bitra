package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import kotlinx.coroutines.delay

private const val LID_PAUSE_MS = 500L
private const val MOVE_MS = 900
private const val CENTER = 0.5f

/** 병 바닥 가운데. 이 점을 고정한 채 줄이고, 이 점을 선반 자리로 옮긴다. */
private val JarFloor = TransformOrigin(pivotFractionX = CENTER, pivotFractionY = JarSceneLayout.FLOOR_FRACTION)

/**
 * 봉인 연출: 뚜껑이 얹힌 걸 잠깐 보여준 뒤, 병을 작게 줄이며 아래 시트의 선반 다음 자리로 옮긴다.
 * 도착점([shelfSlot], 화면 좌표의 선반 판 위 가운데)은 선반이 그려질 때 재서 넘겨준다.
 * 예전에는 장면 크기의 고정 비율로 옮겨서, 시트 높이가 달라지면(긴 이름, 위젯에서 바로 연 경우 등) 선반을 벗어났다.
 * 연출 값은 UI가 소유하고 State 에는 "봉인 중"만 있다 (MVI-05). 끝나면 [onFinish] 로 알린다.
 * 진행값은 graphicsLayer 람다(그리기 단계)에서만 읽어 매 프레임 리컴포지션하지 않는다 (CMP-03).
 */
@Composable
internal fun SealingBox(
    isSealing: Boolean,
    shelfSlot: () -> Offset?,
    /** 도착했을 때의 크기 (칸에 놓인 병 ÷ 상판의 병). */
    endScale: Float,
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
    var boxInRoot by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .onGloballyPositioned { boxInRoot = it.positionInRoot() }
            .graphicsLayer {
                val p = progress.value
                transformOrigin = JarFloor
                val scale = 1f - (1f - endScale) * p
                scaleX = scale
                scaleY = scale
                val floor = boxInRoot + Offset(size.width * CENTER, size.height * JarSceneLayout.FLOOR_FRACTION)
                val target = shelfSlot() ?: floor
                translationX = (target.x - floor.x) * p
                translationY = (target.y - floor.y) * p
            },
    ) {
        content()
    }
}
