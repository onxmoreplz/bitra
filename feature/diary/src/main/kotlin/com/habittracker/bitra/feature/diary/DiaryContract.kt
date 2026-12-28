package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

/** 다이어리 목록: 월 달력과 고른 날의 글 (2026-12-13 시안 개편). */
data class DiaryListState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    /** 지금 펼친 다이어리의 해. 한 권에는 한 해가 담긴다 (2026-12-25). */
    val bookYear: Int? = null,
    /** 보관함에서 꺼낸 지난해 다이어리인지. 선반의 올해 것이면 false. */
    val isShelved: Boolean = false,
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
    /** 쓴 시각을 보일 때의 시간대. */
    val zone: ZoneId? = null,
) {
    /** 달력이 보여 주는 달의 목표. */
    val monthGoal: String get() = month?.let(goals::monthGoal).orEmpty()

    fun entryOn(date: LocalDate): DiaryEntry? = entries.firstOrNull { it.date == date }

    val selectedEntry: DiaryEntry? get() = selected?.let(::entryOn)

    /** 고른 날의 글을 처음 쓴 시각. 다른 날에 뒤늦게 쓴 글은 그날의 시각이 아니므로 적지 않는다. */
    val writtenAt: ZonedDateTime?
        get() = zone?.let { selectedEntry?.createdAt?.atZone(it) }?.takeIf { it.toLocalDate() == selected }

    /** 고른 날을 열 수 있는지. 쓸 수 없는 날은 글이 있을 때만 읽기로 열린다. */
    val canOpenSelected: Boolean
        get() = selectedEntry != null || (selected != null && today != null && DiaryEntry.canEdit(selected, today))

    /** 달력이 보여 주는 달에 쓴 글, 최근 날짜부터. 펼친 화면의 왼쪽 쪽에 적는다. */
    val monthEntries: List<DiaryEntry> get() = entries.filter { YearMonth.from(it.date) == month }

    /** 넘길 수 있는 가장 이른 달: 이 권의 1월. 그 앞은 지난해 권이고 보관함에서 연다. */
    private val firstMonth: YearMonth? get() = bookYear?.let { YearMonth.of(it, 1) }

    /** 넘길 수 있는 마지막 달: 지난해 권은 12월, 올해 권은 이번 달 (새해 첫 새벽에는 지난해 권에서 1월로 넘길 수 있다). */
    private val lastMonth: YearMonth?
        get() = if (isShelved) bookYear?.let { YearMonth.of(it, MONTHS_IN_YEAR) } else today?.let(YearMonth::from)

    val canGoPrevious: Boolean get() = month != null && firstMonth?.let { month > it } == true

    val canGoNext: Boolean get() = month != null && lastMonth?.let { month < it } == true
}

private const val MONTHS_IN_YEAR = 12

/** 월 목표 고치기 창: 어느 달([month])의 목표를 어떤 글로 고치는 중인가. */
data class GoalEdit(val month: YearMonth, val text: String)

sealed interface DiaryListIntent {
    data object PreviousMonth : DiaryListIntent

    data object NextMonth : DiaryListIntent

    /** 달력에서 날짜를 골랐다. */
    data class SelectDate(val date: LocalDate) : DiaryListIntent

    /** 위쪽 목표 줄을 눌렀다: 고치기 창을 연다. */
    data object EditGoal : DiaryListIntent

    data class ChangeGoalText(val text: String) : DiaryListIntent

    data object SaveGoal : DiaryListIntent

    data object DismissGoalEdit : DiaryListIntent

    /** 아래 버튼(하나뿐이다): 고른 날의 글을 쓰거나 고치거나 읽는다. 처음에는 오늘이 골라져 있어 바로 누르면 오늘 글이 열린다. */
    data object OpenSelected : DiaryListIntent

    /** 오른쪽 위 "모아보기". */
    data object OpenFeed : DiaryListIntent

    /** 화면으로 돌아왔다. 그 사이 날이 바뀌었으면 오늘부터 다시 보인다. */
    data object Return : DiaryListIntent
}

sealed interface DiaryListSideEffect {
    data class NavigateToEntry(val date: LocalDate) : DiaryListSideEffect

    /** [year] 가 있으면 그해 글만 모아 본다. */
    data class NavigateToFeed(val year: Int?) : DiaryListSideEffect
}

/** 글 한 편 화면. 이미 쓴 글은 읽기 모드로 열리고, 쓸 수 있는 날(시작일~오늘)이면 편집 모드로 바꿔 쓴다. */
data class DiaryEditorState(
    val date: LocalDate,
    val isLoading: Boolean = true,
    val text: String = "",
    /** 시작일부터 오늘까지만 쓸 수 있다 ([DiaryEntry.canEdit]). */
    val canEdit: Boolean = false,
    /** 편집 모드인지. 읽기 모드에서는 입력칸이 없어 키보드가 뜨지 않는다. */
    val isEditing: Boolean = false,
    /** 편집을 시작할 때의 글. 여기로 되돌릴 수 있다. */
    val startedFrom: String = "",
    /** 떠 있는 묻는 창. 평소에는 묻지 않고, 글을 잃을 수 있을 때만 묻는다. */
    val question: DiaryQuestion? = null,
    /** 화면의 글이 저장된 글과 같은지. */
    val saved: Boolean = true,
    /** 오늘 글인지. 빈 종이의 물음이 달라진다. */
    val isToday: Boolean = false,
    /** 이 글 바로 앞·뒤에 쓴 글의 날짜. 읽기 모드에서 책장처럼 넘긴다. */
    val older: LocalDate? = null,
    val newer: LocalDate? = null,
) {
    /** 이미 쓴 글을 모두 지운 상태. 실수일 수 있어, 물어보고 확인하기 전에는 저장하지 않는다. */
    val isErased: Boolean get() = text.isBlank() && startedFrom.isNotBlank()

    /** 고치기 전의 글로 되돌릴 수 있는지. */
    val canRevert: Boolean get() = hasChanges && startedFrom.isNotBlank()

    /** 이대로 끝내면 쓴 글이 지워지므로 먼저 물어야 하는지. */
    val asksBeforeFinishing: Boolean get() = isEditing && isErased

    val hasChanges: Boolean
        get() = isEditing && DiaryEntry.normalize(text) != DiaryEntry.normalize(startedFrom)

    /** 오른쪽 위에 "수정"이나 "완료"를 둘지. 아무것도 쓰지 않은 새 글에는 끝낼 것이 없다. */
    val hasAction: Boolean
        get() = canEdit && (!isEditing || text.isNotBlank() || hasChanges)
}

/** 묻는 창: 그날 글을 지우고 읽기 모드로([EraseAndRead]) 또는 화면을 닫는다([EraseAndClose]), 고치기 전으로 되돌린다([Revert]). */
enum class DiaryQuestion { EraseAndRead, EraseAndClose, Revert }

sealed interface DiaryEditorIntent {
    data class ChangeText(val text: String) : DiaryEditorIntent

    /** "수정"을 눌렀다: 편집 모드로 바꾼다. */
    data object StartEditing : DiaryEditorIntent

    /** "완료"를 눌렀다. 저장하고 읽기 모드로 바꾼다. 글을 모두 지웠으면 먼저 묻는다. */
    data object Finish : DiaryEditorIntent

    /** 뒤로 가기를 눌렀다. 저장하고 닫는다. 글을 모두 지웠으면 먼저 묻는다. */
    data object Leave : DiaryEditorIntent

    /** "되돌리기"를 눌렀다. 방금 고친 글이 사라지므로 먼저 묻는다. */
    data object AskRevert : DiaryEditorIntent

    /** 묻는 창에서 확인했다. */
    data object Confirm : DiaryEditorIntent

    /** 읽기 모드에서 앞서 쓴 글로 넘긴다. */
    data object TurnToOlder : DiaryEditorIntent

    /** 읽기 모드에서 뒤에 쓴 글로 넘긴다. */
    data object TurnToNewer : DiaryEditorIntent

    /** 묻는 창에서 "계속 쓰기". */
    data object KeepWriting : DiaryEditorIntent

    /** 화면을 떠나거나 앱이 멈출 때: 기다리지 않고 지금 저장한다. */
    data object Flush : DiaryEditorIntent
}

sealed interface DiaryEditorSideEffect {
    data object Close : DiaryEditorSideEffect
}
