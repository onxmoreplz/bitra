package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.data.repository.ScheduleDraft
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestScheduleRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class CalendarViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val repository = TestScheduleRepository(today)
    private lateinit var viewModel: CalendarViewModel

    @Before
    fun setUp() {
        viewModel = CalendarViewModel(repository)
    }

    private val state get() = viewModel.state.value

    private fun send(vararg intents: CalendarIntent) = intents.forEach(viewModel::onIntent)

    @Test
    fun opensOnTodayInThisMonth() = runTest {
        assertEquals(YearMonth.of(2026, 12), state.month)
        assertEquals(today, state.selected)
    }

    @Test
    fun movingMonthsSelectsTheFirstDayAndComesBackToToday() = runTest {
        send(CalendarIntent.ShowNextMonth)
        assertEquals(YearMonth.of(2027, 1), state.month)
        assertEquals(LocalDate.of(2027, 1, 1), state.selected)
        send(CalendarIntent.ShowPreviousMonth)
        assertEquals(today, state.selected)
    }

    @Test
    fun aNewScheduleIsSavedOnTheSelectedDay() = runTest {
        val day = LocalDate.of(2026, 12, 24)
        send(
            CalendarIntent.SelectDay(day),
            CalendarIntent.AddSchedule,
            ScheduleFormIntent.TypeTitle("저녁 약속"),
            ScheduleFormIntent.TurnTime(true),
            ScheduleFormIntent.ChooseTime(LocalTime.of(19, 0)),
            ScheduleFormIntent.Save,
        )
        assertNull(state.form)
        val saved = state.selectedSchedules.single()
        assertEquals("저녁 약속", saved.title)
        assertEquals(LocalTime.of(19, 0), saved.time)
        assertEquals(mapOf(day to 1), state.countsByDay)
    }

    @Test
    fun aBlankTitleIsNotSaved() = runTest {
        send(CalendarIntent.AddSchedule, ScheduleFormIntent.TypeTitle("  "), ScheduleFormIntent.Save)
        assertTrue(state.form != null)
        assertTrue(repository.schedules.value.isEmpty())
    }

    @Test
    fun turningTheTimeOffMakesItAllDay() = runTest {
        send(CalendarIntent.AddSchedule, ScheduleFormIntent.TurnTime(true))
        assertEquals(CalendarReducer.DEFAULT_TIME, state.form?.time)
        send(ScheduleFormIntent.TurnTime(false))
        assertNull(state.form?.time)
    }

    @Test
    fun movingTheDateShowsTheDayItWasSavedOn() = runTest {
        repository.save(ScheduleDraft("a", LocalDate.of(2026, 12, 31), null, "송년회"))
        send(CalendarIntent.OpenSchedule("a"), ScheduleFormIntent.MoveDate(1), ScheduleFormIntent.Save)
        assertEquals(YearMonth.of(2027, 1), state.month)
        assertEquals(LocalDate.of(2027, 1, 1), state.selected)
        assertEquals("a", state.selectedSchedules.single().id)
    }

    @Test
    fun deletingRemovesTheSchedule() = runTest {
        repository.save(ScheduleDraft("a", today, null, "취소된 약속"))
        send(CalendarIntent.OpenSchedule("a"), ScheduleFormIntent.Delete)
        assertNull(state.form)
        assertTrue(state.schedules.isEmpty())
    }

    @Test
    fun closingTheFormSavesNothing() = runTest {
        send(CalendarIntent.AddSchedule, ScheduleFormIntent.TypeTitle("쓰다 만 일정"), ScheduleFormIntent.Close)
        assertNull(state.form)
        assertTrue(repository.schedules.value.isEmpty())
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
