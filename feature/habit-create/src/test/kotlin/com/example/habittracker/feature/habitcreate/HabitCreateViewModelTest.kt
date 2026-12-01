package com.example.habittracker.feature.habitcreate

import com.example.habittracker.core.data.time.TimeSource
import com.example.habittracker.core.domain.HabitCreation
import com.example.habittracker.core.testing.MainDispatcherRule
import com.example.habittracker.core.testing.repository.TestHabitRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class HabitCreateViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = TestHabitRepository()
    private val timeSource = TimeSource(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC))
    private lateinit var viewModel: HabitCreateViewModel

    // 지금은 init에서 코루틴을 시작하지 않지만, 시작하게 되면 같은 문제가 생기므로 Rule 적용 뒤에 만든다
    @Before
    fun setUp() {
        viewModel = HabitCreateViewModel(habits, timeSource)
    }

    @Test
    fun submitSavesTrimmedDraftAndNavigatesToDetail() = runTest {
        viewModel.onIntent(HabitCreateIntent.EditTitle("독서"))
        viewModel.onIntent(HabitCreateIntent.Submit)
        assertEquals(HabitCreateSideEffect.NavigateToDetail("habit-1"), viewModel.sideEffect.first())
        assertEquals("독서", habits.createdDrafts.single().title)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun submitAsGuestWithAHabitAsksToSignIn() = runTest {
        habits.creation = HabitCreation.NeedsSignIn
        viewModel.onIntent(HabitCreateIntent.EditTitle("독서"))
        viewModel.onIntent(HabitCreateIntent.Submit)
        assertEquals(HabitCreateSideEffect.ShowSignInRequired, viewModel.sideEffect.first())
        assertEquals(0, habits.createdDrafts.size)
    }

    @Test
    fun startDateIsToday() {
        assertEquals(java.time.LocalDate.of(2026, 12, 1), viewModel.state.value.startDate)
    }
}
