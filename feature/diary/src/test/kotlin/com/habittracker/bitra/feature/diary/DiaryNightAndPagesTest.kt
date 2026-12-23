package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestDiaryGoalRepository
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.feature.diary.navigation.DATE_ARG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** 자정을 넘긴 밤, 앞뒤 글로 넘기기, 되돌리기, 실수로 지운 글. */
class DiaryNightAndPagesTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = TestDiaryRepository(today = LocalDate.parse("2026-12-12"))
    private val today = repository.today
    private val yesterday = today.minusDays(1)

    private fun entry(date: LocalDate, body: String) = DiaryEntry(date, body, Instant.parse("2026-12-11T09:00:00Z"))

    private fun list() = DiaryListViewModel(repository, TestDiaryGoalRepository(), DiaryLockSession())

    private fun editor(date: LocalDate) =
        DiaryEditorViewModel(SavedStateHandle(mapOf(DATE_ARG to date.toString())), repository)

    @Test
    fun afterMidnightTheUnwrittenYesterdayIsChosenFirst() {
        repository.time = LocalTime.of(0, 40)
        assertEquals(yesterday, list().state.value.selected)
        repository.time = LocalTime.of(4, 0)
        assertEquals(today, list().state.value.selected)
    }

    @Test
    fun afterMidnightTodayIsChosenWhenYesterdayIsAlreadyWritten() {
        repository.time = LocalTime.of(0, 40)
        repository.entries.value = listOf(entry(yesterday, "어제"))
        assertEquals(today, list().state.value.selected)
    }

    @Test
    fun comingBackOnANewDayMovesToThatDayButOnTheSameDayNothingMoves() {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.SelectDate(yesterday))
        viewModel.onIntent(DiaryListIntent.Return)
        assertEquals(yesterday, viewModel.state.value.selected)
        repository.today = today.plusDays(1)
        viewModel.onIntent(DiaryListIntent.Return)
        assertEquals(today.plusDays(1), viewModel.state.value.selected)
    }

    @Test
    fun turningPagesSkipsDaysWithoutAnEntry() {
        repository.entries.value = listOf(entry(today, "오늘"), entry(today.minusDays(5), "닷새 전"))
        val viewModel = editor(today)
        assertNull(viewModel.state.value.newer)
        viewModel.onIntent(DiaryEditorIntent.TurnToOlder)
        assertEquals("닷새 전", viewModel.state.value.text)
        assertFalse(viewModel.state.value.isEditing)
        assertNull(viewModel.state.value.older)
        viewModel.onIntent(DiaryEditorIntent.TurnToNewer)
        assertEquals(today, viewModel.state.value.date)
    }

    @Test
    fun pagesDoNotTurnWhileWriting() {
        repository.entries.value = listOf(entry(today, "오늘"), entry(yesterday, "어제"))
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.StartEditing)
        viewModel.onIntent(DiaryEditorIntent.TurnToOlder)
        assertEquals(today, viewModel.state.value.date)
    }

    @Test
    fun revertingPutsTheEarlierTextBack() {
        repository.entries.value = listOf(entry(today, "처음 글"))
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.StartEditing)
        viewModel.onIntent(DiaryEditorIntent.ChangeText("망친 글"))
        viewModel.onIntent(DiaryEditorIntent.Flush)
        viewModel.onIntent(DiaryEditorIntent.Finish)
        viewModel.onIntent(DiaryEditorIntent.Revert)
        assertEquals("처음 글", viewModel.state.value.text)
        assertFalse(viewModel.state.value.isEditing)
        assertEquals(today to "처음 글", repository.saved.last())
    }

    @Test
    fun anErasedEntryIsNotSavedUntilConfirmed() {
        repository.entries.value = listOf(entry(today, "소중한 하루"))
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.StartEditing)
        viewModel.onIntent(DiaryEditorIntent.ChangeText(""))
        viewModel.onIntent(DiaryEditorIntent.Flush)
        assertTrue(repository.saved.isEmpty())
        viewModel.onIntent(DiaryEditorIntent.Finish)
        assertTrue(viewModel.state.value.isErased)
        viewModel.onIntent(DiaryEditorIntent.ConfirmFinish)
        assertEquals(listOf(today to ""), repository.saved)
    }
}
