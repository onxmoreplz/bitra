package com.habittracker.bitra.core.model

import java.time.Duration
import java.time.Instant

/** 뒤집어 놓은 모래시계. [startedAt] 에 뒤집었고 [minutes] 분 뒤에 모래가 다 떨어진다 (2026-12-27). */
data class HourglassRun(val startedAt: Instant, val minutes: Int) {
    val endsAt: Instant get() = startedAt.plus(length)

    private val length: Duration get() = Duration.ofMinutes(minutes.toLong())

    /** 남은 시간. 다 떨어졌으면 0 이다. */
    fun remaining(now: Instant): Duration = Duration.between(now, endsAt).coerceIn(Duration.ZERO, length)

    /** 위 칸에 남은 모래의 비율 1~0. */
    fun left(now: Instant): Float = remaining(now).toMillis().toFloat() / length.toMillis()

    companion object {
        const val MIN_MINUTES = 1

        /** 모래를 가득 채우면 한 시간이다. */
        const val MAX_MINUTES = 60
        const val DEFAULT_MINUTES = 25
    }
}
