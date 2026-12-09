package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.billing.PlaySubscriptionStore
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 결제 연결. [DataModule] 이 함수 수 제한에 닿아 따로 둔다. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class BillingModule {
    @Binds
    abstract fun bindSubscriptionStore(impl: PlaySubscriptionStore): SubscriptionStore
}
