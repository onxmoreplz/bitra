package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

/** 달력 일정 저장소 (2026-12-22). 화면은 로그인 여부와 무관하게 기기 DB 만 읽는다. */
interface ScheduleRepository {
    /** 지운 일정을 뺀 전부, [Schedule.ORDER] 순. */
    fun observeAll(): Flow<List<Schedule>>

    /** 이 기기의 오늘 날짜. */
    fun today(): LocalDate

    /** 새 일정을 적거나 있는 일정을 고친다. 이름이 비었거나 바뀐 것이 없으면 아무것도 쓰지 않는다. */
    suspend fun save(draft: ScheduleDraft)

    suspend fun delete(id: String)
}

/** 적거나 고칠 일정. [id] 가 null 이면 새 일정이다. */
data class ScheduleDraft(
    val id: String?,
    val date: LocalDate,
    val time: LocalTime?,
    val title: String,
    val kind: ScheduleKind = ScheduleKind.EVENT,
    val yearly: Boolean = false,
    val reminder: ScheduleReminder = ScheduleReminder.NONE,
    val moreDays: Long = 0,
    val endTime: LocalTime? = null,
)
