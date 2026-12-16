package com.habittracker.bitra.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.habittracker.bitra.core.database.model.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits WHERE deleted_at IS NULL ORDER BY created_at")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observe(id: String): Flow<HabitEntity?>

    @Query("SELECT COUNT(*) FROM habits WHERE deleted_at IS NULL")
    suspend fun countActive(): Int

    /**
     * 내가 직접 만든 습관 수: 개인 병과 내가 만든 함께 채우는 병 (소유자를 모르는 옛 병 포함). 무료 회원의 만들기 한도 기준.
     */
    @Query(
        "SELECT COUNT(*) FROM habits WHERE deleted_at IS NULL " +
            "AND (shared_jar_id IS NULL OR shared_owner_uid IS NULL OR shared_owner_uid = :uid)",
    )
    suspend fun countOwned(uid: String): Int

    /** 다른 사람이 만든 함께 채우는 병에 참여한 수. 무료 회원의 참여 한도 기준. */
    @Query(
        "SELECT COUNT(*) FROM habits WHERE deleted_at IS NULL AND shared_jar_id IS NOT NULL " +
            "AND shared_owner_uid IS NOT NULL AND shared_owner_uid != :uid",
    )
    suspend fun countJoined(uid: String): Int

    /** 동기화용: 삭제된 기록까지 전부. */
    @Query("SELECT * FROM habits")
    suspend fun getAll(): List<HabitEntity>

    /** 동기화용: 서버에서 받은 습관과 같은 id의 로컬 기록. 삭제된 기록도 포함한다. */
    @Query("SELECT * FROM habits WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<HabitEntity>

    @Upsert
    suspend fun upsert(habit: HabitEntity)

    @Upsert
    suspend fun upsertAll(habits: List<HabitEntity>)

    /**
     * 기록을 아예 지운다 (소프트 삭제가 아님). 서버에 올린 적 없는 이 기기의 습관을 계정에 옮기지 않을 때만 쓴다
     * ([com.habittracker.bitra.core.domain.GuestHabitTrim]). 서버에 없는 기록이라 다른 기기와 병합할 일이 없다.
     */
    @Query("DELETE FROM habits WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
