package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.DiaryGoalRepository
import com.habittracker.bitra.core.data.repository.PreferencesDiaryGoalRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 다이어리 목표 저장소 연결. DataModule 의 함수가 많아져 따로 둔다. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class DiaryGoalModule {
    @Binds
    abstract fun bindDiaryGoalRepository(impl: PreferencesDiaryGoalRepository): DiaryGoalRepository
}
