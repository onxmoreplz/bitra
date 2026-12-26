package com.habittracker.bitra.core.data.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class DayTurnTest {
    private var now = Instant.parse("2026-12-31T23:30:00Z")
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
    }
    private val corrections = TimeCorrections()
    private val turn = DayTurn(TimeSource(clock, corrections), corrections)

    @Test
    fun midnightAndTheEndOfTheNightAreEachToldOnce() {
        turn.check()
        assertEquals(0, corrections.count.value)
        now = Instant.parse("2027-01-01T00:00:01Z")
        turn.check()
        turn.check()
        assertEquals(1, corrections.count.value)
        now = Instant.parse("2027-01-01T04:00:01Z")
        turn.check()
        assertEquals(2, corrections.count.value)
    }

    @Test
    fun itWaitsUntilTheNearestTurn() {
        assertEquals(Duration.ofMinutes(30), turn.untilNext())
        now = Instant.parse("2027-01-01T01:00:00Z")
        assertEquals(Duration.ofHours(3), turn.untilNext())
    }

    @Test
    fun theLightOfTheRoomTurnsWithTheHours() {
        now = Instant.parse("2026-12-31T17:00:00Z")
        val evening = DayTurn(TimeSource(clock, corrections), corrections)
        assertEquals(Duration.ofMinutes(90), evening.untilNext())
        now = Instant.parse("2026-12-31T18:30:00Z")
        evening.check()
        assertEquals(1, corrections.count.value)
    }
}
