package com.habittracker.bitra.core.database.di

import android.content.Context
import androidx.room.Room
import com.habittracker.bitra.core.database.HabitTrackerDatabase
import com.habittracker.bitra.core.database.ALL_MIGRATIONS
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.DiaryDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.dao.JarMemberDao
import com.habittracker.bitra.core.database.dao.ScheduleDao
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
        Room.databaseBuilder(context, HabitTrackerDatabase::class.java, DATABASE_NAME)
            .apply { ALL_MIGRATIONS.forEach { addMigrations(it) } }
            .build()

    @Provides
    fun provideHabitDao(database: HabitTrackerDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideBeadDropDao(database: HabitTrackerDatabase): BeadDropDao = database.beadDropDao()

    @Provides
    fun provideJarMemberDao(database: HabitTrackerDatabase): JarMemberDao = database.jarMemberDao()

    @Provides
    fun provideDiaryDao(database: HabitTrackerDatabase): DiaryDao = database.diaryDao()

    @Provides
    fun provideScheduleDao(database: HabitTrackerDatabase): ScheduleDao = database.scheduleDao()
}
