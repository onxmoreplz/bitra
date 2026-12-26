package com.habittracker.bitra.feature.hourglass

import com.habittracker.bitra.core.model.HourglassRun
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

internal object HourglassReducer {
    /** 모래를 담는다. 흐르는 중이면 그대로다. */
    fun pour(state: HourglassState, minutes: Int): HourglassState =
        if (state.phase == HourglassPhase.Running) state else setting(state).copy(
            minutes = minutes.coerceIn(HourglassRun.MIN_MINUTES, HourglassRun.MAX_MINUTES),
        )

    /** 뒤집은 모래시계가 없다: 담긴 모래는 그대로 두고 정하는 화면으로 돌아간다. */
    fun setting(state: HourglassState): HourglassState = state.copy(
        phase = HourglassPhase.Setting,
        turnedAt = null,
        left = Duration.ZERO,
        hours = null,
    )

    fun flowing(state: HourglassState, run: HourglassRun, now: Instant, zone: ZoneId): HourglassState {
        val left = run.remaining(now)
        return state.copy(
            phase = if (left.isZero) HourglassPhase.Done else HourglassPhase.Running,
            minutes = run.minutes,
            turnedAt = run.startedAt,
            left = left,
            hours = HourglassHours(
                from = run.startedAt.atZone(zone).toLocalTime(),
                to = run.endsAt.atZone(zone).toLocalTime(),
            ),
        )
    }
}
