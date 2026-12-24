package com.habittracker.bitra.core.data.time

import com.habittracker.bitra.core.domain.ServerClock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    private class FakeAnchors(var anchor: TimeAnchor? = null) : TimeAnchorStore {
        override fun read(): TimeAnchor? = anchor
        override fun write(anchor: TimeAnchor) {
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
        anchors.anchor = TimeAnchor(ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7))
        uptime.elapsed = 61_000
        system.now = real.plusSeconds(10 * 86_400L)
        assertEquals(real.plusSeconds(60), clock.instant())
    }

    @Test
    fun movingTheDeviceClockBackDoesNotMoveTrustedTime() {
        anchors.anchor = TimeAnchor(ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7))
        uptime.elapsed = 61_000
        system.now = real.minusSeconds(10 * 86_400L)
        assertEquals(real.plusSeconds(60), clock.instant())
    }

    @Test
    fun afterAnotherBootTheDeviceClockIsUsedButNeverBeforeTheAnchor() {
        anchors.anchor = TimeAnchor(ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7))
        uptime.boot = 8
        uptime.elapsed = 5_000
        system.now = real.plusSeconds(3_600)
        assertEquals(real.plusSeconds(3_600), clock.instant())
        system.now = real.minusSeconds(3_600)
        assertEquals(real, clock.instant())
    }

    private fun reboot() {
        uptime.boot += 1
        uptime.elapsed = 5_000
    }

    /** 날짜를 앞으로 돌려 두고 다시 부팅해도, 서버에 닿기 전부터 원래 시각으로 간다 (2026-12-24). */
    @Test
    fun movingTheDateAndRebootingDoesNotMoveTrustedTime() {
        clock.accept(ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7))
        system.now = real.plusSeconds(10 * 86_400L)
        clock.hold()

        reboot()
        system.now = system.now.plusSeconds(60)
        assertEquals(real.plusSeconds(60), clock.instant())
        assertFalse("다시 부팅했으면 서버에 다시 묻는다", clock.isVerifiedWithin(Duration.ofHours(1)))
    }

    /** 다시 부팅한 뒤에 날짜를 바꿔도, 앱이 이번 부팅의 기준을 잡은 뒤면 움직이지 않는다. */
    @Test
    fun movingTheDateAfterARebootDoesNotMoveTrustedTime() {
        clock.accept(ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7))
        reboot()
        system.now = real.plusSeconds(60)
        clock.hold()

        system.now = real.plusSeconds(10 * 86_400L)
        uptime.elapsed += 30_000
        assertEquals(real.plusSeconds(90), clock.instant())
    }

    @Test
    fun acceptReportsOnlyNoticeableCorrections() {
        system.now = real.plusSeconds(86_400)
        assertTrue(clock.accept(ServerClock(real, anchorElapsedMillis = 1_000, anchorBootCount = 7)))
        assertEquals(real, clock.instant())
        assertTrue(clock.isVerifiedWithin(Duration.ofHours(1)))
        assertFalse(clock.accept(ServerClock(real.plusSeconds(2), anchorElapsedMillis = 1_000, anchorBootCount = 7)))
    }

    @Test
    fun holdKeepsWaitingForTheFirstServerTime() {
        clock.hold()
        assertNull(anchors.anchor)
    }
}
