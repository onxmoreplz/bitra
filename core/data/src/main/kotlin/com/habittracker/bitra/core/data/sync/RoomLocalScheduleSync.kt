package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.database.dao.ScheduleDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.Schedule
import javax.inject.Inject

internal class RoomLocalScheduleSync @Inject constructor(private val dao: ScheduleDao) : LocalScheduleSync {
    override suspend fun allSchedules(): List<Schedule> = dao.getAll().map { it.asModel() }

    override suspend fun schedules(ids: Collection<String>): List<Schedule> =
        ids.chunked(CHUNK).flatMap { dao.getByIds(it) }.map { it.asModel() }

    override suspend fun saveSchedules(schedules: List<Schedule>) = dao.upsertAll(schedules.map { it.asEntity() })

    private companion object {
        /** SQLite 한 쿼리의 변수 수 제한(옛 기기 999)보다 작게 나눠 묻는다. */
        const val CHUNK = 500
    }
}
