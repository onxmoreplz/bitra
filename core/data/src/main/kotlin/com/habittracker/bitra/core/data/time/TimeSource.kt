package com.habittracker.bitra.core.data.time

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

/**
 * 시각과 id를 만드는 곳을 한 군데로 모아 테스트에서 고정할 수 있게 한다.
 *
 * 기기 시계가 아니라 서버 시각 기준이다 ([TrustedClock], ARCH-06).
 * 시각은 밀리초로 자른다. DB와 Firestore에 epoch millis로 저장하므로,
 * 자르지 않으면 같은 기록이 저장 전후로 다른 값이 되어 동기화 비교가 어긋난다.
 */
class TimeSource @Inject constructor(
    private val clock: Clock,
    timeCorrections: TimeCorrections = TimeCorrections(),
) {
    /** 시계가 바로잡힌 횟수 ([TimeCorrections]). */
    val corrections: StateFlow<Int> = timeCorrections.count

    /** [source] 의 마지막 값을 시계가 바로잡힐 때마다 다시 흘린다. 받는 쪽은 그때 "오늘"을 다시 읽는다. */
    fun <T> recheck(source: Flow<T>): Flow<T> = combine(source, corrections) { value, _ -> value }

    fun now(): Instant = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS)

    /**
     * 같은 기록을 다시 고칠 때 쓰는 시각. 기기 시계가 뒤로 돌아가도 이전 [previous] 보다 항상 늦다.
     * 동기화는 updatedAt 이 늦은 쪽이 이기므로(SyncMerger), 시계가 되감긴 기기의 새 수정이 서버의 옛 사본에 지는 것을 막는다.
     */
    fun after(previous: Instant): Instant = maxOf(now(), previous.plusMillis(1))

    fun today(): LocalDate = LocalDate.now(clock)

    /**
     * [at] 을 기기 시계로 옮긴 epoch millis. 알림의 카운트다운은 시스템이 기기 시계로 그리므로 그 시계에 맞춰야 남은 시간이 맞는다.
     * 그 밖의 곳에서는 쓰지 않는다 (ARCH-06).
     */
    fun onDeviceClock(at: Instant): Long = System.currentTimeMillis() + Duration.between(now(), at).toMillis()

    /** "오늘 담은 수"처럼 날짜 경계를 정할 때 쓰는 시간대. */
    fun zone(): ZoneId = clock.zone
}

fun interface IdGenerator {
    fun newId(): String

    companion object {
        val Uuid = IdGenerator { UUID.randomUUID().toString() }
    }
}
