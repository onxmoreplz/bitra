package com.habittracker.bitra.core.data.time

import com.habittracker.bitra.core.domain.ServerClock
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class TrustedClockTest {

    private class SettableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
    }

    private class FakeUptime(var elapsed: Long, var boot: Int) : Uptime {
        override fun elapsedMillis(): Long = elapsed
        override fun bootCount(): Int = boot
    }

    private class FakeAnchors(var anchor: ServerClock? = null) : TimeAnchorStore {
        override fun read(): ServerClock? = anchor
        override fun write(anchor: ServerClock) {
            this.anchor = anchor
        }
    }

    private val real = Instant.parse("2026-12-22T00:00:00Z")
    private val system = SettableClock(real)
    private val uptime = FakeUptime(elapsed = 1_000, boot = 7)
    private val anchors = FakeAnchors()
    private val clock = TrustedClock(system, anchors, uptime)

    @Test
    fun usesTheDeviceClockUntilTheServerTimeIsKnown() {
        system.now = real.plusSeconds(86_400)
        assertEquals(real.plusSeconds(86_400), clock.instant())
    }

    @Test
    fun movingTheDeviceClockForwardDoesNotMoveTrustedTime() {
        anchors.anchor = ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7)
        uptime.elapsed = 61_000
        system.now = real.plusSeconds(10 * 86_400L)
        assertEquals(real.plusSeconds(60), clock.instant())
    }

    @Test
    fun movingTheDeviceClockBackDoesNotMoveTrustedTime() {
        anchors.anchor = ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7)
        uptime.elapsed = 61_000
        system.now = real.minusSeconds(10 * 86_400L)
        assertEquals(real.plusSeconds(60), clock.instant())
    }

    @Test
    fun afterAnotherBootTheDeviceClockIsUsedButNeverBeforeTheAnchor() {
        anchors.anchor = ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7)
        uptime.boot = 8
        uptime.elapsed = 5_000
        system.now = real.plusSeconds(3_600)
        assertEquals(real.plusSeconds(3_600), clock.instant())
        system.now = real.minusSeconds(3_600)
        assertEquals(real, clock.instant())
    }
}
