package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryVolume
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** 다이어리 저장소: 하루 한 편, 쓸 수 있는 날은 시작일부터 오늘까지다 (2026-12-21). */
interface DiaryRepository {
    /** 지운 글을 뺀 모든 글, 최근 날짜부터. */
    fun observeEntries(): Flow<List<DiaryEntry>>

    /**
     * 지운 글을 뺀 최근 글 [limit] 편, 최근 날짜부터. [query] 가 있으면 그 말이 든 글만, [year] 가 있으면 그해 글만.
     * 글이 바뀌면 다시 흘려보낸다.
     */
    fun observeLatest(limit: Int, query: String = "", year: Int? = null): Flow<List<DiaryEntry>>

    /** 글이 있는 해마다 한 권, 최근 해부터. 날이 바뀌어도 다시 흘려보낸다. */
    fun observeVolumes(): Flow<List<DiaryVolume>>

    /** 그날의 글. 없거나 지웠으면 null. */
    fun observe(date: LocalDate): Flow<DiaryEntry?>

    /** 이 기기의 오늘 날짜 (날짜 경계는 기기 시간대). */
    fun today(): LocalDate

    /** 지금 시각. 자정을 막 넘긴 밤인지 볼 때 쓴다. */
    fun time(): LocalTime

    /** 쓴 시각을 보일 때의 시간대 (기기 설정). */
    fun zone(): ZoneId

    /** 지금 쓰는 다이어리의 해 ([DiaryEntry.bookYear]). */
    fun bookYear(): Int = DiaryEntry.bookYear(today(), time())

    /**
     * [date] 의 글을 [text] 로 저장한다. 비우면 글이 지워진다.
     * 쓸 수 없는 날([DiaryEntry.canEdit])이거나 바뀐 것이 없으면 아무것도 쓰지 않는다. 저장했으면 true.
     */
    suspend fun save(date: LocalDate, text: String): Boolean
}
