package com.example.habittracker.core.data.repository

import com.example.habittracker.core.model.BeadDrop
import kotlinx.coroutines.flow.Flow

interface BeadRepository {
    /** 담긴(되돌리지 않은) 구슬을 담은 순서대로. */
    fun observeDrops(habitId: String): Flow<List<BeadDrop>>

    /** 습관 id → 담긴 구슬 수. 목록 화면에서 병마다 진행도를 그린다. 구슬이 없는 습관은 키가 없다. */
    fun observeActiveCounts(): Flow<Map<String, Int>>

    suspend fun drop(habitId: String): BeadDrop

    /** 마지막 한 알을 되돌린다. 되돌릴 구슬이 없으면 null. */
    suspend fun undoLast(habitId: String): BeadDrop?
}
