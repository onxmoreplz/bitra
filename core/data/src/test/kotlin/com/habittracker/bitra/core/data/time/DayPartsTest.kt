package com.habittracker.bitra.core.data.time

import com.habittracker.bitra.core.model.DayPart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DayPartsTest {
    private var now = Instant.parse("2026-12-28T19:30:00Z")
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
    }
    private val corrections = TimeCorrections()
    private val timeSource = TimeSource(clock, corrections)

    @Test
    fun theHourDecidesTheLightUnlessItIsTurnedOff() {
        assertEquals(DayPart.DUSK, timeSource.dayPart(daylight = true))
        assertEquals(null, timeSource.dayPart(daylight = false))
    }

    /** 화면을 켜 둔 채 밤이 되거나 설정을 끄면 새 값이 오고, 같은 시간대 안에서는 다시 오지 않는다. */
    @Test
    fun theLightTurnsWhenTheHourOrTheSettingTurns() = runTest {
        val daylight = MutableStateFlow(true)
        val seen = mutableListOf<DayPart?>()
        val watching = launch(UnconfinedTestDispatcher(testScheduler)) { timeSource.dayParts(daylight).toList(seen) }
        runCurrent()
        now = Instant.parse("2026-12-28T19:45:00Z")
        corrections.corrected()
        runCurrent()
        now = Instant.parse("2026-12-28T20:00:01Z")
        corrections.corrected()
        runCurrent()
        daylight.value = false
        runCurrent()
        watching.cancel()
        assertEquals(listOf(DayPart.DUSK, DayPart.NIGHT, null), seen)
    }
}
