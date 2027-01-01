package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAnalyticsTracker
import com.habittracker.bitra.core.testing.repository.TestDiaryGoalRepository
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.feature.diary.navigation.BOOK_ARG
import com.habittracker.bitra.feature.diary.navigation.DATE_ARG
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 자정을 넘긴 밤, 앞뒤 글로 넘기기, 되돌리기, 실수로 지운 글. */
class DiaryNightAndPagesTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = TestDiaryRepository(today = LocalDate.parse("2026-12-12"))
    private val today = repository.today
    private val yesterday = today.minusDays(1)

    private fun entry(date: LocalDate, body: String) = DiaryEntry(date, body, Instant.parse("2026-12-11T09:00:00Z"))

    private fun list(shelved: DiaryHalf? = null) = DiaryListViewModel(
        repository,
        TestDiaryGoalRepository(),
        DiaryLockSession(),
        if (shelved == null) SavedStateHandle() else SavedStateHandle(mapOf(BOOK_ARG to shelved.key)),
    )

    private fun editor(date: LocalDate) =
        DiaryEditorViewModel(SavedStateHandle(mapOf(DATE_ARG to date.toString())), repository, TestAnalyticsTracker())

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
    fun theNewHalfStartsANewBookOnceTheNightIsOver() {
        repository.today = LocalDate.parse("2027-01-01")
        repository.time = LocalTime.of(1, 0)
        val night = list().state.value
        assertEquals(LocalDate.parse("2026-12-31"), night.selected)
        assertEquals(DiaryHalf(2026, 2), night.book)
        assertTrue(night.canGoNext)

        repository.time = LocalTime.of(8, 0)
        val morning = list().state.value
        assertEquals(DiaryHalf(2027, 1), morning.book)
        assertEquals(repository.today, morning.selected)
        assertFalse(morning.canGoPrevious)
    }

    @Test
    fun whenTheDayTurnsWhileTheListIsOpenTheNewDayIsChosen() {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.PreviousMonth)
        repository.today = today.plusDays(1)
        // 날이 바뀌면 저장소가 글을 다시 흘려보낸다
        repository.entries.value = listOf(entry(yesterday, "어제"))
        assertEquals(today.plusDays(1), viewModel.state.value.selected)
        assertEquals(YearMonth.from(today), viewModel.state.value.month)
    }

    @Test
    fun aShelvedBookOpensAtItsLastEntryAndEndsInDecember() {
        repository.today = LocalDate.parse("2027-02-03")
        repository.entries.value = listOf(entry(repository.today, "올해"), entry(yesterday, "지난해"))
        val viewModel = list(shelved = DiaryHalf(2026, 2))
        assertEquals(yesterday, viewModel.state.value.selected)
        assertFalse(viewModel.state.value.canGoNext)
        repository.today = repository.today.plusDays(1)
        viewModel.onIntent(DiaryListIntent.Return)
        assertEquals(yesterday, viewModel.state.value.selected)
        repeat(MONTHS_IN_BOOK) { viewModel.onIntent(DiaryListIntent.PreviousMonth) }
        assertEquals(YearMonth.of(2026, 7), viewModel.state.value.month)
    }

    @Test
    fun theTimeIsShownOnlyWhenTheEntryWasWrittenOnItsOwnDay() {
        repository.entries.value = listOf(
            entry(yesterday, "그날 쓴 글"),
            entry(yesterday.minusDays(1), "하루 늦게 쓴 글"),
        )
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.SelectDate(yesterday))
        assertEquals(LocalTime.of(9, 0), viewModel.state.value.writtenAt?.toLocalTime())
        viewModel.onIntent(DiaryListIntent.SelectDate(yesterday.minusDays(1)))
        assertNull(viewModel.state.value.writtenAt)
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
        viewModel.onIntent(DiaryEditorIntent.AskRevert)
        viewModel.onIntent(DiaryEditorIntent.Confirm)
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
        viewModel.onIntent(DiaryEditorIntent.Confirm)
        assertEquals(listOf(today to ""), repository.saved)
    }

    private companion object {
        const val MONTHS_IN_BOOK = 12
    }
}
