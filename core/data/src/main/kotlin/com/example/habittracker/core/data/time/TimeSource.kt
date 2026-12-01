package com.example.habittracker.core.data.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

/**
 * 시각과 id를 만드는 곳을 한 군데로 모아 테스트에서 고정할 수 있게 한다.
 *
 * 시각은 밀리초로 자른다. DB와 Firestore에 epoch millis로 저장하므로,
 * 자르지 않으면 같은 기록이 저장 전후로 다른 값이 되어 동기화 비교가 어긋난다.
 */
class TimeSource @Inject constructor(private val clock: Clock) {
    fun now(): Instant = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS)

    fun today(): LocalDate = LocalDate.now(clock)

    /** "오늘 담은 수"처럼 날짜 경계를 정할 때 쓰는 시간대. */
    fun zone(): ZoneId = clock.zone
}

fun interface IdGenerator {
    fun newId(): String

    companion object {
        val Uuid = IdGenerator { UUID.randomUUID().toString() }
    }
}
