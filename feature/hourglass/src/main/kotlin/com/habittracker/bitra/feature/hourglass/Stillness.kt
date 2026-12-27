package com.habittracker.bitra.feature.hourglass

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/**
 * 모래가 흐르는 동안의 고요 (2026-12-27): 숫자와 글자가 스르르 물러나고 모래와 빛만 남는다.
 * 남은 시간을 자꾸 확인하게 만들지 않으려는 것이고, 화면을 한 번 만지면 다시 보인다.
 */
internal class Quiet(private val allowed: Boolean) {
    /** 글자가 보이는 정도. 그리기 단계에서만 읽는다. */
    val words = Animatable(1f)

    /** 글자가 물러나 있다: 이때의 첫 손길은 글자를 불러오기만 하고 아무 일도 하지 않는다. */
    var hushed by mutableStateOf(false)
        private set

    private var touches by mutableIntStateOf(0)
    val key: Int get() = touches

    fun wake() {
        touches++
    }

    suspend fun settle(running: Boolean) {
        hushed = false
        words.animateTo(1f, tween(RETURN_MILLIS))
        if (!running || !allowed) return
        delay(STAY_MILLIS)
        hushed = true
        words.animateTo(0f, tween(LEAVE_MILLIS, easing = FastOutSlowInEasing))
    }

    private companion object {
        const val STAY_MILLIS = 7_000L
        const val LEAVE_MILLIS = 2_400
        const val RETURN_MILLIS = 350
    }
}

/** 화면을 읽어 주는 기능을 쓰는 중이면 글자를 물리지 않는다: 사라진 버튼은 찾을 수 없다. */
@Composable
internal fun rememberQuiet(running: Boolean): Quiet {
    val context = LocalContext.current
    val quiet = remember(context) {
        val reader = context.getSystemService(AccessibilityManager::class.java)
        Quiet(allowed = !reader.isTouchExplorationEnabled)
    }
    LaunchedEffect(running, quiet.key) { quiet.settle(running) }
    return quiet
}

/**
 * 벽의 빛이 숨처럼 밝아졌다 어두워진다: 4초 들이쉬고 6초 내쉰다. 말은 처음 세 번만 곁들이고 그 뒤로는 빛만 남는다.
 */
internal class Breath {
    /** 0 이면 다 내쉬었고 1 이면 가득 들이쉬었다. 그리기 단계에서만 읽는다. */
    val light = Animatable(0f)

    /** 지금 곁들이는 말. 없으면 null. */
    var word by mutableStateOf<BreathWord?>(null)
        private set

    suspend fun follow(running: Boolean) {
        word = null
        if (!running) {
            light.animateTo(0f, tween(REST_MILLIS))
            return
        }
        delay(BEGIN_MILLIS)
        var count = 0
        while (true) {
            word = BreathWord.In.takeIf { count < SPOKEN }
            light.animateTo(1f, tween(IN_MILLIS, easing = FastOutSlowInEasing))
            word = BreathWord.Out.takeIf { count < SPOKEN }
            light.animateTo(0f, tween(OUT_MILLIS, easing = FastOutSlowInEasing))
            count++
        }
    }

    private companion object {
        const val BEGIN_MILLIS = 2_200L
        const val IN_MILLIS = 4_000
        const val OUT_MILLIS = 6_000
        const val REST_MILLIS = 1_200
        const val SPOKEN = 3
    }
}

internal enum class BreathWord { In, Out }

@Composable
internal fun rememberBreath(running: Boolean): Breath {
    val breath = remember { Breath() }
    LaunchedEffect(running) { breath.follow(running) }
    return breath
}
