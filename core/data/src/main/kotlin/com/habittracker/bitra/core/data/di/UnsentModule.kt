package com.habittracker.bitra.core.data.di

import com.google.firebase.auth.FirebaseAuth
import com.habittracker.bitra.core.data.sync.AccountDevice
import com.habittracker.bitra.core.data.sync.PhoneAccountDevice
import com.habittracker.bitra.core.data.sync.RoomUnsentVault
import com.habittracker.bitra.core.data.sync.UnsentVault
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 지금 로그인한 계정의 uid. 비회원이면 null. 계정 저장소를 쓰면 동기화와 서로 물려(의존 순환) 작은 창구만 둔다. */
fun interface SignedInUid {
    fun get(): String?
}

/** 로그아웃 때 못 올린 기록을 치워 두는 곳 (2026-12-27). */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class UnsentModule {
    @Binds
    abstract fun bindUnsentVault(impl: RoomUnsentVault): UnsentVault

    @Binds
    abstract fun bindAccountDevice(impl: PhoneAccountDevice): AccountDevice

    companion object {
        @Provides
        fun provideSignedInUid(auth: FirebaseAuth): SignedInUid = SignedInUid { auth.currentUser?.uid }
    }
}
