package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.network.AndroidNetworkStatus
import com.habittracker.bitra.core.data.network.NetworkStatus
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NetworkModule {
    @Binds
    abstract fun bindNetworkStatus(impl: AndroidNetworkStatus): NetworkStatus
}
