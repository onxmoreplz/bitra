package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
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
        is CalendarIntent.SelectDay ->
            state.copy(selected = intent.date, form = ScheduleForm(id = null, date = intent.date))
        CalendarIntent.AddSchedule -> state.selected
            ?.let { state.copy(form = ScheduleForm(id = null, date = it)) }
            ?: state
        is CalendarIntent.OpenSchedule -> state.schedules.firstOrNull { it.id == intent.id }
            ?.let { state.copy(form = it.toForm()) }
            ?: state
        // 나라는 저장소가 바꾸고 새 자료를 흘려보낸다
        is CalendarIntent.ChooseRegion -> state
        is ScheduleFormIntent -> state.form?.let { reduceForm(state, it, intent) } ?: state
    }

    private fun Schedule.toForm() = ScheduleForm(id, date, time, title, kind, yearly, reminder)

    private fun reduceForm(state: CalendarState, form: ScheduleForm, intent: ScheduleFormIntent): CalendarState =
        when (intent) {
            is ScheduleFormIntent.Save -> if (form.canSave) state.afterSaving(form) else state
            ScheduleFormIntent.Delete, ScheduleFormIntent.Close -> state.copy(form = null)
            else -> if (needsUpgrade(state, intent)) state else state.copy(form = editForm(form, intent))
        }

    /** 구독 없이 아이콘을 새로 붙이려 하나. 떼거나, 이미 붙은 아이콘을 두고 다른 것을 고치는 일은 막지 않는다. */
    fun needsUpgrade(state: CalendarState, intent: CalendarIntent): Boolean =
        intent is ScheduleFormIntent.ChooseKind && intent.kind.hasIcon &&
            !state.iconsUnlocked && state.form != null && state.form.kind != intent.kind

    private fun editForm(form: ScheduleForm, intent: ScheduleFormIntent): ScheduleForm = when (intent) {
        is ScheduleFormIntent.TypeTitle -> form.copy(title = Schedule.clip(intent.text))
        is ScheduleFormIntent.MoveDate -> form.copy(date = form.date.plusDays(intent.days))
        is ScheduleFormIntent.TurnTime -> form.copy(time = if (intent.on) form.time ?: DEFAULT_TIME else null)
        is ScheduleFormIntent.ChooseTime -> form.copy(time = intent.time)
        is ScheduleFormIntent.TurnYearly -> form.copy(yearly = intent.on)
        is ScheduleFormIntent.ChooseReminder -> form.copy(reminder = intent.reminder)
        is ScheduleFormIntent.ChooseKind -> form.withKind(intent.kind)
        else -> form
    }

    /** 반복은 해마다 오는 종류와 아닌 종류를 오갈 때만 따라 바꾼다. 그 밖에는 직접 정한 값을 지킨다. */
    private fun ScheduleForm.withKind(new: ScheduleKind): ScheduleForm =
        copy(kind = new, yearly = if (new.comesYearly == kind.comesYearly) yearly else new.comesYearly)

    /**
     * 저장한 날을 보여 준다: 날짜를 옮겨 적어도 어디에 적혔는지 바로 보인다.
     * 날짜를 바꾸지 않았으면 보던 자리에 머문다 (매년 오는 날을 고치다 처음 적은 해로 튀지 않게).
     */
    private fun CalendarState.afterSaving(form: ScheduleForm): CalendarState {
        val moved = schedules.none { it.id == form.id && it.date == form.date }
        return if (moved) {
            copy(form = null, month = YearMonth.from(form.date), selected = form.date)
        } else {
            copy(form = null)
        }
    }

    private fun CalendarState.moveMonth(delta: Long): CalendarState {
        val moved = month?.plusMonths(delta) ?: return this
        val day = today?.takeIf { YearMonth.from(it) == moved } ?: moved.atDay(1)
        return copy(month = moved, selected = day)
    }
}
