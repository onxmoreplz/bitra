package com.habittracker.bitra.feature.habitdetail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class BoardMonthReducerTest {

    private val today = LocalDate.of(2026, 12, 8)
    private val start = LocalDate.of(2026, 10, 15)
    private val counts = mapOf(
        LocalDate.of(2026, 10, 20) to 1,
        LocalDate.of(2026, 11, 3) to 2,
        LocalDate.of(2026, 11, 9) to 1,
        today to 1,
    )
    private val board = HabitDetailState(
        isLoading = false,
        today = today,
        startDate = start,
        beadsByDay = counts,
        boardYear = 2026,
    )

    private fun reduce(state: HabitDetailState, intent: HabitDetailIntent) = HabitDetailReducer.reduce(state, intent)

    @Test
    fun switchingToMonthShowsTheMonthOfTheSelectedDay() {
        val state = board.copy(selectedBoardDay = LocalDate.of(2026, 11, 3))
        assertEquals(11, reduce(state, HabitDetailIntent.ChooseBoardView(monthly = true)).boardMonth)
    }

    @Test
    fun switchingToMonthWithoutASelectedDayShowsThisMonth() {
        assertEquals(12, reduce(board, HabitDetailIntent.ChooseBoardView(monthly = true)).boardMonth)
    }

    @Test
    fun switchingBackToYearKeepsTheSelectedDay() {
        val monthly = board.copy(boardMonth = 11, selectedBoardDay = LocalDate.of(2026, 11, 3))
        val year = reduce(monthly, HabitDetailIntent.ChooseBoardView(monthly = false))
        assertNull(year.boardMonth)
        assertEquals(LocalDate.of(2026, 11, 3), year.selectedBoardDay)
    }

    @Test
    fun previousMonthSelectsTheLastBeadDayOfThatMonth() {
        val state = reduce(board.copy(boardMonth = 12), HabitDetailIntent.ShowPreviousMonth)
        assertEquals(11, state.boardMonth)
        assertEquals(LocalDate.of(2026, 11, 9), state.selectedBoardDay)
    }

    @Test
    fun monthsStopAtTheStartMonthAndThisMonth() {
        var state = board.copy(boardMonth = 12)
        repeat(5) { state = reduce(state, HabitDetailIntent.ShowPreviousMonth) }
        assertEquals(10, state.boardMonth)
        repeat(5) { state = reduce(state, HabitDetailIntent.ShowNextMonth) }
        assertEquals(12, state.boardMonth)
    }

    @Test
    fun movingAcrossNewYearChangesTheYearToo() {
        val state = board.copy(
            boardYear = 2026,
            boardMonth = 1,
            startDate = LocalDate.of(2025, 11, 1),
            beadsByDay = counts + (LocalDate.of(2025, 12, 31) to 1),
        )
        val moved = reduce(state, HabitDetailIntent.ShowPreviousMonth)
        assertEquals(2025, moved.boardYear)
        assertEquals(12, moved.boardMonth)
    }

    @Test
    fun monthStatsCountOnlyThatMonth() {
        val stats = board.copy(boardMonth = 11).boardStats
        assertEquals(3, stats.beads)
        assertEquals(2, stats.days)
    }

    @Test
    fun closingTheBoardForgetsTheMonth() {
        val closed = reduce(board.copy(boardMonth = 11), HabitDetailIntent.CloseYearBoard)
        assertNull(closed.boardYear)
        assertNull(closed.boardMonth)
    }

    @Test
    fun weeksStartOnTheGivenDayAndPadWithEmptyCells() {
        // 2026-12-01 은 화요일
        val sunday = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertEquals(5, sunday.size)
        assertEquals(listOf(null, null, LocalDate.of(2026, 12, 1)), sunday.first().take(3))
        val monday = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 12, 1), monday.first()[1])
        assertEquals(7, monday.last().size)
        assertEquals(31, monday.flatten().count { it != null })
    }
}
