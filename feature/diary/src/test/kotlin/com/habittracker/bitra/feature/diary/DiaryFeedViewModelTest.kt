package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.feature.diary.DiaryFeedViewModel.Companion.PAGE_SIZE
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DiaryFeedViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = TestDiaryRepository(today = LocalDate.parse("2026-12-12"))
    private lateinit var viewModel: DiaryFeedViewModel

    private fun entries(count: Int) = List(count) { index ->
        DiaryEntry(repository.today.minusDays(index.toLong()), "글 $index", Instant.parse("2026-12-11T09:00:00Z"))
    }

    @Before
    fun setUp() {
        repository.entries.value = entries(PAGE_SIZE + 5)
        viewModel = DiaryFeedViewModel(repository)
    }

    @Test
    fun startsWithTheNewestPage() {
        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(PAGE_SIZE, state.entries.size)
        assertEquals(repository.today, state.entries.first().date)
        assertTrue(state.hasMore)
    }

    @Test
    fun nearTheEndTheNextPageIsAddedUntilNothingIsLeft() {
        viewModel.onIntent(DiaryFeedIntent.ScrollNearEnd)
        assertEquals(PAGE_SIZE + 5, viewModel.state.value.entries.size)
        assertFalse(viewModel.state.value.hasMore)
        viewModel.onIntent(DiaryFeedIntent.ScrollNearEnd)
        assertEquals(PAGE_SIZE + 5, viewModel.state.value.entries.size)
    }

    @Test
    fun exactlyOnePageHasNothingMore() {
        repository.entries.value = entries(PAGE_SIZE)
        assertFalse(viewModel.state.value.hasMore)
    }

    @Test
    fun tappingAnEntryOpensThatDay() = runTest {
        val date = repository.today.minusDays(3)
        viewModel.onIntent(DiaryFeedIntent.OpenEntry(date))
        assertEquals(DiaryFeedSideEffect.NavigateToEntry(date), viewModel.sideEffect.first())
    }
}
