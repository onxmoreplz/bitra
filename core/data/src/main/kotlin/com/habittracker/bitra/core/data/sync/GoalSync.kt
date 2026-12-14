package com.habittracker.bitra.core.data.sync

import java.time.Instant
import java.time.YearMonth

/** 다이어리 월 목표 한 달치. 지운 목표는 빈 글로 남겨서 다른 기기에도 지운 것이 전해진다. */
data class MonthlyGoal(val month: YearMonth, val text: String, val updatedAt: Instant) {
    val syncId: String get() = month.toString()
}

/** 이 기기의 월 목표 (지운 것 포함). 서버에서 받아 쓸 때는 [SyncOutbox] 에 남기지 않는다. */
interface LocalGoalSync {
    fun allGoals(): List<MonthlyGoal>

    fun saveGoals(goals: List<MonthlyGoal>)
}

/** 서버의 월 목표 (`users/{uid}/goals/{yyyy-MM}`). 실패하면 예외를 던진다. */
interface RemoteGoalStore {
    suspend fun pullGoals(uid: String, after: Instant?): Pulled<MonthlyGoal>

    suspend fun pushGoals(uid: String, goals: List<MonthlyGoal>)
}
