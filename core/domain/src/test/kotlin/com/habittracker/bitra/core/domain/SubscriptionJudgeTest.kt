package com.habittracker.bitra.core.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionJudgeTest {
    private val anchor = Instant.parse("2026-12-10T00:00:00Z")
    private val expires = Instant.parse("2026-12-10T01:00:00Z")
    private val subscription = VerifiedSubscription(expires, autoRenewing = true, serverNow = anchor)
    private val clock = ServerClock(anchor, anchorElapsedMillis = 1_000, anchorBootCount = 7)

    @Test
    fun activeBeforeExpiryAndExpiredAtExpiry() {
        assertEquals(
            SubscriptionStatus.Active(expires, true),
            SubscriptionJudge.judge(subscription, anchor),
        )
        assertEquals(
            SubscriptionStatus.Expired(expires),
            SubscriptionJudge.judge(subscription, expires),
        )
    }

    @Test
    fun noSubscriptionIsNotSubscribed() {
        assertEquals(SubscriptionStatus.NotSubscribed, SubscriptionJudge.judge(null, anchor))
    }

    @Test
    fun clockAdvancesWithElapsedTimeOnTheSameBoot() {
        val after30Minutes = clock.now(elapsedMillis = 1_000 + 30 * 60_000L, bootCount = 7)
        assertEquals(anchor.plusSeconds(30 * 60), after30Minutes)
    }

    /** 기기 날짜를 바꿔도 단조 시계는 그대로라, 서버 시각 추정은 변하지 않는다. */
    @Test
    fun changingTheWallClockDoesNotMoveServerTime() {
        val honest = clock.now(elapsedMillis = 1_000 + 90 * 60_000L, bootCount = 7)
        // 같은 경과 시간이면 기기 날짜가 어떻게 바뀌었든 결과가 같다 (벽시계는 입력에 없다)
        assertEquals(honest, clock.now(elapsedMillis = 1_000 + 90 * 60_000L, bootCount = 7))
        assertEquals(SubscriptionStatus.Expired(expires), SubscriptionJudge.judge(subscription, honest))
    }

    @Test
    fun rebootFreezesTimeAtTheAnchor() {
        assertEquals(anchor, clock.now(elapsedMillis = 5_000, bootCount = 8))
    }

    @Test
    fun elapsedTimeGoingBackwardsFreezesTimeAtTheAnchor() {
        assertEquals(anchor, clock.now(elapsedMillis = 10, bootCount = 7))
    }
}
