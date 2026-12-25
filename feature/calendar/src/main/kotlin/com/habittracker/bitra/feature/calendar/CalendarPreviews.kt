package com.habittracker.bitra.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.data.repository.HolidayCalendar
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private val Today = LocalDate.of(2026, 12, 22)
private val ChristmasEve = LocalDate.of(2026, 12, 24)

private fun schedule(id: Int, date: LocalDate, title: String, time: LocalTime? = null) =
    Schedule("s$id", date, time, title, Instant.EPOCH)

private fun special(id: Int, date: LocalDate, title: String, kind: ScheduleKind) =
    schedule(id, date, title).copy(kind = kind, yearly = true)

private val Holidays = HolidayCalendar(
    HolidayRegion.KR,
    listOf(
        Holiday(LocalDate.of(2026, 8, 15), HolidayName.LIBERATION, HolidayType.DAY_OFF),
        Holiday(LocalDate.of(2026, 8, 17), HolidayName.LIBERATION, HolidayType.SUBSTITUTE),
        Holiday(LocalDate.of(2026, 12, 25), HolidayName.CHRISTMAS, HolidayType.DAY_OFF),
        Holiday(LocalDate.of(2027, 2, 6), HolidayName.SEOLLAL_BREAK, HolidayType.DAY_OFF),
        Holiday(LocalDate.of(2027, 2, 7), HolidayName.SEOLLAL, HolidayType.DAY_OFF),
        Holiday(LocalDate.of(2027, 2, 8), HolidayName.SEOLLAL_BREAK, HolidayType.DAY_OFF),
        Holiday(LocalDate.of(2027, 2, 9), HolidayName.SEOLLAL, HolidayType.SUBSTITUTE),
        Holiday(LocalDate.of(2027, 2, 14), HolidayName.VALENTINE, HolidayType.OBSERVANCE),
    ),
)

private val Samples = listOf(
    schedule(1, LocalDate.of(2026, 12, 4), "Dentist", LocalTime.of(14, 30)).copy(kind = ScheduleKind.HOSPITAL),
    schedule(2, LocalDate.of(2026, 12, 15), "Team lunch", LocalTime.of(12, 0)).copy(kind = ScheduleKind.LUNCH),
    schedule(3, Today, "Buy a cake"),
    schedule(4, ChristmasEve, "Day off"),
    schedule(5, ChristmasEve, "Dinner with Mina", LocalTime.of(19, 0)),
    schedule(6, LocalDate.of(2026, 12, 31), "Year-end party", LocalTime.of(20, 0)).copy(kind = ScheduleKind.DRINK),
    schedule(12, LocalDate.of(2026, 12, 2), "Call the landlord"),
    schedule(13, LocalDate.of(2026, 12, 12), "Jeju", LocalTime.of(9, 0)).copy(kind = ScheduleKind.TRIP, moreDays = 3),
    schedule(14, LocalDate.of(2026, 12, 29), "Winter break").copy(moreDays = 5),
    special(7, LocalDate.of(2026, 12, 8), "First birthday", ScheduleKind.BABY),
    special(8, LocalDate.of(2026, 12, 10), "Nabi", ScheduleKind.CAT),
    special(9, LocalDate.of(2026, 12, 17), "Our wedding day", ScheduleKind.WEDDING),
    special(10, ChristmasEve, "Mom", ScheduleKind.BIRTHDAY),
    special(11, LocalDate.of(2026, 2, 18), "Coco", ScheduleKind.DOG),
)

private fun december(selected: LocalDate, schedules: List<Schedule> = Samples) = CalendarState(
    isLoading = false,
    today = Today,
    month = YearMonth.from(selected),
    selected = selected,
    schedules = schedules,
    holidays = Holidays,
)

@Composable
private fun CalendarFrame(state: CalendarState) {
    HabitTrackerTheme { CalendarScreen(state = state, onIntent = {}, onBack = {}) }
}

/** 이틀 뒤(일정 둘)를 고른 달력. 오늘(22일)에도 일정이 있다. */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun CalendarPreview() = CalendarFrame(december(selected = ChristmasEve))

/** 일정이 하나도 없는 달력. 오늘을 고른 처음 모습. */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun CalendarEmptyPreview() = CalendarFrame(december(selected = Today, schedules = emptyList()))

/** 한 달이 6주에 걸치는 달(2026년 8월). */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun CalendarSixWeeksPreview() = CalendarFrame(december(selected = LocalDate.of(2026, 8, 1)))

/** 설날 연휴와 대체공휴일, 밸런타인데이가 있는 2027년 2월. 매년 오는 날(코코)도 보인다. */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun CalendarHolidaysPreview() = CalendarFrame(december(selected = LocalDate.of(2027, 2, 7)))
