package com.habittracker.bitra.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.Schedule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private val Today = LocalDate.of(2026, 12, 22)
private val ChristmasEve = LocalDate.of(2026, 12, 24)

private fun schedule(id: Int, date: LocalDate, title: String, time: LocalTime? = null) =
    Schedule("s$id", date, time, title, Instant.EPOCH)

private val Samples = listOf(
    schedule(1, LocalDate.of(2026, 12, 4), "Dentist", LocalTime.of(14, 30)),
    schedule(2, LocalDate.of(2026, 12, 15), "Team lunch", LocalTime.of(12, 0)),
    schedule(3, Today, "Buy a cake"),
    schedule(4, ChristmasEve, "Day off"),
    schedule(5, ChristmasEve, "Dinner with Mina", LocalTime.of(19, 0)),
    schedule(6, LocalDate.of(2026, 12, 31), "Year-end party", LocalTime.of(20, 0)),
)

private fun december(selected: LocalDate, schedules: List<Schedule> = Samples) = CalendarState(
    isLoading = false,
    today = Today,
    month = YearMonth.from(selected),
    selected = selected,
    schedules = schedules,
)

@Composable
private fun CalendarFrame(state: CalendarState) {
    HabitTrackerTheme { CalendarScreen(state = state, onIntent = {}, onBack = {}) }
}

/** 이틀 뒤(일정 둘)를 고른 달력. 오늘(22일)에도 조각이 걸려 있다. */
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

/** 시각까지 정해 고치는 창. */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleFormEditPreview() {
    HabitTrackerTheme {
        ScheduleFormCard(
            form = ScheduleForm("s5", ChristmasEve, LocalTime.of(19, 0), "Dinner with Mina"),
            onIntent = {},
        )
    }
}

/** 새 일정 창 (하루 종일). */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleFormNewPreview() {
    HabitTrackerTheme { ScheduleFormCard(form = ScheduleForm(id = null, date = ChristmasEve), onIntent = {}) }
}
