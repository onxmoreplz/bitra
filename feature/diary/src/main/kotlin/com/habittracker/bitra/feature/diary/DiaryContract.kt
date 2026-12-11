package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate

/** 다이어리 목록: 오늘 글 자리와 지난 글 (2026-12-12). */
data class DiaryListState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    /** 지운 글을 뺀 모든 글, 최근 날짜부터. 오늘 글이 있으면 맨 앞에 들어 있다. */
    val entries: List<DiaryEntry> = emptyList(),
) {
    val todayEntry: DiaryEntry? get() = entries.firstOrNull { it.date == today }

    /** 오늘을 뺀 지난 글. */
    val pastEntries: List<DiaryEntry> get() = entries.filter { it.date != today }
}

sealed interface DiaryListIntent {
    /** 오늘 카드를 눌렀다: 오늘 글을 쓰거나 이어 쓴다. */
    data object OpenToday : DiaryListIntent

    /** 지난 글 한 줄을 눌렀다. */
    data class OpenEntry(val date: LocalDate) : DiaryListIntent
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
)

sealed interface DiaryEditorIntent {
    data class ChangeText(val text: String) : DiaryEditorIntent

    /** 화면을 떠나거나 앱이 멈출 때: 기다리지 않고 지금 저장한다. */
    data object Flush : DiaryEditorIntent
}
