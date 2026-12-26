package com.habittracker.bitra.feature.hourglass

import com.habittracker.bitra.core.model.HourglassRun
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

/** 모래시계 화면 (2026-12-27): 모래를 담고, 뒤집고, 다 떨어질 때까지 기다린다. */
data class HourglassState(
    val phase: HourglassPhase = HourglassPhase.Setting,
    /** 담은 모래(분). 정하는 동안에는 끄는 대로 바뀌고, 뒤집은 뒤에는 그대로다. */
    val minutes: Int = HourglassRun.DEFAULT_MINUTES,
    /** 뒤집은 시각. 아직 뒤집지 않았으면 null. 같은 시간으로 다시 뒤집은 것도 이 값으로 구별한다. */
    val turnedAt: Instant? = null,
    /** 위 칸에 남은 시간. */
    val left: Duration = Duration.ZERO,
    /** 뒤집은 시각과 다 떨어지는 시각 (기기 시간대). */
    val hours: HourglassHours? = null,
    val hapticsEnabled: Boolean = true,
) {
    /** 유리에 든 모래와, 그중 위 칸에 남은 모래. 가득 채운 한 시간이 1 이다. */
    val sand: Float get() = minutes.toFloat() / HourglassRun.MAX_MINUTES
    val sandLeft: Float
        get() = left.toMillis().toFloat() / Duration.ofMinutes(HourglassRun.MAX_MINUTES.toLong()).toMillis()
}

enum class HourglassPhase { Setting, Running, Done }

data class HourglassHours(val from: LocalTime, val to: LocalTime)

sealed interface HourglassIntent {
    /** 위아래로 밀어 모래를 [minutes] 분어치로 맞췄다. 흐르는 동안에는 바뀌지 않는다. */
    data class PourSand(val minutes: Int) : HourglassIntent

    /** 모래시계를 뒤집었다. 다 떨어진 뒤의 "한 번 더"도 같다. */
    data object TurnOver : HourglassIntent

    data object Stop : HourglassIntent

    /** 알림 안내 창에 답했다 (허락이든 거절이든). */
    data object AnswerNotifications : HourglassIntent
}

sealed interface HourglassSideEffect {
    /** 처음 뒤집었다: 끝나면 알려 줄 수 있게 알림 권한을 묻는다. */
    data object AskForNotifications : HourglassSideEffect
}
