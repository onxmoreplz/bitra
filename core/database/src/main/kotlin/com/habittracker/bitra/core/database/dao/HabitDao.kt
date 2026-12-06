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
}
