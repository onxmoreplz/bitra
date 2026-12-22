package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate

/** 모아보기 (2026-12-22 요청): 지난 글을 최근 날짜부터 이어 보는 화면. */
data class DiaryFeedState(
    val isLoading: Boolean = true,
    /** 지금까지 읽은 글, 최근 날짜부터. */
    val entries: List<DiaryEntry> = emptyList(),
    /** 아직 읽지 않은 더 오래된 글이 있는지. */
    val hasMore: Boolean = false,
)

sealed interface DiaryFeedIntent {
    /** 읽은 글의 끝 가까이까지 내려왔다: 다음 쪽을 읽는다. */
    data object ScrollNearEnd : DiaryFeedIntent

    data class OpenEntry(val date: LocalDate) : DiaryFeedIntent
}

sealed interface DiaryFeedSideEffect {
    data class NavigateToEntry(val date: LocalDate) : DiaryFeedSideEffect
}

internal object DiaryFeedReducer {
    /** [limit] 편보다 한 편 더 읽어 온 [rows] 로 다음 쪽이 있는지 안다. */
    fun loaded(state: DiaryFeedState, rows: List<DiaryEntry>, limit: Int): DiaryFeedState =
        state.copy(isLoading = false, entries = rows.take(limit), hasMore = rows.size > limit)
}
