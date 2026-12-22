package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.BundledHolidayRepository
import com.habittracker.bitra.core.data.repository.HolidayRepository
import com.habittracker.bitra.core.data.repository.OfflineFirstScheduleRepository
import com.habittracker.bitra.core.data.repository.ScheduleRepository
import com.habittracker.bitra.core.data.sync.FirestoreScheduleStore
import com.habittracker.bitra.core.data.sync.LocalScheduleSync
import com.habittracker.bitra.core.data.sync.RemoteScheduleStore
import com.habittracker.bitra.core.data.sync.RoomLocalScheduleSync
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 달력 일정의 저장·동기화 연결. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ScheduleModule {
    @Binds
    abstract fun bindScheduleRepository(impl: OfflineFirstScheduleRepository): ScheduleRepository

    @Binds
    abstract fun bindHolidayRepository(impl: BundledHolidayRepository): HolidayRepository

    @Binds
    abstract fun bindLocalScheduleSync(impl: RoomLocalScheduleSync): LocalScheduleSync

    @Binds
    abstract fun bindRemoteScheduleStore(impl: FirestoreScheduleStore): RemoteScheduleStore
}
