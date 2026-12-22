package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.DiaryEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** 다이어리 저장소: 하루 한 편, 쓸 수 있는 날은 오늘뿐이다 (2026-12-12). */
interface DiaryRepository {
    /** 지운 글을 뺀 모든 글, 최근 날짜부터. */
    fun observeEntries(): Flow<List<DiaryEntry>>

    /** 지운 글을 뺀 최근 글 [limit] 편, 최근 날짜부터. 글이 바뀌면 다시 흘려보낸다. */
    fun observeLatest(limit: Int): Flow<List<DiaryEntry>>

    /** 그날의 글. 없거나 지웠으면 null. */
    fun observe(date: LocalDate): Flow<DiaryEntry?>

    /** 이 기기의 오늘 날짜 (날짜 경계는 기기 시간대). */
    fun today(): LocalDate

    /**
     * [date] 의 글을 [text] 로 저장한다. 비우면 글이 지워진다.
     * 오늘이 아닌 날은 쓸 수 없고(화면을 연 채 자정이 지난 경우 포함), 바뀐 것이 없으면 아무것도 쓰지 않는다. 저장했으면 true.
     */
    suspend fun save(date: LocalDate, text: String): Boolean
}
