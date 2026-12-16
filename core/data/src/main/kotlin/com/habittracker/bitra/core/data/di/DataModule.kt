package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.CredentialManagerGoogleRequester
import com.habittracker.bitra.core.data.repository.EntitlementRepository
import com.habittracker.bitra.core.data.repository.FirebaseAccountRepository
import com.habittracker.bitra.core.data.repository.PlayEntitlementRepository
import com.habittracker.bitra.core.data.repository.GoogleCredentialRequester
import com.habittracker.bitra.core.data.repository.FirestoreSharedJarRepository
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.data.repository.OfflineFirstBeadRepository
import com.habittracker.bitra.core.data.repository.OfflineFirstHabitRepository
import com.habittracker.bitra.core.data.repository.AppEntryRepository
import com.habittracker.bitra.core.data.repository.OnboardingRepository
import com.habittracker.bitra.core.data.repository.PreferencesAppEntryRepository
import com.habittracker.bitra.core.data.repository.PreferencesOnboardingRepository
import com.habittracker.bitra.core.data.repository.PreferencesReminderRepository
import com.habittracker.bitra.core.data.repository.PreferencesSettingsRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.domain.HabitLimitPolicy
import dagger.Binds
import com.habittracker.bitra.core.data.repository.AccountSync
import com.habittracker.bitra.core.data.repository.SynchronizerAccountSync
import com.habittracker.bitra.core.data.sync.GuestHabitGate
import com.habittracker.bitra.core.data.sync.PolicyGuestHabitGate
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
    abstract fun bindSharedJarRepository(impl: FirestoreSharedJarRepository): SharedJarRepository

    @Binds
    abstract fun bindBeadRepository(impl: OfflineFirstBeadRepository): BeadRepository

    @Binds
    @Singleton
    abstract fun bindOnboardingRepository(impl: PreferencesOnboardingRepository): OnboardingRepository

    @Binds
    @Singleton
    abstract fun bindAppEntryRepository(impl: PreferencesAppEntryRepository): AppEntryRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: PreferencesSettingsRepository): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: FirebaseAccountRepository): AccountRepository

    @Binds
    abstract fun bindGoogleCredentialRequester(impl: CredentialManagerGoogleRequester): GoogleCredentialRequester

    @Binds
    abstract fun bindReminderRepository(impl: PreferencesReminderRepository): ReminderRepository

    @Binds
    abstract fun bindEntitlementRepository(impl: PlayEntitlementRepository): EntitlementRepository

    @Binds
    abstract fun bindGuestHabitGate(impl: PolicyGuestHabitGate): GuestHabitGate

    @Binds
    abstract fun bindAccountSync(impl: SynchronizerAccountSync): AccountSync


    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()

        @Provides
        fun provideIdGenerator(): IdGenerator = IdGenerator.Uuid

        @Provides
        fun provideHabitLimitPolicy(): HabitLimitPolicy = HabitLimitPolicy()
    }
}
