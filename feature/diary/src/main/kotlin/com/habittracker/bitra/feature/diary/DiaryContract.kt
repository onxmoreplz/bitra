package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.LocalDate
import java.time.YearMonth

/** 다이어리 목록: 월 달력과 고른 날의 글 (2026-12-13 시안 개편). */
data class DiaryListState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    /** 지운 글을 뺀 모든 글, 최근 날짜부터. */
    val entries: List<DiaryEntry> = emptyList(),
    /** 달력이 보여 주는 달. */
    val month: YearMonth? = null,
    /** 고른 날. 처음에는 오늘. */
    val selected: LocalDate? = null,
    /** 위쪽에 보이는 평생 목표와 달별 목표. */
    val goals: DiaryGoals = DiaryGoals(),
    /** 목표를 고치는 중이면 그 창의 상태. */
    val goalEdit: GoalEdit? = null,
) {
    /** 달력이 보여 주는 달의 목표. */
    val monthGoal: String get() = month?.let(goals::monthGoal).orEmpty()

    fun entryOn(date: LocalDate): DiaryEntry? = entries.firstOrNull { it.date == date }

    val selectedEntry: DiaryEntry? get() = selected?.let(::entryOn)

    /** 탁상 달력에 점을 찍을, 글이 있는 날. */
    val writtenDates: Set<LocalDate> get() = entries.mapTo(HashSet()) { it.date }

    /** 넘길 수 있는 가장 이른 달: 첫 글의 달, 글이 없으면 이번 달. */
    private val firstMonth: YearMonth? get() = today?.let { now ->
        entries.minOfOrNull { it.date }?.let { YearMonth.from(minOf(it, now)) } ?: YearMonth.from(now)
    }

    val canGoPrevious: Boolean get() = month != null && firstMonth?.let { month > it } == true

    val canGoNext: Boolean get() = month != null && today?.let { month < YearMonth.from(it) } == true
}

/** 월 목표 고치기 창: 어느 달([month])의 목표를 어떤 글로 고치는 중인가. */
data class GoalEdit(val month: YearMonth, val text: String)

sealed interface DiaryListIntent {
    /** 위쪽 + 를 눌렀다: 오늘 글을 쓰거나 이어 쓴다. */
    data object OpenToday : DiaryListIntent

    data object PreviousMonth : DiaryListIntent

    data object NextMonth : DiaryListIntent

    /** 달력에서 날짜를 골랐다. */
    data class SelectDate(val date: LocalDate) : DiaryListIntent

    /** 위쪽 목표 줄을 눌렀다: 고치기 창을 연다. */
    data object EditGoal : DiaryListIntent

    data class ChangeGoalText(val text: String) : DiaryListIntent

    data object SaveGoal : DiaryListIntent

    data object DismissGoalEdit : DiaryListIntent

    /** 아래 버튼: 고른 날의 글을 쓰거나 고치거나 읽는다. */
    data object OpenSelected : DiaryListIntent
}

sealed interface DiaryListSideEffect {
    data class NavigateToEntry(val date: LocalDate) : DiaryListSideEffect
}

/** 글 한 편 화면: 오늘이면 쓰고 고치고, 지난 날이면 읽기만 한다. */
data class DiaryEditorState(
    val date: LocalDate,
    val isLoading: Boolean = true,
    val text: String = "",
    /** 오늘 글만 쓸 수 있다 ([DiaryEntry.canEdit]). */
    val canEdit: Boolean = false,
    /** 화면의 글이 저장된 글과 같은지. */
    val saved: Boolean = true,
    /** 탁상 달력에 점을 찍을, 글이 있는 날 (처음에 한 번 읽는다). */
    val written: Set<LocalDate> = emptySet(),
    /** 오늘. 달력에서 오지 않은 날을 흐리게 보이려고 쓴다. */
    val today: LocalDate = date,
) {
    /** 달력에 점을 찍을 날: 저장된 글이 있는 날, 그리고 지금 쓰고 있는 날. */
    val dotted: Set<LocalDate> get() = if (text.isBlank()) written - date else written + date
}

sealed interface DiaryEditorIntent {
    data class ChangeText(val text: String) : DiaryEditorIntent

    /** 화면을 떠나거나 앱이 멈출 때: 기다리지 않고 지금 저장한다. */
    data object Flush : DiaryEditorIntent
}
