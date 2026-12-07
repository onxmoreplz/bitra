package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.JarMemberDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * 함께 채우는 병을 이 기기 DB 에 읽고 쓰는 일. 서버에서 확인을 마친 결과만 쓰므로 변경 목록(SyncOutbox)에 남기지 않는다.
 */
internal class SharedJarDeviceStore @Inject constructor(
    private val habitDao: HabitDao,
    private val beadDropDao: BeadDropDao,
    private val jarMemberDao: JarMemberDao,
) {
    fun observeMembers(jarId: String): Flow<List<JarMember>> =
        jarMemberDao.observe(jarId).map { members -> members.map { it.asModel() } }

    suspend fun members(jarId: String): List<JarMember> = observeMembers(jarId).first()

    suspend fun habit(jarId: String): Habit? = habitDao.observe(jarId).first()?.asModel()

    /** 이 기기에 지우지 않은 병으로 있는가 (이미 참여한 병의 초대를 다시 열었을 때). */
    suspend fun isActiveJar(jarId: String): Boolean = habit(jarId)?.isActive == true

    suspend fun activeBeadCount(jarId: String): Int =
        beadDropDao.observeActiveCounts().first().firstOrNull { it.habitId == jarId }?.beadCount ?: 0

    suspend fun saveJar(habit: Habit, members: List<JarMember>) {
        habitDao.upsert(habit.asEntity())
        jarMemberDao.upsertAll(members.map { it.asEntity() })
    }
}
