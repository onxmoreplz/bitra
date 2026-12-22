package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.data.repository.ScheduleDraft
import com.habittracker.bitra.core.model.Schedule
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/** 달력 화면 (2026-12-22): 한 달 판과 고른 날의 일정. */
data class CalendarState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    /** 판이 보여 주는 달. */
    val month: YearMonth? = null,
    /** 고른 날. 처음에는 오늘, 달을 넘기면 그 달의 1일(이번 달이면 오늘). */
    val selected: LocalDate? = null,
    /** 지운 것을 뺀 모든 일정, 날짜·시각 순. */
    val schedules: List<Schedule> = emptyList(),
    /** 일정을 적거나 고치는 창이 열려 있으면 그 내용. */
    val form: ScheduleForm? = null,
) {
    val selectedSchedules: List<Schedule> get() = schedules.filter { it.date == selected }

    val countsByDay: Map<LocalDate, Int> get() = schedules.groupingBy { it.date }.eachCount()
}

/** 적는 중인 일정. [id] 가 null 이면 새 일정, [time] 이 null 이면 하루 종일이다. */
data class ScheduleForm(
    val id: String?,
    val date: LocalDate,
    val time: LocalTime? = null,
    val title: String = "",
) {
    val canSave: Boolean get() = title.isNotBlank()

    fun toDraft(): ScheduleDraft = ScheduleDraft(id, date, time, title)
}

sealed interface CalendarIntent {
    data object ShowPreviousMonth : CalendarIntent

    data object ShowNextMonth : CalendarIntent

    data class SelectDay(val date: LocalDate) : CalendarIntent

    /** 고른 날에 새 일정을 적는다. */
    data object AddSchedule : CalendarIntent

    data class OpenSchedule(val id: String) : CalendarIntent
}

/** 일정 창 안에서 하는 일. */
sealed interface ScheduleFormIntent : CalendarIntent {
    data class TypeTitle(val text: String) : ScheduleFormIntent

    /** 날짜를 하루씩 앞뒤로 옮긴다. */
    data class MoveDate(val days: Long) : ScheduleFormIntent

    /** 시각을 정하거나(켬) 하루 종일로 둔다(끔). */
    data class TurnTime(val on: Boolean) : ScheduleFormIntent

    data class ChooseTime(val time: LocalTime) : ScheduleFormIntent

    data object Save : ScheduleFormIntent

    data object Delete : ScheduleFormIntent

    data object Close : ScheduleFormIntent
}
