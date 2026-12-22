package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.model.Schedule
import java.time.Instant

/** 이 기기의 일정 (지운 것 포함). 서버에서 받아 쓸 때는 [SyncOutbox] 에 남기지 않는다. */
interface LocalScheduleSync {
    suspend fun allSchedules(): List<Schedule>

    suspend fun schedules(ids: Collection<String>): List<Schedule>

    suspend fun saveSchedules(schedules: List<Schedule>)
}

/** 서버의 일정 (`users/{uid}/schedules/{id}`). 실패하면 예외를 던진다. */
interface RemoteScheduleStore {
    suspend fun pullSchedules(uid: String, after: Instant?): Pulled<Schedule>

    suspend fun pushSchedules(uid: String, schedules: List<Schedule>)
}
