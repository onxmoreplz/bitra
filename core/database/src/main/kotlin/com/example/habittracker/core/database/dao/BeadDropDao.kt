package com.example.habittracker.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.habittracker.core.database.model.BeadDropEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BeadDropDao {

    @Query("SELECT * FROM bead_drops WHERE habit_id = :habitId AND deleted_at IS NULL ORDER BY dropped_at, id")
    fun observeActive(habitId: String): Flow<List<BeadDropEntity>>

    /** 되돌리기 대상: 마지막으로 담은 활성 구슬. */
    @Query(
        "SELECT * FROM bead_drops WHERE habit_id = :habitId AND deleted_at IS NULL " +
            "ORDER BY dropped_at DESC, id DESC LIMIT 1",
    )
    suspend fun latestActive(habitId: String): BeadDropEntity?

    /** 동기화용: 삭제된 기록까지 전부. */
    @Query("SELECT * FROM bead_drops")
    suspend fun getAll(): List<BeadDropEntity>

    @Upsert
    suspend fun upsert(drop: BeadDropEntity)

    @Upsert
    suspend fun upsertAll(drops: List<BeadDropEntity>)
}
