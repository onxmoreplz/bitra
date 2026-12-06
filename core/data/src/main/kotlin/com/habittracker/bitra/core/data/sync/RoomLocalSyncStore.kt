package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.Habit
import javax.inject.Inject

/** 저장소(Repository)를 거치지 않고 DAO에 바로 쓴다. 서버에서 받은 기록을 변경 목록에 남기지 않기 위해서다. */
internal class RoomLocalSyncStore @Inject constructor(
    private val habitDao: HabitDao,
    private val beadDropDao: BeadDropDao,
) : LocalSyncStore {

    override suspend fun allHabits(): List<Habit> = habitDao.getAll().map { it.asModel() }

    override suspend fun habits(ids: Collection<String>): List<Habit> =
        ids.chunked(QUERY_CHUNK).flatMap { chunk -> habitDao.getByIds(chunk) }.map { it.asModel() }

    override suspend fun saveHabits(habits: List<Habit>) = habitDao.upsertAll(habits.map { it.asEntity() })

    override suspend fun allBeads(): List<BeadDrop> = beadDropDao.getAll().map { it.asModel() }

    override suspend fun beads(ids: Collection<String>): List<BeadDrop> =
        ids.chunked(QUERY_CHUNK).flatMap { chunk -> beadDropDao.getByIds(chunk) }.map { it.asModel() }

    override suspend fun saveBeads(beads: List<BeadDrop>) = beadDropDao.upsertAll(beads.map { it.asEntity() })

    private companion object {
        /** SQLite 한 쿼리의 변수 수 제한(옛 기기 999)보다 작게 나눠 묻는다. */
        const val QUERY_CHUNK = 500
    }
}
