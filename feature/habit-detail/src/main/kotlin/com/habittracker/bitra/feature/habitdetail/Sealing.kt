package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * 봉인 연출의 진행. 값은 그리기 단계에서만 읽는다 (CMP-03). State 에는 "봉인 중"만 있다 (MVI-05).
 * 0 이면 병이 제자리에 있고 1 이면 벽감이 비어 있다.
 */
@Stable
internal class Sealing {
    private val away = Animatable(0f)

    /** 들려 나가는 중인가. 새 병은 들리지 않고 그 자리에 서서히 나타난다. */
    private var leaving by mutableStateOf(false)

    val jarAlpha: Float get() = 1f - away.value

    /** 병이 들린 정도 0~1. */
    val lift: Float get() = if (leaving) away.value else 0f

    /** 마개가 닫힌 병을 잠깐 보여 준 뒤 살짝 들어 내간다. */
    suspend fun takeAway() {
        leaving = true
        delay(LID_PAUSE_MILLIS)
        away.animateTo(1f, tween(durationMillis = LEAVE_MILLIS, easing = FastOutSlowInEasing))
    }

    /** 빈자리를 잠깐 두었다가 새 병을 세운다. */
    suspend fun bringNewJar() {
        if (away.value == 0f) return
        leaving = false
        delay(EMPTY_MILLIS)
        away.animateTo(0f, tween(ARRIVE_MILLIS))
    }

    private companion object {
        /** 마개가 내려와 닫히는 시간(0.5초)과, 닫힌 병을 바라보는 시간. */
        const val LID_PAUSE_MILLIS = 1_300L
        const val LEAVE_MILLIS = 900
        const val EMPTY_MILLIS = 250L
        const val ARRIVE_MILLIS = 700
    }
}

/**
 * 봉인 연출 (2026-12-28, 병이 아래 칸으로 내려가던 것을 바꿈): 마개가 닫힌 병이 벽감에서 들려 나가고, 빈자리에 새 병이 선다.
 * 나간 병은 보관함에 있고, 병이 나가면 [onFinish] 로 알린다.
 */
@Composable
internal fun rememberSealing(isSealing: Boolean, onFinish: () -> Unit): Sealing {
    val sealing = remember { Sealing() }
    val currentOnFinish by rememberUpdatedState(onFinish)
    LaunchedEffect(isSealing) {
        if (isSealing) {
            sealing.takeAway()
            currentOnFinish()
        } else {
            sealing.bringNewJar()
        }
    }
    return sealing
}
