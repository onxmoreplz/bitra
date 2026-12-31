package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.BirthdayRepository
import com.habittracker.bitra.core.data.repository.PreferencesBirthdayRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class BirthdayModule {

    @Binds
    @Singleton
    abstract fun bindBirthdayRepository(impl: PreferencesBirthdayRepository): BirthdayRepository
}
