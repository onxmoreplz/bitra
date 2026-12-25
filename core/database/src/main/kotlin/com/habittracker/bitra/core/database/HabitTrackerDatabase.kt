package com.habittracker.bitra.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.DiaryDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.JarMemberDao
import com.habittracker.bitra.core.database.dao.ScheduleDao
import com.habittracker.bitra.core.database.model.BeadDropEntity
import com.habittracker.bitra.core.database.model.DiaryEntryEntity
import com.habittracker.bitra.core.database.model.HabitEntity
import com.habittracker.bitra.core.database.model.JarMemberEntity
import com.habittracker.bitra.core.database.model.ScheduleEntity

@Database(
    entities = [
        HabitEntity::class,
        BeadDropEntity::class,
        JarMemberEntity::class,
        DiaryEntryEntity::class,
        ScheduleEntity::class,
    ],
    version = 10,
    exportSchema = true,
)
abstract class HabitTrackerDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    abstract fun beadDropDao(): BeadDropDao

    abstract fun jarMemberDao(): JarMemberDao

    abstract fun diaryDao(): DiaryDao

    abstract fun scheduleDao(): ScheduleDao
}
