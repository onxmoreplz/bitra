package com.example.habittracker.core.data.di

import com.example.habittracker.core.data.repository.AccountRepository
import com.example.habittracker.core.data.repository.BeadRepository
import com.example.habittracker.core.data.repository.EntitlementRepository
import com.example.habittracker.core.data.repository.FreeEntitlementRepository
import com.example.habittracker.core.data.repository.GuestAccountRepository
import com.example.habittracker.core.data.repository.HabitRepository
import com.example.habittracker.core.data.repository.OfflineFirstBeadRepository
import com.example.habittracker.core.data.repository.OfflineFirstHabitRepository
import com.example.habittracker.core.data.time.IdGenerator
import com.example.habittracker.core.domain.HabitLimitPolicy
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds
    abstract fun bindHabitRepository(impl: OfflineFirstHabitRepository): HabitRepository

    @Binds
    abstract fun bindBeadRepository(impl: OfflineFirstBeadRepository): BeadRepository

    // TODO(auth): Firebase Auth 연결 시 교체
    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: GuestAccountRepository): AccountRepository

    // TODO(billing): Play Billing 연결 시 교체
    @Binds
    abstract fun bindEntitlementRepository(impl: FreeEntitlementRepository): EntitlementRepository

    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()

        @Provides
        fun provideIdGenerator(): IdGenerator = IdGenerator.Uuid

        @Provides
        fun provideHabitLimitPolicy(): HabitLimitPolicy = HabitLimitPolicy()
    }
}
