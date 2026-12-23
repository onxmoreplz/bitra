package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.CredentialManagerGoogleRequester
import com.habittracker.bitra.core.data.repository.EntitlementRepository
import com.habittracker.bitra.core.data.repository.FirebaseAccountRepository
import com.habittracker.bitra.core.data.repository.PlayEntitlementRepository
import com.habittracker.bitra.core.data.repository.GoogleCredentialRequester
import com.habittracker.bitra.core.data.repository.FirestoreSharedJarRepository
import com.habittracker.bitra.core.data.repository.HabitLocks
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.SubscriptionHabitLocks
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
import android.content.Context
import com.habittracker.bitra.core.data.time.DeviceUptime
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.PreferencesTimeAnchorStore
import com.habittracker.bitra.core.data.time.TimeAnchorStore
import com.habittracker.bitra.core.data.time.TrustedClock
import com.habittracker.bitra.core.data.time.Uptime
import com.habittracker.bitra.core.domain.HabitLimitPolicy
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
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
    abstract fun bindHabitLocks(impl: SubscriptionHabitLocks): HabitLocks

    companion object {
        @Provides
        @Singleton
        fun provideTimeAnchorStore(@ApplicationContext context: Context): TimeAnchorStore =
            PreferencesTimeAnchorStore(context)

        @Provides
        @Singleton
        fun provideUptime(@ApplicationContext context: Context): Uptime = DeviceUptime(context)

        /** 기기 날짜를 바꿔도 영향받지 않는 시계 (서버 시각 기준, [TrustedClock]). */
        @Provides
        @Singleton
        fun provideClock(anchors: TimeAnchorStore, uptime: Uptime): Clock =
            TrustedClock(Clock.systemDefaultZone(), anchors, uptime)

        @Provides
        fun provideIdGenerator(): IdGenerator = IdGenerator.Uuid

        @Provides
        fun provideHabitLimitPolicy(): HabitLimitPolicy = HabitLimitPolicy()
    }
}
