package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.AccountSync
import com.habittracker.bitra.core.data.repository.SynchronizerAccountSync
import com.habittracker.bitra.core.data.sync.GuestHabitGate
import com.habittracker.bitra.core.data.sync.PolicyGuestHabitGate
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 비회원 습관을 계정에 옮길 때의 무료 한도 (2026-12-16). [DataModule] 이 길어져 따로 둔다. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class GuestHabitModule {
    @Binds
    abstract fun bindGuestHabitGate(impl: PolicyGuestHabitGate): GuestHabitGate

    @Binds
    abstract fun bindAccountSync(impl: SynchronizerAccountSync): AccountSync
}
