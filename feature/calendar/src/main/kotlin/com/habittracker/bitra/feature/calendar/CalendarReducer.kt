package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.model.Schedule
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

internal object CalendarReducer {
    /** 시각을 처음 켰을 때 휠이 가리키는 시각. */
    val DEFAULT_TIME: LocalTime = LocalTime.of(9, 0)

    fun withSchedules(state: CalendarState, today: LocalDate, schedules: List<Schedule>): CalendarState = state.copy(
        isLoading = false,
        today = today,
        month = state.month ?: YearMonth.from(today),
        selected = state.selected ?: today,
        schedules = schedules,
    )

    fun reduce(state: CalendarState, intent: CalendarIntent): CalendarState = when (intent) {
        CalendarIntent.ShowPreviousMonth -> state.moveMonth(-1)
        CalendarIntent.ShowNextMonth -> state.moveMonth(1)
        is CalendarIntent.SelectDay -> state.copy(selected = intent.date)
        CalendarIntent.AddSchedule -> state.selected
            ?.let { state.copy(form = ScheduleForm(id = null, date = it)) }
            ?: state
        is CalendarIntent.OpenSchedule -> state.schedules.firstOrNull { it.id == intent.id }
            ?.let { state.copy(form = ScheduleForm(it.id, it.date, it.time, it.title)) }
            ?: state
        is ScheduleFormIntent -> state.form?.let { reduceForm(state, it, intent) } ?: state
    }

    private fun reduceForm(state: CalendarState, form: ScheduleForm, intent: ScheduleFormIntent): CalendarState =
        when (intent) {
            is ScheduleFormIntent.TypeTitle -> state.copy(form = form.copy(title = Schedule.clip(intent.text)))
            is ScheduleFormIntent.MoveDate -> state.copy(form = form.copy(date = form.date.plusDays(intent.days)))
            is ScheduleFormIntent.TurnTime ->
                state.copy(form = form.copy(time = if (intent.on) form.time ?: DEFAULT_TIME else null))
            is ScheduleFormIntent.ChooseTime -> state.copy(form = form.copy(time = intent.time))
            // 저장한 날을 보여 준다: 날짜를 옮겨 적어도 어디에 적혔는지 바로 보인다
            ScheduleFormIntent.Save -> if (form.canSave) {
                state.copy(form = null, month = YearMonth.from(form.date), selected = form.date)
            } else {
                state
            }
            ScheduleFormIntent.Delete, ScheduleFormIntent.Close -> state.copy(form = null)
        }

    private fun CalendarState.moveMonth(delta: Long): CalendarState {
        val moved = month?.plusMonths(delta) ?: return this
        val day = today?.takeIf { YearMonth.from(it) == moved } ?: moved.atDay(1)
        return copy(month = moved, selected = day)
    }
}
