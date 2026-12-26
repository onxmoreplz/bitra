package com.habittracker.bitra.core.model

import java.time.LocalTime

/**
 * 메인 화면의 방에 드는 빛이 바뀌는 다섯 시간대 (2026-12-26 사용자 결정). [from] 부터 다음 시간대 전까지다.
 * 밤은 자정을 넘어 아침이 될 때까지 이어진다.
 */
enum class DayPart(hour: Int, minute: Int = 0) {
    MORNING(hour = 6),
    NOON(hour = 11),
    EVENING(hour = 16),
    DUSK(hour = 18, minute = 30),
    NIGHT(hour = 20),
    ;

    val from: LocalTime = LocalTime.of(hour, minute)

    companion object {
        fun at(time: LocalTime): DayPart = entries.lastOrNull { time >= it.from } ?: NIGHT
    }
}
