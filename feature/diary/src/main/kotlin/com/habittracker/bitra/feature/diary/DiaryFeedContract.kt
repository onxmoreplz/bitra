package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import java.time.LocalDate

/** 모아보기 (2026-12-22 요청): 지난 글을 최근 날짜부터 이어 보고, 낱말로 찾는 화면. */
data class DiaryFeedState(
    val isLoading: Boolean = true,
    /** 보관함에서 꺼낸 권. 그 반기의 글만 모아 보고 찾는다. 지금 쓰는 권에서는 null 이라 모든 글을 본다. */
    val book: DiaryHalf? = null,
    /** 찾기 칸을 열었는지. 돋보기를 눌러야 열린다. */
    val isSearchOpen: Boolean = false,
    /** 찾는 말. 비어 있으면 모든 글을 보인다. */
    val query: String = "",
    /** 지금까지 읽은 글, 최근 날짜부터. */
    val entries: List<DiaryEntry> = emptyList(),
    /** 아직 읽지 않은 더 오래된 글이 있는지. */
    val hasMore: Boolean = false,
    /** 지난 오늘에 쓴 글. 찾는 중에는 보이지 않는다. */
    val memory: DiaryMemory? = null,
) {
    val isSearching: Boolean get() = query.isNotBlank()
}

/** 일 년 전 오늘, 그날 글이 없으면 한 달 전 오늘의 글. */
data class DiaryMemory(val since: Since, val entry: DiaryEntry) {
    enum class Since { Year, Month }

    companion object {
        fun of(yearAgo: DiaryEntry?, monthAgo: DiaryEntry?): DiaryMemory? =
            yearAgo?.let { DiaryMemory(Since.Year, it) } ?: monthAgo?.let { DiaryMemory(Since.Month, it) }
    }
}

sealed interface DiaryFeedIntent {
    /** 돋보기를 눌러 찾기 칸을 여닫는다. 닫으면 찾던 말도 지워 모든 글로 돌아간다. */
    data object ToggleSearch : DiaryFeedIntent

    /** 찾는 말을 적는다. */
    data class Search(val query: String) : DiaryFeedIntent

    /** 읽은 글의 끝 가까이까지 내려왔다: 다음 쪽을 읽는다. */
    data object ScrollNearEnd : DiaryFeedIntent

    data class OpenEntry(val date: LocalDate) : DiaryFeedIntent
}

sealed interface DiaryFeedSideEffect {
    data class NavigateToEntry(val date: LocalDate) : DiaryFeedSideEffect
}

internal object DiaryFeedReducer {
    const val MAX_QUERY = 40

    /** [limit] 편보다 한 편 더 읽어 온 [rows] 로 다음 쪽이 있는지 안다. */
    fun loaded(state: DiaryFeedState, rows: List<DiaryEntry>, limit: Int): DiaryFeedState =
        state.copy(isLoading = false, entries = rows.take(limit), hasMore = rows.size > limit)

    fun reduce(state: DiaryFeedState, intent: DiaryFeedIntent): DiaryFeedState = when (intent) {
        DiaryFeedIntent.ToggleSearch -> state.copy(isSearchOpen = !state.isSearchOpen, query = "")
        is DiaryFeedIntent.Search -> state.copy(query = intent.query.take(MAX_QUERY))
        DiaryFeedIntent.ScrollNearEnd, is DiaryFeedIntent.OpenEntry -> state
    }

    fun withMemory(state: DiaryFeedState, memory: DiaryMemory?): DiaryFeedState = state.copy(memory = memory)
}
