package com.habittracker.bitra.feature.hourglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import java.time.Instant
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** 모래와 유리의 움직임 (MVI-05: 연출은 화면이 갖는다). 값은 그리기 단계에서만 읽는다 (CMP-03). */
internal class StageMotion(state: HourglassState) {
    /** 위아래 칸의 모래. 가득 채운 한 시간이 1 이다. */
    val upper = Animatable(state.sandLeft)
    val lower = Animatable(state.sand - state.sandLeft)

    /** 0 이면 막 뒤집기 시작했고 1 이면 다 돌았다. */
    val flip = Animatable(1f)

    /** 줄기가 목에서 바닥까지 내려온 정도. */
    val pour = Animatable(1f)

    /** 눈금이 위 칸에 있는 유리로 바뀐 정도. */
    val marksUp = Animatable(if (state.turnedAt == null) 0f else 1f)

    /** 해가 낮아진 정도: 모래가 떨어진 만큼 그림자가 길어진다. */
    val sun = Animatable(state.sunset)

    private var turnedAt: Instant? = state.turnedAt

    /** 새로 뒤집었으면 유리를 돌리고, 멈췄으면 눈금을 아래로 되돌린다. 보던 중이면 그대로 둔다. */
    suspend fun turn(state: HourglassState) {
        val before = turnedAt
        turnedAt = state.turnedAt
        if (state.turnedAt == null) {
            flip.snapTo(1f)
            marksUp.animateTo(0f, tween(SETTLE_MILLIS))
        } else if (state.turnedAt != before) {
            pour.snapTo(0f)
            flip.snapTo(0f)
            upper.snapTo(state.sand)
            lower.snapTo(0f)
            flip.animateTo(1f, tween(FLIP_MILLIS, easing = FastOutSlowInEasing))
            marksUp.snapTo(1f)
            pour.animateTo(1f, tween(POUR_MILLIS, easing = FastOutLinearInEasing))
        }
    }

    suspend fun settle(state: HourglassState) = coroutineScope {
        val spec: AnimationSpec<Float> = when {
            state.phase == HourglassPhase.Running -> tween(TICK_MILLIS, easing = LinearEasing)
            // 멈추면 남은 모래가 한꺼번에 쏟아지고, 손으로 담을 때는 손가락을 바로 따라온다
            upper.value > 0f -> tween(SETTLE_MILLIS, easing = FastOutSlowInEasing)
            else -> tween(DRAG_MILLIS)
        }
        launch { upper.animateTo(state.sandLeft, spec) }
        launch { lower.animateTo(state.sand - state.sandLeft, spec) }
        val turning = if (state.phase == HourglassPhase.Running) TICK_MILLIS else SETTLE_MILLIS
        launch { sun.animateTo(state.sunset, tween(turning)) }
    }

    private companion object {
        const val FLIP_MILLIS = 1_100
        const val POUR_MILLIS = 320
        const val TICK_MILLIS = 1_000
        const val SETTLE_MILLIS = 800
        const val DRAG_MILLIS = 140
    }
}

/** 해가 낮아진 정도 0~1. 모래를 담는 동안에는 해가 높다. */
private val HourglassState.sunset: Float
    get() = if (phase == HourglassPhase.Setting) 0f else 1f - sandLeft / sand

@Composable
internal fun rememberStageMotion(state: HourglassState): StageMotion {
    val motion = remember { StageMotion(state) }
    LaunchedEffect(state.turnedAt) { motion.turn(state) }
    LaunchedEffect(state.phase, state.minutes, state.left) { motion.settle(state) }
    return motion
}
