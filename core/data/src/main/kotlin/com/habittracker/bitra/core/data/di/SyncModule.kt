package com.habittracker.bitra.core.data.di

import com.habittracker.bitra.core.data.sync.FirestoreSharedJarRemote
import com.habittracker.bitra.core.data.sync.FirestoreSyncStore
import com.habittracker.bitra.core.data.sync.LocalSyncStore
import com.habittracker.bitra.core.data.sync.PreferencesSyncCursors
import com.habittracker.bitra.core.data.sync.PreferencesSyncOutbox
import com.habittracker.bitra.core.data.sync.RemoteSyncStore
import com.habittracker.bitra.core.data.sync.RoomLocalSyncStore
import com.habittracker.bitra.core.data.sync.SharedJarRemote
import com.habittracker.bitra.core.data.sync.SyncCursors
import com.habittracker.bitra.core.data.sync.SyncOutbox
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SyncModule {

    @Binds
    abstract fun bindLocalSyncStore(impl: RoomLocalSyncStore): LocalSyncStore

    @Binds
    abstract fun bindSharedJarRemote(impl: FirestoreSharedJarRemote): SharedJarRemote

    @Binds
    abstract fun bindRemoteSyncStore(impl: FirestoreSyncStore): RemoteSyncStore

    @Binds
    @Singleton
    abstract fun bindSyncOutbox(impl: PreferencesSyncOutbox): SyncOutbox

    @Binds
    @Singleton
    abstract fun bindSyncCursors(impl: PreferencesSyncCursors): SyncCursors
}
