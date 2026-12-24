package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.JarMemberDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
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
        beadDropDao.observeActiveCountsSince(Long.MIN_VALUE).first()
            .firstOrNull { it.habitId == jarId }?.beadCount ?: 0

    /** 그 병의 활성 구슬 (병 순서). */
    suspend fun activeDrops(jarId: String): List<BeadDrop> =
        beadDropDao.observeActive(jarId).first().map { it.asModel() }

    /**
     * 떠난 뒤: 개인 사본을 먼저 넣고, 함께 채우던 병을 이 기기에서 내린다. 중간에 멈춰도 개인 사본이 사라지지 않게 이 순서다
     * (내리지 못한 병은 다음 동기화가 "이미 떠난 병"으로 내린다). 개인 사본을 서버에 올리는 표시는 부르는 쪽이 남긴다.
     */
    suspend fun replaceWithPersonalCopy(
        jar: Habit,
        personal: Pair<Habit, List<BeadDrop>>?,
        me: JarMember,
        now: Instant,
    ) {
        personal?.let { (habit, beads) ->
            habitDao.upsert(habit.asEntity())
            beadDropDao.upsertAll(beads.map { it.asEntity() })
        }
        jarMemberDao.upsertAll(listOf(me.copy(leftAt = now).asEntity()))
        habitDao.upsert(jar.copy(deletedAt = now).asEntity())
    }

    suspend fun saveJar(habit: Habit, members: List<JarMember>) {
        habitDao.upsert(habit.asEntity())
        jarMemberDao.upsertAll(members.map { it.asEntity() })
    }
}
