package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.DiaryDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.JarMemberDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import javax.inject.Inject

/** SQLite 한 쿼리의 변수 수 제한(옛 기기 999)보다 작게 나눠 묻는다. */
private const val QUERY_CHUNK = 500

/** 저장소(Repository)를 거치지 않고 DAO에 바로 쓴다. 서버에서 받은 기록을 변경 목록에 남기지 않기 위해서다. */
internal class RoomLocalSyncStore @Inject constructor(
    private val habitDao: HabitDao,
    private val beadDropDao: BeadDropDao,
    private val jarMemberDao: JarMemberDao,
    private val diaryDao: DiaryDao,
) : LocalSyncStore, LocalDiarySync by RoomLocalDiarySync(diaryDao) {

    override suspend fun allHabits(): List<Habit> = habitDao.getAll().map { it.asModel() }.filterNot { it.isShared }

    override suspend fun sharedHabits(): List<Habit> = habitDao.getAll().map { it.asModel() }.filter { it.isShared }

    override suspend fun saveMembers(members: List<JarMember>) = jarMemberDao.upsertAll(members.map { it.asEntity() })

    override suspend fun habits(ids: Collection<String>): List<Habit> =
        ids.chunked(QUERY_CHUNK).flatMap { chunk -> habitDao.getByIds(chunk) }.map { it.asModel() }

    override suspend fun saveHabits(habits: List<Habit>) = habitDao.upsertAll(habits.map { it.asEntity() })

    override suspend fun allBeads(): List<BeadDrop> {
        val shared = sharedHabits().map { it.id }.toSet()
        return beadDropDao.getAll().map { it.asModel() }.filterNot { it.habitId in shared }
    }

    override suspend fun beads(ids: Collection<String>): List<BeadDrop> =
        ids.chunked(QUERY_CHUNK).flatMap { chunk -> beadDropDao.getByIds(chunk) }.map { it.asModel() }

    override suspend fun saveBeads(beads: List<BeadDrop>) = beadDropDao.upsertAll(beads.map { it.asEntity() })

    override suspend fun discardHabits(ids: Collection<String>) {
        ids.chunked(QUERY_CHUNK).forEach { chunk ->
            beadDropDao.deleteForHabits(chunk)
            habitDao.deleteByIds(chunk)
        }
    }
}

private class RoomLocalDiarySync(private val diaryDao: DiaryDao) : LocalDiarySync {
    override suspend fun allDiaries(): List<DiaryEntry> = diaryDao.getAll().map { it.asModel() }

    override suspend fun diaries(ids: Collection<String>): List<DiaryEntry> =
        ids.chunked(QUERY_CHUNK).flatMap { chunk -> diaryDao.getByIds(chunk) }.map { it.asModel() }

    override suspend fun saveDiaries(entries: List<DiaryEntry>) = diaryDao.upsertAll(entries.map { it.asEntity() })
}
