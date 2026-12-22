package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.designsystem.component.CalendarLayout
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.data.repository.ScheduleDraft
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import com.habittracker.bitra.core.testing.repository.TestHolidayRepository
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
    private val holidays = TestHolidayRepository()
    private lateinit var viewModel: CalendarViewModel

    @Before
    fun setUp() {
        viewModel = CalendarViewModel(repository, holidays)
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
        val saved = state.selectedMarks.schedules.single()
        assertEquals("저녁 약속", saved.title)
        assertEquals(LocalTime.of(19, 0), saved.time)
        assertEquals(setOf(day), state.marks.keys)
    }

    @Test
    fun tappingADayOpensItsSheet() = runTest {
        val day = LocalDate.of(2026, 12, 25)
        send(CalendarIntent.SelectDay(day))
        assertEquals(day, state.selected)
        assertEquals(ScheduleForm(id = null, date = day), state.form)
    }

    @Test
    fun turningTheIconOnStartsWithAStarAndOffRemovesIt() = runTest {
        send(CalendarIntent.SelectDay(today), ScheduleFormIntent.TurnIcon(true))
        assertEquals(ScheduleKind.SPECIAL, state.form?.kind)
        assertEquals(false, state.form?.yearly)
        send(ScheduleFormIntent.ChooseKind(ScheduleKind.BIRTHDAY), ScheduleFormIntent.TurnIcon(false))
        assertEquals(ScheduleKind.EVENT, state.form?.kind)
        assertEquals(false, state.form?.yearly)
    }

    @Test
    fun theIconKeepsTheTimeAndTheRepeatChosenByHand() = runTest {
        send(
            CalendarIntent.SelectDay(today),
            ScheduleFormIntent.TurnTime(true),
            ScheduleFormIntent.TurnYearly(true),
            ScheduleFormIntent.TurnIcon(true),
        )
        assertEquals(CalendarReducer.DEFAULT_TIME, state.form?.time)
        assertEquals(true, state.form?.yearly)
    }

    @Test
    fun theSheetPreviewsTheIconBeforeSaving() = runTest {
        repository.save(ScheduleDraft("a", today, null, "점심"))
        send(CalendarIntent.SelectDay(today))
        assertEquals(state.formDay, state.formPreview)
        send(ScheduleFormIntent.ChooseKind(ScheduleKind.CAT))
        assertEquals(ScheduleKind.CAT, state.formPreview.special)
        assertEquals(listOf("점심"), state.formDay.schedules.map { it.title })
        // 고치는 중인 일정은 목록에서 빠진다
        send(CalendarIntent.OpenSchedule("a"))
        assertTrue(state.formDay.schedules.isEmpty())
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
        assertEquals("a", state.selectedMarks.schedules.single().id)
    }

    @Test
    fun choosingABirthdayMakesItYearly() = runTest {
        send(
            CalendarIntent.AddSchedule,
            ScheduleFormIntent.ChooseKind(ScheduleKind.BIRTHDAY),
            ScheduleFormIntent.TypeTitle("엄마"),
            ScheduleFormIntent.ChooseReminder(ScheduleReminder.DAY_BEFORE),
            ScheduleFormIntent.Save,
        )
        val saved = repository.schedules.value.single()
        assertEquals(ScheduleKind.BIRTHDAY, saved.kind)
        assertTrue(saved.yearly)
        assertEquals(ScheduleReminder.DAY_BEFORE, saved.reminder)
        repeat(12) { send(CalendarIntent.ShowNextMonth) }
        send(CalendarIntent.SelectDay(today.plusYears(1)))
        assertEquals(ScheduleKind.BIRTHDAY, state.selectedMarks.special)
    }

    @Test
    fun theYearlyRepeatCanBeTurnedOff() = runTest {
        send(
            CalendarIntent.AddSchedule,
            ScheduleFormIntent.ChooseKind(ScheduleKind.BABY),
            ScheduleFormIntent.TurnYearly(false),
        )
        assertEquals(false, state.form?.yearly)
    }

    @Test
    fun editingAYearlyDayStaysOnTheYearBeingViewed() = runTest {
        repository.save(ScheduleDraft("a", today, null, "생일", ScheduleKind.BIRTHDAY, yearly = true))
        repeat(12) { send(CalendarIntent.ShowNextMonth) }
        val nextYear = today.plusYears(1)
        send(
            CalendarIntent.SelectDay(nextYear),
            CalendarIntent.OpenSchedule("a"),
            ScheduleFormIntent.TypeTitle("엄마 생신"),
            ScheduleFormIntent.Save,
        )
        assertEquals(nextYear, state.selected)
        assertEquals("엄마 생신", state.selectedMarks.schedules.single().title)
    }

    @Test
    fun choosingARegionIsPassedToTheRepository() = runTest {
        send(CalendarIntent.ChooseRegion(HolidayRegion.US))
        assertEquals(HolidayRegion.US, state.holidays.region)
    }

    @Test
    fun everyHolidayHasALabel() {
        assertEquals(HolidayName.entries.toSet(), HolidayLabels.keys)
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
        assertEquals(CalendarLayout.ROWS, sunday.size)
        assertEquals(listOf(null, null, LocalDate.of(2026, 12, 1)), sunday.first().take(3))
        val monday = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 12, 1), monday.first()[1])
        assertEquals(7, monday.last().size)
        assertEquals(31, monday.flatten().count { it != null })
    }
}
