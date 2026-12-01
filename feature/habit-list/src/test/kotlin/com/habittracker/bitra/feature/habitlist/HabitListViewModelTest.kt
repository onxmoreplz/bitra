package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestBeadRepository
import com.habittracker.bitra.core.testing.repository.TestHabitRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HabitListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = TestHabitRepository()
    private lateinit var viewModel: HabitListViewModel

    // 필드 초기화로 만들면 MainDispatcherRule이 적용되기 전에 init의 viewModelScope(Main)가 실행된다
    @Before
    fun setUp() {
        viewModel = HabitListViewModel(habits, TestBeadRepository())
    }

    @Test
    fun openHabitNavigatesToItsDetail() = runTest {
        viewModel.onIntent(HabitListIntent.OpenHabit("h1"))
        assertEquals(HabitListSideEffect.NavigateToDetail("h1"), viewModel.sideEffect.first())
    }

    @Test
    fun createHabitNavigatesWhenAllowed() = runTest {
        viewModel.onIntent(HabitListIntent.CreateHabit)
        assertEquals(HabitListSideEffect.NavigateToCreate, viewModel.sideEffect.first())
    }

    @Test
    fun createHabitAsksGuestToSignIn() = runTest {
        habits.creation = HabitCreation.NeedsSignIn
        viewModel.onIntent(HabitListIntent.CreateHabit)
        assertEquals(HabitListSideEffect.ShowSignInRequired, viewModel.sideEffect.first())
    }
}
