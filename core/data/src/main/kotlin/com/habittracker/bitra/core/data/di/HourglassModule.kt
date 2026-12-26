package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.HourglassRepository
import com.habittracker.bitra.core.data.repository.PreferencesHourglassRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class HourglassModule {

    @Binds
    @Singleton
    abstract fun bindHourglassRepository(impl: PreferencesHourglassRepository): HourglassRepository
}
