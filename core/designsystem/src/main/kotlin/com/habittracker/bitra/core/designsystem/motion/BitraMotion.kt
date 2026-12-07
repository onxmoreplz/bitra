package com.habittracker.bitra.core.designsystem.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * 앱 전체가 같은 속도감을 쓰도록 모아 둔 모션 값 (2026-12-07, 토스처럼 화면 이동·눌림·상태 변화에 모션을 더하자는 요청).
 *
 * Compose 애니메이션은 시스템의 "애니메이션 배율"(개발자 옵션·"애니메이션 제거")을 따르므로,
 * 여기 값으로 만든 모션은 배율이 0 이면 바로 끝난다.
 */
object BitraMotion {
    /** 화면을 밀어 넣고 빼는 시간. */
    const val SCREEN_MILLIS = 320

    /** 화면이 투명해지는 시간. 밀리는 것보다 조금 짧게 해서 겹쳐 보이는 시간을 줄인다. */
    const val SCREEN_FADE_MILLIS = 220

    /** 바닥에서 올라오는 시트가 오르내리는 시간. */
    const val SHEET_MILLIS = 280

    /** 작은 상태 변화(비활성↔활성, 눌림 투명도). */
    const val STATE_MILLIS = 120

    /** 눌렀을 때 줄어드는 정도. */
    const val PRESS_SCALE = 0.96f

    /** 눌림이 돌아올 때 살짝 튕기는 정도 (1 이면 튕기지 않음). */
    const val PRESS_BOUNCE = 0.62f

    /** 처음엔 빠르고 끝에서 천천히 멈추는 곡선. */
    val Emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> screen() = tween<T>(durationMillis = SCREEN_MILLIS, easing = Emphasized)

    fun <T> screenFade() = tween<T>(durationMillis = SCREEN_FADE_MILLIS)

    fun <T> sheet() = tween<T>(durationMillis = SHEET_MILLIS, easing = Emphasized)
}

private const val PRESS_STIFFNESS = 700f
private const val PRESSED_ALPHA = 0.72f
private const val DISABLED_ALPHA = 0.32f

/** 눌림·비활성에 따른 크기와 투명도. 값은 그리는 단계에서만 읽어 눌러도 화면을 다시 짜지 않는다 (CMP-03). */
@Stable
class PressFeedback internal constructor(
    internal val scale: State<Float>,
    internal val alpha: State<Float>,
)

/**
 * 누르면 [BitraMotion.PRESS_SCALE] 까지 작아졌다가 떼면 살짝 튕기며 돌아오고, 비활성이면 옅어진다.
 * [pressed] 는 `interaction.collectIsPressedAsState()` 의 State 를 그대로 넘긴다.
 */
@Composable
fun rememberPressFeedback(
    pressed: State<Boolean>,
    enabled: Boolean = true,
): PressFeedback {
    val isDown = pressed.value && enabled
    val scale = animateFloatAsState(
        targetValue = if (isDown) BitraMotion.PRESS_SCALE else 1f,
        animationSpec = spring(dampingRatio = BitraMotion.PRESS_BOUNCE, stiffness = PRESS_STIFFNESS),
        label = "pressScale",
    )
    val alpha = animateFloatAsState(
        targetValue = if (!enabled) DISABLED_ALPHA else if (isDown) PRESSED_ALPHA else 1f,
        animationSpec = tween(durationMillis = BitraMotion.STATE_MILLIS),
        label = "pressAlpha",
    )
    return PressFeedback(scale, alpha)
}

fun Modifier.pressFeedback(feedback: PressFeedback): Modifier = graphicsLayer {
    scaleX = feedback.scale.value
    scaleY = feedback.scale.value
    alpha = feedback.alpha.value
}

/** 크기 반응이 부담스러운 곳(목록 줄 전체 등)에 쓰는 [Spring] 기본 스프링. */
fun <T> defaultSpring() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
