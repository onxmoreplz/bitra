package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.designsystem.component.MAX_WEEKS
import com.habittracker.bitra.core.designsystem.component.MIN_WEEKS
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.data.repository.ScheduleDraft
import com.habittracker.bitra.core.domain.Entitlements
import com.habittracker.bitra.core.domain.Feature
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import com.habittracker.bitra.core.testing.repository.TestEntitlementRepository
import com.habittracker.bitra.core.testing.repository.TestHolidayRepository
import com.habittracker.bitra.core.testing.repository.TestScheduleRepository
import kotlinx.coroutines.flow.first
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
    private val entitlements = TestEntitlementRepository(Feature.CALENDAR_ICONS)
    private lateinit var viewModel: CalendarViewModel

    @Before
    fun setUp() {
        viewModel = CalendarViewModel(repository, holidays, entitlements)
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
            ScheduleFormIntent.ChooseStartTime(LocalTime.of(19, 0)),
            ScheduleFormIntent.Save(),
        )
        assertNull(state.form)
        val saved = state.selectedMarks.schedules.single()
        assertEquals("저녁 약속", saved.title)
        assertEquals(LocalTime.of(19, 0), saved.time)
        assertEquals(LocalTime.of(20, 0), saved.endTime)
        assertEquals(setOf(day), state.marks.keys)
    }

    @Test
    fun tappingADaySelectsItAndTappingAgainOpensTheSheet() = runTest {
        val day = LocalDate.of(2026, 12, 25)
        send(CalendarIntent.SelectDay(day))
        assertEquals(day, state.selected)
        assertNull(state.form)
        send(CalendarIntent.SelectDay(day))
        assertEquals(ScheduleForm(id = null, date = day), state.form)
    }

    @Test
    fun todayBringsBackThisMonth() = runTest {
        repeat(3) { send(CalendarIntent.ShowNextMonth) }
        send(CalendarIntent.ShowToday)
        assertEquals(YearMonth.from(today), state.month)
        assertEquals(today, state.selected)
    }

    @Test
    fun movingTheStartKeepsTheLength() = runTest {
        send(
            CalendarIntent.AddSchedule,
            ScheduleFormIntent.ChooseEnd(today.plusDays(3)),
            ScheduleFormIntent.ChooseStart(today.plusDays(10)),
        )
        assertEquals(today.plusDays(13), state.form?.endDate)
        // 시작보다 앞을 종료로 고르면 그날 하루짜리가 된다
        send(ScheduleFormIntent.ChooseEnd(today))
        assertEquals(today, state.form?.date)
        assertEquals(0L, state.form?.moreDays)
    }

    @Test
    fun anEndTimeBeforeTheStartMeansTheNextMorning() = runTest {
        send(
            CalendarIntent.AddSchedule,
            ScheduleFormIntent.TurnTime(true),
            ScheduleFormIntent.ChooseStartTime(LocalTime.of(22, 0)),
            ScheduleFormIntent.ChooseEndTime(LocalTime.of(1, 0)),
        )
        assertEquals(today.plusDays(1), state.form?.endDate)
        send(ScheduleFormIntent.ChooseEndTime(LocalTime.of(23, 0)))
        assertEquals(today, state.form?.endDate)
    }

    /** 끝을 정하지 않고 적은 옛 일정은 한 시간짜리로 열린다. */
    @Test
    fun anOldScheduleWithoutAnEndOpensAsOneHour() = runTest {
        repository.save(ScheduleDraft("a", today, LocalTime.of(23, 30), "야식"))
        send(CalendarIntent.OpenSchedule("a"))
        assertEquals(LocalTime.of(0, 30), state.form?.endTime)
        assertEquals(today.plusDays(1), state.form?.endDate)
    }

    @Test
    fun takingTheIconOffMakesItAPlainEventAgain() = runTest {
        send(CalendarIntent.AddSchedule, ScheduleFormIntent.ChooseKind(ScheduleKind.BIRTHDAY))
        assertEquals(true, state.form?.yearly)
        send(ScheduleFormIntent.ChooseKind(ScheduleKind.EVENT))
        assertEquals(ScheduleKind.EVENT, state.form?.kind)
        assertEquals(false, state.form?.yearly)
    }

    @Test
    fun theIconKeepsTheTimeAndTheRepeatChosenByHand() = runTest {
        send(
            CalendarIntent.AddSchedule,
            ScheduleFormIntent.TurnTime(true),
            ScheduleFormIntent.TurnYearly(true),
            ScheduleFormIntent.ChooseKind(ScheduleKind.HOSPITAL),
        )
        assertEquals(ScheduleFormReducer.DEFAULT_TIME, state.form?.time)
        assertEquals(true, state.form?.yearly)
    }

    /** 병원 조각만 붙이고 바로 저장해도 된다. */
    @Test
    fun anIconWithoutATitleIsSavedUnderItsName() = runTest {
        send(
            CalendarIntent.AddSchedule,
            ScheduleFormIntent.ChooseKind(ScheduleKind.HOSPITAL),
            ScheduleFormIntent.Save(untitled = "병원"),
        )
        val saved = repository.schedules.value.single()
        assertEquals("병원", saved.title)
        assertEquals(ScheduleKind.HOSPITAL, saved.kind)
    }

    @Test
    fun withoutTheSubscriptionAnIconOpensThePaywall() = runTest {
        entitlements.state.value = Entitlements.NONE
        send(CalendarIntent.AddSchedule, ScheduleFormIntent.ChooseKind(ScheduleKind.LUNCH))
        assertEquals(ScheduleKind.EVENT, state.form?.kind)
        assertEquals(CalendarSideEffect.OpenPaywall, viewModel.sideEffect.first())
    }

    /** 구독이 끝나도 이미 붙인 아이콘은 남고, 이름을 고치거나 아이콘을 뗄 수 있다. */
    @Test
    fun iconsAlreadyPinnedStayAfterTheSubscriptionEnds() = runTest {
        repository.save(ScheduleDraft("a", today, null, "엄마", ScheduleKind.BIRTHDAY, yearly = true))
        entitlements.state.value = Entitlements.NONE
        send(
            CalendarIntent.OpenSchedule("a"),
            ScheduleFormIntent.TypeTitle("엄마 생신"),
            ScheduleFormIntent.Save(),
        )
        assertEquals(ScheduleKind.BIRTHDAY, repository.schedules.value.single().kind)
        send(CalendarIntent.OpenSchedule("a"), ScheduleFormIntent.ChooseKind(ScheduleKind.EVENT))
        assertEquals(ScheduleKind.EVENT, state.form?.kind)
    }

    @Test
    fun everyIconHasAPieceAndALabel() {
        assertEquals(ScheduleKind.entries.toSet() - ScheduleKind.EVENT, CalendarPiece.kinds.keys)
        assertEquals(ScheduleKind.entries.toSet(), KindLabels.keys)
    }

    @Test
    fun everyIconIsInOneGroup() {
        val grouped = IconGroups.flatMap { it.kinds }
        assertEquals(grouped.size, grouped.toSet().size)
        assertEquals(CalendarPiece.kinds.keys, grouped.toSet())
        assertTrue(IconGroups.first().kinds.all { it.isAnniversary })
    }

    @Test
    fun aBlankTitleIsNotSaved() = runTest {
        send(CalendarIntent.AddSchedule, ScheduleFormIntent.TypeTitle("  "), ScheduleFormIntent.Save())
        assertTrue(state.form != null)
        assertTrue(repository.schedules.value.isEmpty())
    }

    @Test
    fun turningTheTimeOffMakesItAllDay() = runTest {
        send(CalendarIntent.AddSchedule, ScheduleFormIntent.TurnTime(true))
        assertEquals(ScheduleFormReducer.DEFAULT_TIME, state.form?.time)
        send(ScheduleFormIntent.TurnTime(false))
        assertNull(state.form?.time)
    }

    @Test
    fun movingTheDateShowsTheDayItWasSavedOn() = runTest {
        repository.save(ScheduleDraft("a", LocalDate.of(2026, 12, 31), null, "송년회"))
        send(
            CalendarIntent.OpenSchedule("a"),
            ScheduleFormIntent.ChooseStart(LocalDate.of(2027, 1, 1)),
            ScheduleFormIntent.Save(),
        )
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
            ScheduleFormIntent.Save(),
        )
        val saved = repository.schedules.value.single()
        assertEquals(ScheduleKind.BIRTHDAY, saved.kind)
        assertTrue(saved.yearly)
        assertEquals(ScheduleReminder.DAY_BEFORE, saved.reminder)
        repeat(12) { send(CalendarIntent.ShowNextMonth) }
        send(CalendarIntent.SelectDay(today.plusYears(1)))
        assertEquals(ScheduleKind.BIRTHDAY, state.selectedMarks.schedules.first().kind)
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
            ScheduleFormIntent.Save(),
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
        assertEquals(MIN_WEEKS, sunday.size)
        assertEquals(listOf(null, null, LocalDate.of(2026, 12, 1)), sunday.first().take(3))
        val monday = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 12, 1), monday.first()[1])
        assertEquals(7, monday.last().size)
        assertEquals(31, monday.flatten().count { it != null })
        // 2026년 8월은 토요일에 시작해 여섯 줄이 필요하다
        assertEquals(MAX_WEEKS, monthWeeks(YearMonth.of(2026, 8), DayOfWeek.SUNDAY).size)
    }
}
