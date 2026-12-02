package com.habittracker.bitra.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.habittracker.bitra.core.database.model.BeadDropEntity
import com.habittracker.bitra.core.database.model.HabitBeadCount
import kotlinx.coroutines.flow.Flow

@Dao
interface BeadDropDao {

    @Query("SELECT * FROM bead_drops WHERE habit_id = :habitId AND deleted_at IS NULL ORDER BY dropped_at, id")
    fun observeActive(habitId: String): Flow<List<BeadDropEntity>>

    /** 습관별 담긴 구슬 수. 구슬이 없는 습관은 결과에 없다. */
    @Query("SELECT habit_id, COUNT(*) AS bead_count FROM bead_drops WHERE deleted_at IS NULL GROUP BY habit_id")
    fun observeActiveCounts(): Flow<List<HabitBeadCount>>

    /** [since](epoch millis) 이후에 담은 습관별 구슬 수. 목록 화면의 "오늘 담았는지"에 쓴다. */
    @Query(
        "SELECT habit_id, COUNT(*) AS bead_count FROM bead_drops " +
            "WHERE deleted_at IS NULL AND dropped_at >= :since GROUP BY habit_id",
    )
    fun observeActiveCountsSince(since: Long): Flow<List<HabitBeadCount>>

    /** 되돌리기 대상: 마지막으로 담은 활성 구슬. */
    @Query(
        "SELECT * FROM bead_drops WHERE habit_id = :habitId AND deleted_at IS NULL " +
            "ORDER BY dropped_at DESC, id DESC LIMIT 1",
    )
    suspend fun latestActive(habitId: String): BeadDropEntity?

    @Query("SELECT * FROM bead_drops WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<BeadDropEntity>

    /** 동기화용: 삭제된 기록까지 전부. */
    @Query("SELECT * FROM bead_drops")
    suspend fun getAll(): List<BeadDropEntity>

    @Upsert
    suspend fun upsert(drop: BeadDropEntity)

    @Upsert
    suspend fun upsertAll(drops: List<BeadDropEntity>)
}
