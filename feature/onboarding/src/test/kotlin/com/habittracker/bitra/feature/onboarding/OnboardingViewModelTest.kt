package com.habittracker.bitra.feature.onboarding

import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestHabitRepository
import com.habittracker.bitra.core.testing.repository.TestOnboardingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = TestHabitRepository()
    private val onboarding = TestOnboardingRepository()
    private val timeSource = TimeSource(Clock.fixed(Instant.parse("2026-12-03T00:00:00Z"), ZoneOffset.UTC))
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setUp() {
        viewModel = OnboardingViewModel(habits, onboarding, timeSource)
    }

    @Test
    fun startJarCreatesTheFirstHabitAndOpensIt() = runTest {
        viewModel.onIntent(OnboardingIntent.Next)
        viewModel.onIntent(OnboardingIntent.Next)
        viewModel.onIntent(OnboardingIntent.EditHabitName("  Read  "))
        viewModel.onIntent(OnboardingIntent.StartJar)
        assertEquals(OnboardingSideEffect.OpenHabit("habit-1"), viewModel.sideEffect.first())
        val draft = habits.createdDrafts.single()
        assertEquals("Read", draft.title)
        assertEquals(LocalDate.of(2026, 12, 3), draft.startDate)
        assertEquals(BeadStyle.ALTERNATING, draft.beadStyle)
        assertTrue(onboarding.completed)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun blockedCreationStillFinishesOnboardingAndOpensTheList() = runTest {
        habits.creation = HabitCreation.NeedsSignIn
        viewModel.onIntent(OnboardingIntent.PickSuggestion("Stretch"))
        viewModel.onIntent(OnboardingIntent.StartJar)
        assertEquals(OnboardingSideEffect.OpenHabitList, viewModel.sideEffect.first())
        assertTrue(onboarding.completed)
    }

    @Test
    fun startJarWithoutANameDoesNothing() {
        viewModel.onIntent(OnboardingIntent.StartJar)
        assertTrue(habits.createdDrafts.isEmpty())
        assertFalse(onboarding.completed)
    }
}
