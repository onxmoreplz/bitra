package com.habittracker.bitra.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.habittracker.bitra.core.database.model.JarMemberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JarMemberDao {

    /** 병의 멤버 전부 (떠난 사람 포함), 참여한 순서대로. */
    @Query("SELECT * FROM jar_members WHERE jar_id = :jarId ORDER BY joined_at, uid")
    fun observe(jarId: String): Flow<List<JarMemberEntity>>

    @Query("SELECT * FROM jar_members")
    suspend fun getAll(): List<JarMemberEntity>

    @Upsert
    suspend fun upsertAll(members: List<JarMemberEntity>)
}
