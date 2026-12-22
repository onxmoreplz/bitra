package com.habittracker.bitra.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.habittracker.bitra.core.database.model.ScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {

    /** 지운 일정을 뺀 전부. */
    @Query("SELECT * FROM schedules WHERE deleted_at IS NULL")
    fun observeActive(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<ScheduleEntity>

    /** 동기화용: 지운 일정까지 전부. */
    @Query("SELECT * FROM schedules")
    suspend fun getAll(): List<ScheduleEntity>

    @Upsert
    suspend fun upsertAll(schedules: List<ScheduleEntity>)
}
