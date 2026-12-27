package com.habittracker.bitra.core.database

import android.content.Context
import androidx.room.Room
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.DiaryDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.ScheduleDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** 치워 둔 DB 하나의 창구. Room 을 모르는 모듈에서도 쓸 수 있게 DAO 만 내준다. */
class KeptRecords internal constructor(database: HabitTrackerDatabase) {
    val habits: HabitDao = database.habitDao()
    val beads: BeadDropDao = database.beadDropDao()
    val diaries: DiaryDao = database.diaryDao()
    val schedules: ScheduleDao = database.scheduleDao()
}

/**
 * 로그아웃한 계정이 서버에 못 올린 기록을 담아 두는 DB (2026-12-27). 계정마다 파일이 따로라 다른 계정과 섞이지 않고,
 * 본래 DB 와 구조·마이그레이션이 같아서 앱을 업데이트한 뒤에도 그대로 열린다. 쓸 때만 열고 닫는다.
 */
class KeptDatabases @Inject constructor(@ApplicationContext private val context: Context) {

    fun exists(uid: String): Boolean = context.getDatabasePath(name(uid)).exists()

    suspend fun <T> use(uid: String, block: suspend (KeptRecords) -> T): T {
        val database = Room.databaseBuilder(context, HabitTrackerDatabase::class.java, name(uid))
            .apply { ALL_MIGRATIONS.forEach { addMigrations(it) } }
            .build()
        return try {
            block(KeptRecords(database))
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { database.close() }
        }
    }

    suspend fun delete(uid: String) {
        withContext(Dispatchers.IO) { context.deleteDatabase(name(uid)) }
    }

    private fun name(uid: String) = "kept-$uid.db"
}
