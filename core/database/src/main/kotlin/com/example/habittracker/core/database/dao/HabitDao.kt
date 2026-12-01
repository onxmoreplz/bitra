package com.example.habittracker.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.habittracker.core.database.model.HabitEntity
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

    @Upsert
    suspend fun upsert(habit: HabitEntity)

    @Upsert
    suspend fun upsertAll(habits: List<HabitEntity>)
}
