package com.habittracker.bitra.core.data.testdouble

import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.DiaryDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.ScheduleDao
import com.habittracker.bitra.core.database.model.BeadDropEntity
import com.habittracker.bitra.core.database.model.DiaryEntryEntity
import com.habittracker.bitra.core.database.model.HabitBeadCount
import com.habittracker.bitra.core.database.model.HabitEntity
import com.habittracker.bitra.core.database.model.ScheduleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Room 쿼리와 같은 의미로 동작하는 메모리 구현. SQL 자체는 Room 컴파일 단계가 검증한다. */
class FakeHabitDao : HabitDao {
    private val rows = MutableStateFlow<Map<String, HabitEntity>>(emptyMap())

    override fun observeActive(): Flow<List<HabitEntity>> =
        rows.map { all -> all.values.filter { it.deletedAt == null }.sortedBy { it.createdAt } }

    override fun observe(id: String): Flow<HabitEntity?> = rows.map { it[id] }

    override suspend fun countOwned(uid: String): Int = rows.value.values.count {
        it.deletedAt == null && (it.sharedJarId == null || it.sharedOwnerUid == null || it.sharedOwnerUid == uid)
    }

    override suspend fun countJoined(uid: String): Int = rows.value.values.count {
        it.deletedAt == null && it.sharedJarId != null && it.sharedOwnerUid != null && it.sharedOwnerUid != uid
    }

    override suspend fun getAll(): List<HabitEntity> = rows.value.values.toList()

    override suspend fun getByIds(ids: List<String>): List<HabitEntity> = ids.mapNotNull { rows.value[it] }

    override suspend fun upsert(habit: HabitEntity) {
        rows.value = rows.value + (habit.id to habit)
    }

    override suspend fun upsertAll(habits: List<HabitEntity>) = habits.forEach { upsert(it) }
}

class FakeBeadDropDao : BeadDropDao {
    private val rows = MutableStateFlow<Map<String, BeadDropEntity>>(emptyMap())

    override fun observeActive(habitId: String): Flow<List<BeadDropEntity>> = rows.map { all ->
        all.values
            .filter { it.habitId == habitId && it.deletedAt == null }
            .sortedWith(compareBy<BeadDropEntity> { it.droppedAt }.thenBy { it.id })
    }

    override fun observeActiveCountsSince(since: Long): Flow<List<HabitBeadCount>> = rows.map { all ->
        all.values
            .filter { it.deletedAt == null && it.droppedAt >= since }
            .groupingBy { it.habitId }
            .eachCount()
            .map { (habitId, count) -> HabitBeadCount(habitId, count) }
    }

    override suspend fun activeSince(since: Long): List<BeadDropEntity> =
        rows.value.values.filter { it.deletedAt == null && it.droppedAt >= since }

    override suspend fun getByIds(ids: List<String>): List<BeadDropEntity> = ids.mapNotNull { rows.value[it] }

    override suspend fun latestActive(habitId: String): BeadDropEntity? = rows.value.values
        .filter { it.habitId == habitId && it.deletedAt == null }
        .maxWithOrNull(compareBy<BeadDropEntity> { it.droppedAt }.thenBy { it.id })

    override suspend fun latestActiveOwnedBy(habitId: String, ownerUid: String): BeadDropEntity? =
        rows.value.values
            .filter { it.habitId == habitId && it.ownerUid == ownerUid && it.deletedAt == null }
            .maxWithOrNull(compareBy<BeadDropEntity> { it.droppedAt }.thenBy { it.id })

    override suspend fun getAll(): List<BeadDropEntity> = rows.value.values.toList()

    override suspend fun clearRestingPositions(habitId: String, now: Long) {
        rows.value = rows.value.mapValues { (_, row) ->
            if (row.habitId == habitId && row.deletedAt == null) {
                row.copy(restX = null, restY = null, restZ = null, updatedAt = now)
            } else {
                row
            }
        }
    }

    override suspend fun upsert(drop: BeadDropEntity) {
        rows.value = rows.value + (drop.id to drop)
    }

    override suspend fun upsertAll(drops: List<BeadDropEntity>) = drops.forEach { upsert(it) }
}

/** 다이어리 DAO 의 메모리 구현. */
class FakeDiaryDao : DiaryDao {
    private val rows = MutableStateFlow<Map<String, DiaryEntryEntity>>(emptyMap())

    override fun observeActive(): Flow<List<DiaryEntryEntity>> =
        rows.map { all -> all.values.filter { it.deletedAt == null }.sortedByDescending { it.dateEpochDay } }

    override fun observeWrittenDays(): Flow<List<Long>> = observeActive().map { rows -> rows.map { it.dateEpochDay } }

    override fun observeLatest(
        limit: Int,
        pattern: String,
        fromDay: Long,
        toDay: Long,
    ): Flow<List<DiaryEntryEntity>> {
        val word = pattern.removeSurrounding("%").replace(Regex("""\\(.)"""), "$1")
        return observeActive().map { rows ->
            rows.filter { word in it.body && it.dateEpochDay in fromDay..toDay }.take(limit)
        }
    }

    override suspend fun get(id: String): DiaryEntryEntity? = rows.value[id]

    override fun observeActiveById(id: String): Flow<DiaryEntryEntity?> =
        rows.map { all -> all[id]?.takeIf { it.deletedAt == null } }

    override suspend fun getByIds(ids: List<String>): List<DiaryEntryEntity> = ids.mapNotNull { rows.value[it] }

    override suspend fun getAll(): List<DiaryEntryEntity> = rows.value.values.toList()

    override suspend fun upsert(entry: DiaryEntryEntity) {
        rows.value = rows.value + (entry.id to entry)
    }

    override suspend fun upsertAll(entries: List<DiaryEntryEntity>) {
        rows.value = rows.value + entries.associateBy { it.id }
    }
}

/** 일정 DAO 의 메모리 구현. */
class FakeScheduleDao : ScheduleDao {
    private val rows = MutableStateFlow<Map<String, ScheduleEntity>>(emptyMap())

    override fun observeActive(): Flow<List<ScheduleEntity>> =
        rows.map { all -> all.values.filter { it.deletedAt == null } }

    override suspend fun getByIds(ids: List<String>): List<ScheduleEntity> = ids.mapNotNull { rows.value[it] }

    override suspend fun getAll(): List<ScheduleEntity> = rows.value.values.toList()

    override suspend fun upsertAll(schedules: List<ScheduleEntity>) {
        rows.value = rows.value + schedules.associateBy { it.id }
    }
}
