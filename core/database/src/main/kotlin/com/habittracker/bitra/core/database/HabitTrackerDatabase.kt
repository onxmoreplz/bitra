package com.habittracker.bitra.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.JarMemberDao
import com.habittracker.bitra.core.database.model.BeadDropEntity
import com.habittracker.bitra.core.database.model.HabitEntity
import com.habittracker.bitra.core.database.model.JarMemberEntity

@Database(
    entities = [HabitEntity::class, BeadDropEntity::class, JarMemberEntity::class],
    version = 6,
    exportSchema = true,
)
abstract class HabitTrackerDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    abstract fun beadDropDao(): BeadDropDao

    abstract fun jarMemberDao(): JarMemberDao
}
