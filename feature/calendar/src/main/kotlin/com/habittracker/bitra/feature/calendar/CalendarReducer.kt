package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.model.Schedule
import java.time.LocalDate
import java.time.YearMonth

internal object CalendarReducer {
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
        CalendarIntent.ShowToday -> state.showingToday()
        is CalendarIntent.SelectDay -> state.touching(intent.date)
        CalendarIntent.AddSchedule -> state.adding()
        is CalendarIntent.OpenSchedule -> state.opening(intent.id)
        // 나라는 저장소가 바꾸고 새 자료를 흘려보낸다
        is CalendarIntent.ChooseRegion -> state
        is ScheduleFormIntent -> state.form?.let { reduceForm(state, it, intent) } ?: state
    }

    private fun CalendarState.showingToday(): CalendarState =
        if (today == null) this else copy(month = YearMonth.from(today), selected = today)

    /** 날짜를 누르면 그날을 고르고, 이미 고른 날을 한 번 더 누르면 바로 적는다. */
    private fun CalendarState.touching(date: LocalDate): CalendarState =
        if (date == selected) adding() else copy(selected = date)

    private fun CalendarState.adding(): CalendarState =
        if (selected == null) this else copy(form = ScheduleForm(id = null, date = selected))

    private fun CalendarState.opening(id: String): CalendarState {
        val schedule = schedules.firstOrNull { it.id == id } ?: return this
        return copy(form = ScheduleFormReducer.open(schedule))
    }

    private fun reduceForm(state: CalendarState, form: ScheduleForm, intent: ScheduleFormIntent): CalendarState =
        when (intent) {
            is ScheduleFormIntent.Save -> if (form.canSave) state.afterSaving(form.named(intent.untitled)) else state
            ScheduleFormIntent.Delete, ScheduleFormIntent.Close -> state.copy(form = null)
            else ->
                if (needsUpgrade(state, intent)) state else state.copy(form = ScheduleFormReducer.reduce(form, intent))
        }

    /** 구독 없이 아이콘을 새로 붙이려 하나. 떼거나, 이미 붙은 아이콘을 두고 다른 것을 고치는 일은 막지 않는다. */
    fun needsUpgrade(state: CalendarState, intent: CalendarIntent): Boolean =
        intent is ScheduleFormIntent.ChooseKind && intent.kind.hasIcon &&
            !state.iconsUnlocked && state.form != null && state.form.kind != intent.kind

    /**
     * 저장한 날을 보여 준다: 날짜를 옮겨 적어도 어디에 적혔는지 바로 보인다.
     * 날짜를 바꾸지 않았으면 보던 자리에 머문다 (매년 오는 날을 고치다 처음 적은 해로 튀지 않게).
     */
    private fun CalendarState.afterSaving(form: ScheduleForm): CalendarState {
        val moved = schedules.none { it.id == form.id && it.date == form.date }
        val saved = copy(form = null)
        return if (moved) saved.copy(month = YearMonth.from(form.date), selected = form.date) else saved
    }

    private fun CalendarState.moveMonth(delta: Long): CalendarState {
        val moved = month?.plusMonths(delta) ?: return this
        val day = today?.takeIf { YearMonth.from(it) == moved } ?: moved.atDay(1)
        return copy(month = moved, selected = day)
    }
}
