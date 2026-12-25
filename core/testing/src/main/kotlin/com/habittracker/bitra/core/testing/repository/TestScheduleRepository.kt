package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.ScheduleDraft
import com.habittracker.bitra.core.data.repository.ScheduleRepository
import com.habittracker.bitra.core.model.Schedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

/** 메모리에 담는 일정 저장소. */
class TestScheduleRepository(private val today: LocalDate = LocalDate.parse("2026-12-22")) : ScheduleRepository {
    val schedules = MutableStateFlow<List<Schedule>>(emptyList())

    override fun observeAll(): Flow<List<Schedule>> = schedules.map { it.sortedWith(Schedule.ORDER) }

    override fun today(): LocalDate = today

    override suspend fun save(draft: ScheduleDraft) {
        val id = draft.id ?: "s${schedules.value.size + 1}"
        val saved = Schedule(id, draft.date, draft.time, Schedule.normalize(draft.title), Instant.EPOCH)
            .copy(kind = draft.kind, yearly = draft.yearly, reminder = draft.reminder)
            .copy(moreDays = draft.moreDays, endTime = draft.endTime)
        schedules.value = schedules.value.filterNot { it.id == id } + saved
    }

    override suspend fun delete(id: String) {
        schedules.value = schedules.value.filterNot { it.id == id }
    }
}
