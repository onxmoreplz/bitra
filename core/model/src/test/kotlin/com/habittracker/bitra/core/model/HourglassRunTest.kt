package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class HourglassRunTest {
    private val start = Instant.parse("2026-12-27T01:00:00Z")
    private val run = HourglassRun(start, minutes = 20)

    @Test
    fun theSandLeftFollowsTheTime() {
        assertEquals(1f, run.left(start), 0f)
        assertEquals(0.25f, run.left(start.plusSeconds(15 * 60)), 0f)
        assertEquals(Duration.ofMinutes(5), run.remaining(start.plusSeconds(15 * 60)))
    }

    @Test
    fun afterTheEndNothingIsLeft() {
        assertEquals(Duration.ZERO, run.remaining(run.endsAt.plusSeconds(3600)))
        assertEquals(0f, run.left(run.endsAt.plusSeconds(3600)), 0f)
    }

    /** 서버 시각을 받아 시계가 뒤로 조금 바로잡혀도 정한 시간보다 많이 남지 않는다. */
    @Test
    fun aClockSetBackNeverLeavesMoreThanWasPoured() {
        assertEquals(1f, run.left(start.minusSeconds(90)), 0f)
    }
}
