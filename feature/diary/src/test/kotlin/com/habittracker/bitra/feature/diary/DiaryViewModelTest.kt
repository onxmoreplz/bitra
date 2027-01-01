package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryGoals
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAnalyticsTracker
import com.habittracker.bitra.core.testing.repository.TestDiaryGoalRepository
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.feature.diary.navigation.BOOK_ARG
import com.habittracker.bitra.feature.diary.navigation.DATE_ARG
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DiaryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = TestDiaryRepository(today = LocalDate.parse("2026-12-12"))
    private val today = repository.today
    private val yesterday = today.minusDays(1)

    private fun entry(date: LocalDate, body: String) = DiaryEntry(date, body, Instant.parse("2026-12-11T09:00:00Z"))

    private fun editor(date: LocalDate) =
        DiaryEditorViewModel(SavedStateHandle(mapOf(DATE_ARG to date.toString())), repository, TestAnalyticsTracker())

    private val goals = TestDiaryGoalRepository()

    private fun list() = DiaryListViewModel(repository, goals, DiaryLockSession(), SavedStateHandle())

    @Test
    fun listStartsOnTodaysMonthWithTodaySelected() {
        repository.entries.value = listOf(entry(today, "오늘"), entry(yesterday, "어제"))
        val state = list().state.value
        assertFalse(state.isLoading)
        assertEquals(YearMonth.from(today), state.month)
        assertEquals(today, state.selected)
        assertEquals("오늘", state.selectedEntry?.body)
    }

    @Test
    fun selectingADayShowsThatDaysEntryOrNone() {
        repository.entries.value = listOf(entry(yesterday, "어제"))
        val viewModel = list()
        assertEquals(null, viewModel.state.value.selectedEntry)
        viewModel.onIntent(DiaryListIntent.SelectDate(yesterday))
        assertEquals("어제", viewModel.state.value.selectedEntry?.body)
    }

    /** 펼친 화면의 왼쪽 쪽에는 달력이 보여 주는 달의 글만 최근 날짜부터 적힌다. */
    @Test
    fun theOpenBookListsOnlyTheMonthOnTheCalendar() {
        val lastMonth = entry(today.minusMonths(1), "지난달")
        repository.entries.value = listOf(entry(today, "오늘"), entry(yesterday, "어제"), lastMonth)
        val viewModel = list()
        assertEquals(listOf(today, yesterday), viewModel.state.value.monthEntries.map { it.date })
        viewModel.onIntent(DiaryListIntent.PreviousMonth)
        assertEquals(listOf(lastMonth), viewModel.state.value.monthEntries)
    }

    @Test
    fun aDayThatCannotBeWrittenOpensOnlyWhenItHasAnEntry() {
        val before = DiaryEntry.FIRST_DATE.minusDays(1)
        val state = DiaryListState(today = today, selected = before)
        assertFalse(state.canOpenSelected)
        assertTrue(state.copy(entries = listOf(entry(before, "옛 글"))).canOpenSelected)
        assertTrue(state.copy(selected = today).canOpenSelected)
    }

    @Test
    fun futureDaysCannotBeSelected() {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.SelectDate(today.plusDays(1)))
        assertEquals(today, viewModel.state.value.selected)
    }

    @Test
    fun monthNavigationStopsAtTheFirstMonthOfTheBookAndThisMonth() {
        repository.entries.value = listOf(entry(today.minusMonths(1), "지난달"))
        val viewModel = list()
        assertFalse(viewModel.state.value.canGoNext)
        viewModel.onIntent(DiaryListIntent.NextMonth)
        assertEquals(YearMonth.from(today), viewModel.state.value.month)
        viewModel.onIntent(DiaryListIntent.PreviousMonth)
        assertEquals(YearMonth.from(today.minusMonths(1)), viewModel.state.value.month)
        // 지난달로 넘기면 그 달의 마지막 글이 골라진다
        assertEquals(today.minusMonths(1), viewModel.state.value.selected)
        // 이 권의 첫 달(하반기는 7월)까지는 글이 없는 달도 넘긴다
        repeat(MONTHS_BACK_TO_JULY) { viewModel.onIntent(DiaryListIntent.PreviousMonth) }
        assertEquals(YearMonth.of(2026, 7), viewModel.state.value.month)
        assertFalse(viewModel.state.value.canGoPrevious)
        viewModel.onIntent(DiaryListIntent.PreviousMonth)
        assertEquals(YearMonth.of(2026, 7), viewModel.state.value.month)
    }

    @Test
    fun seeAllFromAShelvedBookStaysInThatBook() = runTest {
        val handle = SavedStateHandle(mapOf(BOOK_ARG to 20261))
        val viewModel = DiaryListViewModel(repository, goals, DiaryLockSession(), handle)
        viewModel.onIntent(DiaryListIntent.OpenFeed)
        assertEquals(DiaryListSideEffect.NavigateToFeed(DiaryHalf(2026, 1)), viewModel.sideEffect.first())
    }

    @Test
    fun movingBackToThisMonthSelectsToday() {
        repository.entries.value = listOf(entry(today.minusMonths(1), "지난달"))
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.PreviousMonth)
        viewModel.onIntent(DiaryListIntent.NextMonth)
        assertEquals(today, viewModel.state.value.selected)
    }

    @Test
    fun editingTheMonthGoalStartsFromTheSavedTextAndSavesIt() {
        goals.setMonthly(YearMonth.from(today), "매일 단단해지기")
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.EditGoal)
        assertEquals("매일 단단해지기", viewModel.state.value.goalEdit?.text)
        viewModel.onIntent(DiaryListIntent.ChangeGoalText("꾸준히 살기"))
        viewModel.onIntent(DiaryListIntent.SaveGoal)
        assertEquals(null, viewModel.state.value.goalEdit)
        assertEquals("꾸준히 살기", viewModel.state.value.monthGoal)
    }

    @Test
    fun monthlyGoalIsKeptPerMonth() {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.EditGoal)
        viewModel.onIntent(DiaryListIntent.ChangeGoalText("12월에는 매일 일기"))
        viewModel.onIntent(DiaryListIntent.SaveGoal)
        assertEquals("12월에는 매일 일기", viewModel.state.value.monthGoal)
        repository.entries.value = listOf(entry(today.minusMonths(1), "지난달"))
        viewModel.onIntent(DiaryListIntent.PreviousMonth)
        assertEquals("", viewModel.state.value.monthGoal)
    }

    @Test
    fun dismissingTheGoalWindowSavesNothingAndEmptyTextClearsAGoal() {
        goals.setMonthly(YearMonth.from(today), "옛 목표")
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.EditGoal)
        viewModel.onIntent(DiaryListIntent.ChangeGoalText("바뀐 글"))
        viewModel.onIntent(DiaryListIntent.DismissGoalEdit)
        assertEquals("옛 목표", viewModel.state.value.monthGoal)
        viewModel.onIntent(DiaryListIntent.EditGoal)
        viewModel.onIntent(DiaryListIntent.ChangeGoalText("  "))
        viewModel.onIntent(DiaryListIntent.SaveGoal)
        assertEquals("", viewModel.state.value.monthGoal)
    }

    @Test
    fun goalTextIsClippedToTheLimit() {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.EditGoal)
        viewModel.onIntent(DiaryListIntent.ChangeGoalText("가".repeat(DiaryGoals.MAX_LENGTH + 10)))
        assertEquals(DiaryGoals.MAX_LENGTH, viewModel.state.value.goalEdit?.text?.length)
    }

    @Test
    fun theButtonOpensTodaysEntryRightAfterEntering() = runTest {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.OpenSelected)
        assertEquals(DiaryListSideEffect.NavigateToEntry(today), viewModel.sideEffect.first())
    }

    @Test
    fun openSelectedNavigatesToAWrittenDay() = runTest {
        repository.entries.value = listOf(entry(yesterday, "어제"))
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.SelectDate(yesterday))
        viewModel.onIntent(DiaryListIntent.OpenSelected)
        assertEquals(DiaryListSideEffect.NavigateToEntry(yesterday), viewModel.sideEffect.first())
    }

    @Test
    fun openSelectedOnAnEmptyPastDayOpensItForWriting() = runTest {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.SelectDate(yesterday))
        viewModel.onIntent(DiaryListIntent.OpenSelected)
        assertEquals(DiaryListSideEffect.NavigateToEntry(yesterday), viewModel.sideEffect.first())
    }

    @Test
    fun seeAllOpensTheFeed() = runTest {
        val viewModel = list()
        viewModel.onIntent(DiaryListIntent.OpenFeed)
        assertEquals(DiaryListSideEffect.NavigateToFeed(book = null), viewModel.sideEffect.first())
    }

    @Test
    fun weeksStartOnTheGivenDayAndPadWithEmptyCells() {
        // 2026-12-01 은 화요일
        val monday = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(listOf(null, LocalDate.of(2026, 12, 1)), monday.first().take(2))
        assertTrue(monday.all { it.size == 7 })
        val sunday = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertEquals(listOf(null, null, LocalDate.of(2026, 12, 1)), sunday.first().take(3))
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
    fun pastDaysCanBeWrittenAndSaved() = runTest {
        repository.entries.value = listOf(entry(yesterday, "어제 글"))
        val viewModel = editor(yesterday)
        assertTrue(viewModel.state.value.canEdit)
        viewModel.onIntent(DiaryEditorIntent.ChangeText("고쳐 쓰기"))
        viewModel.onIntent(DiaryEditorIntent.Flush)
        assertEquals(listOf(yesterday to "고쳐 쓰기"), repository.saved)
    }

    @Test
    fun daysBeforeTheDiaryStartAreReadOnlyAndIgnoreTyping() {
        val viewModel = editor(DiaryEntry.FIRST_DATE.minusDays(1))
        viewModel.onIntent(DiaryEditorIntent.ChangeText("쓰기"))
        viewModel.onIntent(DiaryEditorIntent.Flush)
        assertFalse(viewModel.state.value.canEdit)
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

    @Test
    fun aWrittenDayOpensForReadingAndAnEmptyDayForWriting() {
        repository.entries.value = listOf(entry(yesterday, "어제 글"))
        assertFalse(editor(yesterday).state.value.isEditing)
        assertTrue(editor(today).state.value.isEditing)
    }

    @Test
    fun startEditingWorksOnlyOnDaysThatCanBeWritten() {
        repository.entries.value = listOf(entry(yesterday, "어제 글"))
        val viewModel = editor(yesterday)
        viewModel.onIntent(DiaryEditorIntent.StartEditing)
        assertTrue(viewModel.state.value.isEditing)
        val tooEarly = editor(DiaryEntry.FIRST_DATE.minusDays(1))
        tooEarly.onIntent(DiaryEditorIntent.StartEditing)
        assertFalse(tooEarly.state.value.isEditing)
    }

    @Test
    fun finishingSavesAtOnceWithoutAskingAndReturnsToReading() {
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.ChangeText("새 글"))
        viewModel.onIntent(DiaryEditorIntent.Finish)
        assertEquals(null, viewModel.state.value.question)
        assertFalse(viewModel.state.value.isEditing)
        assertEquals(listOf(today to "새 글"), repository.saved)
    }

    @Test
    fun leavingWithChangesSavesAndClosesWithoutAsking() = runTest {
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.ChangeText("새 글"))
        viewModel.onIntent(DiaryEditorIntent.Leave)
        assertEquals(null, viewModel.state.value.question)
        assertEquals(DiaryEditorSideEffect.Close, viewModel.sideEffect.first())
        assertEquals(listOf(today to "새 글"), repository.saved)
    }

    @Test
    fun leavingAnErasedEntryAsksFirstThenDeletesAndCloses() = runTest {
        repository.entries.value = listOf(entry(yesterday, "어제 글"))
        val viewModel = editor(yesterday)
        viewModel.onIntent(DiaryEditorIntent.StartEditing)
        viewModel.onIntent(DiaryEditorIntent.ChangeText(""))
        viewModel.onIntent(DiaryEditorIntent.Leave)
        assertEquals(DiaryQuestion.EraseAndClose, viewModel.state.value.question)
        assertTrue(repository.saved.isEmpty())
        viewModel.onIntent(DiaryEditorIntent.Confirm)
        assertEquals(DiaryEditorSideEffect.Close, viewModel.sideEffect.first())
        assertEquals(listOf(yesterday to ""), repository.saved)
    }

    @Test
    fun keepWritingClosesTheQuestionAndStaysInEditing() {
        repository.entries.value = listOf(entry(yesterday, "어제 글"))
        val viewModel = editor(yesterday)
        viewModel.onIntent(DiaryEditorIntent.StartEditing)
        viewModel.onIntent(DiaryEditorIntent.ChangeText("고친 글"))
        viewModel.onIntent(DiaryEditorIntent.AskRevert)
        assertEquals(DiaryQuestion.Revert, viewModel.state.value.question)
        viewModel.onIntent(DiaryEditorIntent.KeepWriting)
        assertEquals(null, viewModel.state.value.question)
        assertTrue(viewModel.state.value.isEditing)
        assertEquals("고친 글", viewModel.state.value.text)
    }

    @Test
    fun leavingWithoutChangesClosesAtOnce() = runTest {
        val viewModel = editor(today)
        viewModel.onIntent(DiaryEditorIntent.Leave)
        assertEquals(DiaryEditorSideEffect.Close, viewModel.sideEffect.first())
    }

    private companion object {
        /** 2026-12 에서 2026-01 까지 넘기는 횟수보다 넉넉한 값 */
        const val MONTHS_BACK_TO_JULY = 20
    }
}
