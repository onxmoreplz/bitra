package com.habittracker.bitra.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.habittracker.bitra.core.database.model.BeadDropEntity
import com.habittracker.bitra.core.database.model.HabitBeadCount
import kotlinx.coroutines.flow.Flow

@Dao
interface BeadDropDao {

    /** 병에 쌓인 순서 = 이 기기에 들어온 순서 (BeadDrop.JAR_ORDER). 개인 병은 담은 순서와 같다. */
    @Query(
        "SELECT * FROM bead_drops WHERE habit_id = :habitId AND deleted_at IS NULL " +
            "ORDER BY COALESCE(received_at, dropped_at), id",
    )
    fun observeActive(habitId: String): Flow<List<BeadDropEntity>>

    /**
     * [since](epoch millis) 이후에 담은 습관별 구슬 수. 구슬이 없는 습관은 결과에 없다.
     * 목록 화면의 "오늘 담았는지"에 쓰고, 전체 수는 [Long.MIN_VALUE] 로 센다.
     */
    @Query(
        "SELECT habit_id, COUNT(*) AS bead_count FROM bead_drops " +
            "WHERE deleted_at IS NULL AND dropped_at >= :since GROUP BY habit_id",
    )
    fun observeActiveCountsSince(since: Long): Flow<List<HabitBeadCount>>

    /**
     * [since](epoch millis) 이후로 적혔거나 이 기기에 들어온 모든 습관의 활성 구슬, 병에 쌓인 순서로.
     * 기념일 구슬과 뒷날로 적힌 구슬을 찾는다.
     */
    @Query(
        "SELECT * FROM bead_drops WHERE deleted_at IS NULL AND (dropped_at >= :since OR received_at >= :since) " +
            "ORDER BY COALESCE(received_at, dropped_at), id",
    )
    fun observeActiveSince(since: Long): Flow<List<BeadDropEntity>>

    /** 되돌리기 대상: 마지막으로 담은 활성 구슬. */
    @Query(
        "SELECT * FROM bead_drops WHERE habit_id = :habitId AND deleted_at IS NULL " +
            "ORDER BY dropped_at DESC, id DESC LIMIT 1",
    )
    suspend fun latestActive(habitId: String): BeadDropEntity?

    /** 함께 채우는 병의 되돌리기 대상: [ownerUid] 가 마지막으로 담은 활성 구슬 (자기 구슬만 되돌린다). */
    @Query(
        "SELECT * FROM bead_drops WHERE habit_id = :habitId AND owner_uid = :ownerUid AND deleted_at IS NULL " +
            "ORDER BY dropped_at DESC, id DESC LIMIT 1",
    )
    suspend fun latestActiveOwnedBy(habitId: String, ownerUid: String): BeadDropEntity?

    @Query("SELECT * FROM bead_drops WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<BeadDropEntity>

    /** 동기화용: 삭제된 기록까지 전부. */
    @Query("SELECT * FROM bead_drops")
    suspend fun getAll(): List<BeadDropEntity>

    /** 병 크기가 바뀌면 옛 병 기준 좌표가 맞지 않아서, 활성 구슬의 정지 위치를 비운다. */
    @Query(
        "UPDATE bead_drops SET rest_x = NULL, rest_y = NULL, rest_z = NULL, updated_at = :now " +
            "WHERE habit_id = :habitId AND deleted_at IS NULL",
    )
    suspend fun clearRestingPositions(habitId: String, now: Long)

    @Upsert
    suspend fun upsert(drop: BeadDropEntity)

    @Upsert
    suspend fun upsertAll(drops: List<BeadDropEntity>)
}
