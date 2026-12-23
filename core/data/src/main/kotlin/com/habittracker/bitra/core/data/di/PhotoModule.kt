package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.FileFramePhotoRepository
import com.habittracker.bitra.core.data.repository.FramePhotoRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 액자 사진 저장소 연결. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class PhotoModule {
    @Binds
    abstract fun bindFramePhotoRepository(impl: FileFramePhotoRepository): FramePhotoRepository
}
