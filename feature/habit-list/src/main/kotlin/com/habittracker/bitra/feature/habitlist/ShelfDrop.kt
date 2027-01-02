package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleStartEffect

/**
 * 오늘의 구슬이 떨어지는 움직임 (2027-01-02 사용자 요청 "화면 진입 시마다"). 화면에 들어올 때마다 다시 떨어지고,
 * 목록을 굴려 선반이 다시 그려지는 것은 들어온 것이 아니라 되풀이하지 않는다. 그래서 목록 밖에서 쥔다.
 */
@Stable
internal class ShelfDrop {
    /** 화면에 들어온 횟수. */
    var entry by mutableIntStateOf(0)
        private set
    private var played = -1

    /** 떨어지는 시간의 0~1. */
    val fall = Animatable(0f)

    fun enter() {
        entry++
    }

    /** 이번에 들어온 뒤 아직 떨어지지 않았으면 처음부터 떨어뜨린다. */
    suspend fun play() {
        if (played == entry) return
        fall.snapTo(0f)
        fall.animateTo(1f, tween(FALL_MILLIS, delayMillis = FALL_DELAY_MILLIS, easing = LinearEasing))
        played = entry
    }
}

@Composable
internal fun rememberShelfDrop(): ShelfDrop {
    val drop = remember { ShelfDrop() }
    LifecycleStartEffect(drop) {
        drop.enter()
        onStopOrDispose {}
    }
    return drop
}

private const val FALL_MILLIS = 1_300
private const val FALL_DELAY_MILLIS = 450
