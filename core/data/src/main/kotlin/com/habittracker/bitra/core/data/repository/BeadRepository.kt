package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface BeadRepository {
    /** 담긴(되돌리지 않은) 구슬을 담은 순서대로. */
    fun observeDrops(habitId: String): Flow<List<BeadDrop>>

    /** 습관 id → 담긴 구슬 수. 목록 화면에서 병마다 진행도를 그린다. 구슬이 없는 습관은 키가 없다. */
    fun observeActiveCounts(): Flow<Map<String, Int>>

    /** [since] 이후에 담은 습관별 구슬 수. 구슬이 없는 습관은 키가 없다. */
    fun observeActiveCountsSince(since: Instant): Flow<Map<String, Int>>

    /** 습관 id → 기념일 구슬의 자리와 모양. 자리는 뒤에서부터 센다 ([EventBeads.fromLast]). 없는 습관은 키가 없다. */
    fun observeEventBeads(): Flow<Map<String, Map<Int, EventBead>>>

    /**
     * 내가 기념일 구슬을 받은 날들 (장식장). 습관을 지워도 그날 받은 구슬은 남고, 함께 채우는 병에서 상대가 받은 것은 세지 않는다.
     * 되돌리면 그날 다른 구슬을 담지 않은 한 사라진다.
     */
    fun observeEarnedEventDays(): Flow<Set<LocalDate>>

    suspend fun drop(habitId: String, fromWidget: Boolean = false): BeadDrop

    /**
     * 구슬이 멈춘 위치를 저장한다 (ARCH-05). 이미 위치가 있는 구슬은 덮어쓰지 않는다.
     *
     * 새 구슬이 떨어지면 아래 구슬도 조금씩 밀리지만, 그때마다 다시 저장하면 한 알에 최대 100행이 바뀌고
     * 로그인 후에는 그만큼 서버 쓰기가 생긴다. 그래서 처음 멈춘 위치만 남긴다.
     */
    suspend fun saveRestingPositions(positions: Map<String, BeadPosition>)

    /** 병 크기가 바뀐 습관의 구슬 위치를 비운다. 다음에 열면 장면이 새 병에서 다시 쌓는다. */
    suspend fun clearRestingPositions(habitId: String)

    /** 구슬 한 알의 메모를 쓰거나 고친다. 비우면 메모를 지운다. 지운(되돌린) 구슬이면 아무것도 하지 않는다. */
    suspend fun saveNote(beadId: String, note: String?)

    /** 마지막 한 알을 되돌린다. 되돌릴 구슬이 없으면 null. */
    suspend fun undoLast(habitId: String): BeadDrop?
}
