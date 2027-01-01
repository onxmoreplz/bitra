package com.habittracker.bitra.feature.hourglass

import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.HourglassRun
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAnalyticsTracker
import com.habittracker.bitra.core.testing.repository.TestHourglassRepository
import com.habittracker.bitra.core.testing.repository.TestSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class HourglassViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val start = Instant.parse("2026-12-27T09:53:00Z")

    /** 시계가 테스트의 가상 시간과 함께 간다. */
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = start.plusMillis(mainDispatcher.dispatcher.scheduler.currentTime)
    }
    private val hourglass = TestHourglassRepository(clock::instant)
    private lateinit var viewModel: HourglassViewModel
    private val state get() = viewModel.state.value

    @Before
    fun setUp() {
        viewModel = HourglassViewModel(hourglass, TestSettingsRepository(), TimeSource(clock), TestAnalyticsTracker())
    }

    /** 화면이 보고 있어야 초를 센다. */
    private fun TestScope.watch() = backgroundScope.launch(mainDispatcher.dispatcher) { viewModel.state.collect {} }

    @Test
    fun pouringSandSetsTheMinutesWithinAnHour() = runTest {
        viewModel.onIntent(HourglassIntent.PourSand(40))
        assertEquals(40, state.minutes)
        viewModel.onIntent(HourglassIntent.PourSand(90))
        assertEquals(HourglassRun.MAX_MINUTES, state.minutes)
        viewModel.onIntent(HourglassIntent.PourSand(0))
        assertEquals(HourglassRun.MIN_MINUTES, state.minutes)
    }

    @Test
    fun turningOverStartsTheTimeThatWasPoured() = runTest {
        watch()
        viewModel.onIntent(HourglassIntent.PourSand(2))
        viewModel.onIntent(HourglassIntent.TurnOver)
        runCurrent()
        assertEquals(HourglassPhase.Running, state.phase)
        assertEquals(Duration.ofMinutes(2), state.left)

        advanceTimeBy(30_001)
        assertEquals(Duration.ofSeconds(90), state.left)
        assertEquals(1.5f / HourglassRun.MAX_MINUTES, state.sandLeft, 0.0001f)
    }

    @Test
    fun whenTheSandRunsOutTheHoursAreShown() = runTest {
        watch()
        viewModel.onIntent(HourglassIntent.TurnOver)
        advanceTimeBy(Duration.ofMinutes(25).toMillis() + 1)
        assertEquals(HourglassPhase.Done, state.phase)
        assertEquals(HourglassHours(LocalTime.of(9, 53), LocalTime.of(10, 18)), state.hours)
    }

    /** 흐르는 동안 손이 닿아도 시간이 바뀌거나 처음부터 다시 돌지 않는다. */
    @Test
    fun aRunningHourglassIsLeftAlone() = runTest {
        watch()
        viewModel.onIntent(HourglassIntent.TurnOver)
        advanceTimeBy(5_001)
        viewModel.onIntent(HourglassIntent.PourSand(3))
        viewModel.onIntent(HourglassIntent.TurnOver)
        runCurrent()
        assertEquals(HourglassRun.DEFAULT_MINUTES, state.minutes)
        assertEquals(start, state.turnedAt)
    }

    @Test
    fun stoppingGoesBackToTheSameSand() = runTest {
        watch()
        viewModel.onIntent(HourglassIntent.PourSand(12))
        viewModel.onIntent(HourglassIntent.TurnOver)
        advanceTimeBy(5_001)
        viewModel.onIntent(HourglassIntent.Stop)
        runCurrent()
        assertEquals(HourglassPhase.Setting, state.phase)
        assertEquals(12, state.minutes)
        assertNull(hourglass.run.value)
    }

    @Test
    fun pouringAfterItRanOutStartsOver() = runTest {
        watch()
        viewModel.onIntent(HourglassIntent.TurnOver)
        advanceTimeBy(Duration.ofMinutes(25).toMillis() + 1)
        viewModel.onIntent(HourglassIntent.PourSand(10))
        runCurrent()
        assertEquals(HourglassPhase.Setting, state.phase)
        assertEquals(10, state.minutes)
        assertNull(hourglass.run.value)
    }

    /** 다시 열면 처음부터 흐르는 중이라 유리가 새로 돌지 않는다. */
    @Test
    fun openingWhileItRunsShowsItRunningAtOnce() = runTest {
        hourglass.turnOver(minutes = 5)
        val reopened =
            HourglassViewModel(hourglass, TestSettingsRepository(), TimeSource(clock), TestAnalyticsTracker())
        assertEquals(HourglassPhase.Running, reopened.state.value.phase)
    }

    @Test
    fun notificationsAreAskedForOnlyOnce() = runTest {
        viewModel.onIntent(HourglassIntent.TurnOver)
        assertEquals(HourglassSideEffect.AskForNotifications, viewModel.sideEffect.first())
        assertFalse(hourglass.askedForNotifications)
        viewModel.onIntent(HourglassIntent.AnswerNotifications)
        assertTrue(hourglass.askedForNotifications)
    }
}
