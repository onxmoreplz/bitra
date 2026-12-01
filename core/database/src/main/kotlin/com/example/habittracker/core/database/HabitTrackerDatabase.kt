package com.example.habittracker.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.habittracker.core.database.dao.BeadDropDao
import com.example.habittracker.core.database.dao.HabitDao
import com.example.habittracker.core.database.model.BeadDropEntity
import com.example.habittracker.core.database.model.HabitEntity

@Database(
    entities = [HabitEntity::class, BeadDropEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class HabitTrackerDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    abstract fun beadDropDao(): BeadDropDao
}
