package com.habittracker.bitra.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** 이 기기에 저장된 습관·구슬 기록을 지운다. 로그아웃·계정 삭제 때 쓴다. */
class LocalDataEraser @Inject constructor(private val database: HabitTrackerDatabase) {
    suspend fun eraseAll() = withContext(Dispatchers.IO) { database.clearAllTables() }

    /**
     * 그 습관들과 구슬 기록을 아예 지운다 (소프트 삭제가 아님). 서버에 올린 적 없는 이 기기의 습관을 계정에 옮기지 않을 때만 쓴다
     * (2026-12-16, 무료 한도). 서버에 없는 기록이라 다른 기기와 병합할 일이 없다.
     */
    suspend fun eraseHabits(ids: Collection<String>) = withContext(Dispatchers.IO) {
        database.runInTransaction {
            val db = database.openHelper.writableDatabase
            ids.chunked(QUERY_CHUNK).forEach { chunk ->
                val args = chunk.toTypedArray<Any?>()
                val marks = chunk.joinToString(",") { "?" }
                db.execSQL("DELETE FROM bead_drops WHERE habit_id IN ($marks)", args)
                db.execSQL("DELETE FROM habits WHERE id IN ($marks)", args)
            }
        }
    }

    private companion object {
        /** SQLite 한 문장의 변수 수 제한(옛 기기 999)보다 작게 나눈다. */
        const val QUERY_CHUNK = 500
    }
}
