package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.data.repository.OfflineFirstDiaryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DiaryDataModule {

    @Binds
    abstract fun bindDiaryRepository(impl: OfflineFirstDiaryRepository): DiaryRepository
}
