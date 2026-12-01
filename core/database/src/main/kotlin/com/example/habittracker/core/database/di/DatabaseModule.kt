package com.example.habittracker.core.database.di

import android.content.Context
import androidx.room.Room
import com.example.habittracker.core.database.HabitTrackerDatabase
import com.example.habittracker.core.database.dao.BeadDropDao
import com.example.habittracker.core.database.dao.HabitDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {

    private const val DATABASE_NAME = "habit-tracker.db"

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HabitTrackerDatabase =
        Room.databaseBuilder(context, HabitTrackerDatabase::class.java, DATABASE_NAME).build()

    @Provides
    fun provideHabitDao(database: HabitTrackerDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideBeadDropDao(database: HabitTrackerDatabase): BeadDropDao = database.beadDropDao()
}
