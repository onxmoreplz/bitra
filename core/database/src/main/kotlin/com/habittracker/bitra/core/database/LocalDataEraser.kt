package com.habittracker.bitra.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** 이 기기에 저장된 습관·구슬 기록을 모두 지운다. 로그아웃·계정 삭제 때 쓴다. */
class LocalDataEraser @Inject constructor(private val database: HabitTrackerDatabase) {
    suspend fun eraseAll() = withContext(Dispatchers.IO) { database.clearAllTables() }
}
