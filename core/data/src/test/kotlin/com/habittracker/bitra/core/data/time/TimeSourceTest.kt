package com.habittracker.bitra.core.data.time

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimeSourceTest {

    @Test
    fun aCorrectionRepeatsTheLastValueSoTodayIsReadAgain() = runTest(UnconfinedTestDispatcher()) {
        val corrections = TimeCorrections()
        val clock = Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC)
        val seen = mutableListOf<String>()
        val job = launch { TimeSource(clock, corrections).recheck(flowOf("entries")).toList(seen) }
        runCurrent()
        corrections.corrected()
        runCurrent()
        assertEquals(listOf("entries", "entries"), seen)
        job.cancel()
    }
}
