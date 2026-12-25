package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.database.dao.ScheduleDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.Schedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

internal class OfflineFirstScheduleRepository @Inject constructor(
    private val scheduleDao: ScheduleDao,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
    private val outbox: SyncOutbox,
) : ScheduleRepository {

    override fun observeAll(): Flow<List<Schedule>> =
        timeSource.recheck(scheduleDao.observeActive())
            .map { rows -> rows.map { it.asModel() }.sortedWith(Schedule.ORDER) }

    override fun today(): LocalDate = timeSource.today()

    override suspend fun save(draft: ScheduleDraft) {
        val title = Schedule.normalize(draft.title)
        if (title.isEmpty()) return
        val existing = draft.id?.let { find(it) }
        val base = existing
            ?: Schedule(draft.id ?: idGenerator.newId(), draft.date, draft.time, title, createdAt = timeSource.now())
        val next = base.copy(
            date = draft.date,
            time = draft.time,
            title = title,
            kind = draft.kind,
            yearly = draft.yearly,
            reminder = draft.reminder,
            moreDays = draft.moreDays.coerceIn(0, Schedule.MAX_MORE_DAYS),
            endTime = draft.endTime.takeIf { draft.time != null },
        )
        when {
            existing == null -> write(next)
            next != existing -> write(next.copy(updatedAt = timeSource.after(existing.updatedAt)))
        }
    }

    override suspend fun delete(id: String) {
        val existing = find(id)?.takeIf { it.isActive } ?: return
        val at = timeSource.after(existing.updatedAt)
        write(existing.copy(updatedAt = at, deletedAt = at))
    }

    private suspend fun find(id: String): Schedule? = scheduleDao.getByIds(listOf(id)).firstOrNull()?.asModel()

    private suspend fun write(schedule: Schedule) {
        scheduleDao.upsertAll(listOf(schedule.asEntity()))
        outbox.record(SyncKind.SCHEDULE, schedule.id, schedule.updatedAt)
    }
}
