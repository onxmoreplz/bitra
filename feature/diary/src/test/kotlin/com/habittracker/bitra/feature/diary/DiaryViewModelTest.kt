package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.feature.diary.navigation.DATE_ARG
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DiaryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = TestDiaryRepository(today = LocalDate.parse("2026-12-12"))
    private val today = repository.today
    private val yesterday = today.minusDays(1)

    private fun entry(date: LocalDate, body: String) = DiaryEntry(date, body, Instant.parse("2026-12-11T09:00:00Z"))

    private fun editor(date: LocalDate) =
        DiaryEditorViewModel(SavedStateHandle(mapOf(DATE_ARG to date.toString())), repository)

    @Test
    fun listShowsTodayAndPastEntriesNewestFirst() {
        val older = yesterday.minusDays(2)
        repository.entries.value = listOf(entry(older, "옛날"), entry(today, "오늘"), entry(yesterday, "어제"))
        val state = DiaryListViewModel(repository).state.value
        assertFalse(state.isLoading)
        assertEquals("오늘", state.todayEntry?.body)
        assertEquals(listOf(yesterday, yesterday.minusDays(2)), state.pastEntries.map { it.date })
    }

    @Test
    fun listWithoutTodayEntryHasNoTodayCardText() {
        repository.entries.value = listOf(entry(yesterday, "어제"))
        assertEquals(null, DiaryListViewModel(repository).state.value.todayEntry)
    }

    @Test
    fun openTodayNavigatesToTodaysEntry() = runTest {
        val viewModel = DiaryListViewModel(repository)
        viewModel.onIntent(DiaryListIntent.OpenToday)
        assertEquals(DiaryListSideEffect.NavigateToEntry(today), viewModel.sideEffect.first())
    }

    @Test
    fun openEntryNavigatesToThatDay() = runTest {
        val viewModel = DiaryListViewModel(repository)
        viewModel.onIntent(DiaryListIntent.OpenEntry(yesterday))
        assertEquals(DiaryListSideEffect.NavigateToEntry(yesterday), viewModel.sideEffect.first())
    }

    @Test
    fun editorLoadsTheSavedTextAndAllowsEditingToday() {
        repository.entries.value = listOf(entry(today, "쓰던 글"))
        val state = editor(today).state.value
        assertEquals("쓰던 글", state.text)
        assertTrue(state.canEdit)
        assertFalse(state.isLoading)
    }

    @Test
    fun pastEntriesAreReadOnlyAndIgnoreTyping() {
        repository.entries.value = listOf(entry(yesterday, "어제 글"))
        val viewModel = editor(yesterday)
        viewModel.onIntent(DiaryEditorIntent.ChangeText("고쳐 쓰기"))
        viewModel.onIntent(DiaryEditorIntent.Flush)
        assertFalse(viewModel.state.value.canEdit)
        assertEquals("어제 글", viewModel.state.value.text)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun typingMarksUnsavedAndFlushSavesAtOnce() = runTest {
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.ChangeText("새 글"))
        assertFalse(viewModel.state.value.saved)
        viewModel.onIntent(DiaryEditorIntent.Flush)
        assertTrue(viewModel.state.value.saved)
        assertEquals(listOf(today to "새 글"), repository.saved)
    }

    @Test
    fun flushWithoutChangesWritesNothing() {
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.Flush)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun anotherDayOpenedFromAnOldLinkIsReadOnlyEvenIfItIsInTheFuture() {
        val viewModel = editor(today.plusDays(1))
        assertFalse(viewModel.state.value.canEdit)
    }
}
