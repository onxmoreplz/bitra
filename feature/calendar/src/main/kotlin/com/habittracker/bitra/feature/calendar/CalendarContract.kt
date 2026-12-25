package com.habittracker.bitra.feature.calendar

import com.habittracker.bitra.core.data.repository.HolidayCalendar
import com.habittracker.bitra.core.data.repository.ScheduleDraft
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.HolidaySpan
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** 달력 화면 (2026-12-22): 한 달 달력과 고른 날의 일정. */
data class CalendarState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    /** 달력이 보여 주는 달. */
    val month: YearMonth? = null,
    /** 고른 날. 처음에는 오늘, 달을 넘기면 그 달의 1일(이번 달이면 오늘). */
    val selected: LocalDate? = null,
    /** 지운 것을 뺀 모든 일정, 날짜·시각 순. */
    val schedules: List<Schedule> = emptyList(),
    val holidays: HolidayCalendar = HolidayCalendar(),
    /** 일정에 아이콘을 붙일 수 있나 (구독 기능). 이미 붙인 아이콘은 구독이 끝나도 그대로 보인다. */
    val iconsUnlocked: Boolean = false,
    /** 일정을 적거나 고치는 창이 열려 있으면 그 내용. */
    val form: ScheduleForm? = null,
) {
    /** 보고 있는 달의 날짜마다 표시할 것. */
    val marks: Map<LocalDate, DayMarks>
        get() = month?.let { DayMarks.of(it, schedules, holidays.holidays) }.orEmpty()

    /** 막대 하나로 잇는 연휴들. */
    val spans: List<HolidaySpan> get() = HolidaySpan.of(holidays.holidays)

    /** 고른 날에 표시할 것 (달력 아래 목록). */
    val selectedMarks: DayMarks get() = marks[selected] ?: DayMarks.NONE
}

/**
 * 적는 중인 일정. [id] 가 null 이면 새 일정, [time] 이 null 이면 하루 종일이다.
 * [endDate] 는 [date] 보다 앞서지 않고, 시각을 정했으면 [endTime] 도 늘 있으며 시작보다 뒤다 (`CalendarReducer` 가 지킨다).
 */
data class ScheduleForm(
    val id: String?,
    val date: LocalDate,
    val endDate: LocalDate = date,
    val time: LocalTime? = null,
    val endTime: LocalTime? = null,
    val title: String = "",
    val kind: ScheduleKind = ScheduleKind.EVENT,
    val yearly: Boolean = false,
    val reminder: ScheduleReminder = ScheduleReminder.NONE,
) {
    /** 아이콘을 붙였으면 이름을 비워 둬도 된다: 아이콘 이름("병원")으로 저장한다. */
    val canSave: Boolean get() = title.isNotBlank() || kind.hasIcon

    val moreDays: Long get() = ChronoUnit.DAYS.between(date, endDate)

    /** 이름을 비워 뒀으면 [untitled] 로 부른다. */
    fun named(untitled: String): ScheduleForm = copy(title = title.ifBlank { untitled })

    fun toDraft(): ScheduleDraft = ScheduleDraft(id, date, time, title, kind, yearly, reminder, moreDays, endTime)
}

sealed interface CalendarIntent {
    data object ShowPreviousMonth : CalendarIntent

    data object ShowNextMonth : CalendarIntent

    /** 다른 달을 보다가 오늘로 돌아온다. */
    data object ShowToday : CalendarIntent

    /** 날짜를 누른다: 고르면 아래에 그날 일정이 보이고, 이미 고른 날이면 새 일정을 적는다. */
    data class SelectDay(val date: LocalDate) : CalendarIntent

    /** 고른 날에 새 일정을 적는다. */
    data object AddSchedule : CalendarIntent

    data class OpenSchedule(val id: String) : CalendarIntent

    /** 공휴일을 어느 나라 기준으로 볼지 골랐다. */
    data class ChooseRegion(val region: HolidayRegion) : CalendarIntent
}

/** 일정 창 안에서 하는 일. */
sealed interface ScheduleFormIntent : CalendarIntent {
    /** 아이콘을 고른다. 생일처럼 해마다 오는 것이면 매년 반복도 켠다. [ScheduleKind.EVENT] 면 뗀다. */
    data class ChooseKind(val kind: ScheduleKind) : ScheduleFormIntent

    data class TurnYearly(val on: Boolean) : ScheduleFormIntent

    /** 알림을 고른다. 알림 권한은 화면(Route)이 먼저 받는다. */
    data class ChooseReminder(val reminder: ScheduleReminder) : ScheduleFormIntent

    data class TypeTitle(val text: String) : ScheduleFormIntent

    /** 시작일을 고른다. 종료일은 같은 길이만큼 따라 옮긴다. */
    data class ChooseStart(val date: LocalDate) : ScheduleFormIntent

    /** 종료일을 고른다. 시작일보다 앞이면 그날 하루짜리가 된다. */
    data class ChooseEnd(val date: LocalDate) : ScheduleFormIntent

    /** 시각을 정하거나(켬) 하루 종일로 둔다(끔). */
    data class TurnTime(val on: Boolean) : ScheduleFormIntent

    /** 시작 시각을 고른다. 종료는 같은 길이만큼 따라 옮긴다. */
    data class ChooseStartTime(val time: LocalTime) : ScheduleFormIntent

    /** 종료 시각을 고른다. 시작보다 이르면 다음 날 새벽으로 본다. */
    data class ChooseEndTime(val time: LocalTime) : ScheduleFormIntent

    /** 저장한다. [untitled] 는 이름을 비워 뒀을 때 쓸 이름(고른 아이콘의 이름)이다. */
    data class Save(val untitled: String = "") : ScheduleFormIntent

    data object Delete : ScheduleFormIntent

    data object Close : ScheduleFormIntent
}

sealed interface CalendarSideEffect {
    /** 아이콘은 구독 기능이다: 결제 시트를 연다. */
    data object OpenPaywall : CalendarSideEffect
}
