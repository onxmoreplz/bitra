package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.feature.diary.DiaryFeedViewModel.Companion.PAGE_SIZE
import com.habittracker.bitra.feature.diary.navigation.BOOK_ARG
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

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
        viewModel = DiaryFeedViewModel(repository, SavedStateHandle())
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
    fun aShelvedBookShowsOnlyThatHalf() {
        repository.today = LocalDate.parse("2027-01-12")
        repository.entries.value = entries(PAGE_SIZE)
        val shelved = DiaryFeedViewModel(repository, SavedStateHandle(mapOf(BOOK_ARG to "20262"))).state.value
        assertEquals(DiaryHalf(2026, 2), shelved.book)
        assertEquals(LocalDate.parse("2026-12-31"), shelved.entries.first().date)
        assertEquals(PAGE_SIZE - repository.today.dayOfMonth, shelved.entries.size)
    }

    @Test
    fun exactlyOnePageHasNothingMore() {
        repository.entries.value = entries(PAGE_SIZE)
        assertFalse(viewModel.state.value.hasMore)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun searchingShowsOnlyMatchingEntriesAndClearingShowsAllAgain() = runTest {
        viewModel.onIntent(DiaryFeedIntent.Search("글 24"))
        advanceUntilIdle()
        assertEquals(listOf("글 24"), viewModel.state.value.entries.map { it.body })
        viewModel.onIntent(DiaryFeedIntent.Search(""))
        advanceUntilIdle()
        assertEquals(PAGE_SIZE, viewModel.state.value.entries.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun searchStaysClosedUntilAskedForAndClosingShowsAllAgain() = runTest {
        assertFalse(viewModel.state.value.isSearchOpen)
        viewModel.onIntent(DiaryFeedIntent.ToggleSearch)
        assertTrue(viewModel.state.value.isSearchOpen)
        viewModel.onIntent(DiaryFeedIntent.Search("글 24"))
        advanceUntilIdle()
        viewModel.onIntent(DiaryFeedIntent.ToggleSearch)
        advanceUntilIdle()
        val closed = viewModel.state.value
        assertFalse(closed.isSearchOpen)
        assertEquals("", closed.query)
        assertEquals(PAGE_SIZE, closed.entries.size)
    }

    @Test
    fun aYearAgoTodayComesBeforeAMonthAgo() {
        val written = Instant.parse("2026-12-11T09:00:00Z")
        val month = DiaryEntry(repository.today.minusMonths(1), "한 달 전", written)
        val year = DiaryEntry(repository.today.minusYears(1), "일 년 전", written)
        repository.entries.value = listOf(month)
        assertEquals(DiaryMemory(DiaryMemory.Since.Month, month), viewModel.state.value.memory)
        repository.entries.value = listOf(month, year)
        assertEquals(DiaryMemory(DiaryMemory.Since.Year, year), viewModel.state.value.memory)
    }

    @Test
    fun foundTextStartsNearTheMatchWhenItIsFarIntoTheEntry() {
        val far = "가".repeat(200) + "바다" + "나".repeat(10)
        val shown = foundText(far, "바다")
        assertTrue(shown.text.startsWith("…"))
        assertEquals("바다", shown.spanStyles.single().let { shown.text.substring(it.start, it.end) })
        assertEquals("짧은 글", foundText("짧은 글", "").text)
    }

    @Test
    fun tappingAnEntryOpensThatDay() = runTest {
        val date = repository.today.minusDays(3)
        viewModel.onIntent(DiaryFeedIntent.OpenEntry(date))
        assertEquals(DiaryFeedSideEffect.NavigateToEntry(date), viewModel.sideEffect.first())
    }
}
