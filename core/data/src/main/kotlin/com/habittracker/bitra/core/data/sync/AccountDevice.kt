package com.habittracker.bitra.core.data.sync

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** 이 기기의 기록이 누구의 것인지와, 로그인이 끝났을 때 기기를 비우는 일. */
interface AccountDevice {
    /** 이 기기의 기록이 속한 계정. 비회원의 기록이면 null. 기기를 다 비운 뒤에만 지워, 도중에 앱이 꺼져도 다음에 이어서 비운다. */
    var owner: String?

    /** 못 올린 기록을 [uid] 의 것으로 치워 둔다. 치워 둔 것이 있으면 true ([UnsentVault]). */
    suspend fun keepUnsent(uid: String): Boolean

    /** 이 기기의 기록과 동기화 상태를 지우고, 다음 로그인 창이 방금 쓴 계정으로 자동 로그인하지 않게 한다. */
    suspend fun forget()
}

internal class PhoneAccountDevice @Inject constructor(
    @ApplicationContext private val context: Context,
    private val state: DeviceSyncState,
) : AccountDevice {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override var owner: String?
        get() = preferences.getString(OWNER, null)
        set(value) = preferences.edit().putString(OWNER, value).apply()

    override suspend fun keepUnsent(uid: String): Boolean = state.keepUnsent(uid)

    override suspend fun forget() {
        state.eraseAll()
        owner = null
        attempt {
            withTimeoutOrNull(CLEAR_CREDENTIAL_MILLIS) {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    private companion object {
        const val FILE = "bitra_account_device"
        const val OWNER = "owner"

        /** 계정 선택 창이 응답하지 않아도 로그아웃은 끝난다. */
        const val CLEAR_CREDENTIAL_MILLIS = 3_000L
    }
}
