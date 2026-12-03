package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.database.LocalDataEraser
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.Entitlements
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/**
 * Firebase Auth 를 붙이기 전까지 쓰는 임시 계정. 서버 없이 이 기기 안에서만 "로그인한 척" 한다.
 * 로그인·로그아웃·계정 삭제 화면 흐름을 실기기에서 확인하기 위한 것이며, 출시 전에 반드시 교체한다 (docs/release.md).
 *
 * 로그아웃·계정 삭제 때 기기 기록을 지우는 부분은 실제 구현에서도 그대로 쓴다.
 */
internal class PlaceholderAccountRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val eraser: LocalDataEraser,
) : AccountRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(readAccount())

    override val account: StateFlow<Account> = state.asStateFlow()

    override suspend fun signIn(credential: GoogleCredential): SignInResult {
        val account = Account.SignedIn(
            uid = PLACEHOLDER_UID,
            displayName = credential.displayName,
            email = credential.email,
        )
        preferences.edit()
            .putString(KEY_NAME, account.displayName)
            .putString(KEY_EMAIL, account.email)
            .putBoolean(KEY_SIGNED_IN, true)
            .apply()
        state.value = account
        return SignInResult.SIGNED_IN
    }

    override suspend fun signOut() {
        eraser.eraseAll()
        clear()
    }

    override suspend fun deleteAccount(): DeleteAccountResult {
        // 실제 구현: 서버의 기록과 Auth 계정을 먼저 지우고, 성공했을 때만 기기 기록을 지운다
        delay(FAKE_SERVER_MILLIS)
        eraser.eraseAll()
        clear()
        return DeleteAccountResult.DELETED
    }

    private fun clear() {
        preferences.edit().remove(KEY_SIGNED_IN).remove(KEY_NAME).remove(KEY_EMAIL).apply()
        state.value = Account.Guest
    }

    private fun readAccount(): Account = if (preferences.getBoolean(KEY_SIGNED_IN, false)) {
        Account.SignedIn(
            uid = PLACEHOLDER_UID,
            displayName = preferences.getString(KEY_NAME, null),
            email = preferences.getString(KEY_EMAIL, null),
        )
    } else {
        Account.Guest
    }

    private companion object {
        const val FILE = "bitra_placeholder_account"
        const val KEY_SIGNED_IN = "signed_in"
        const val KEY_NAME = "name"
        const val KEY_EMAIL = "email"
        const val PLACEHOLDER_UID = "placeholder"
        const val FAKE_SERVER_MILLIS = 600L
    }
}

/** Credential Manager 를 붙이기 전까지 쓰는 임시 계정 선택 창. 고르는 과정 없이 시험용 계정을 돌려준다. */
internal class PlaceholderGoogleCredentialRequester @Inject constructor() : GoogleCredentialRequester {
    override suspend fun request(activity: Context): GoogleCredential? {
        delay(FAKE_PICKER_MILLIS)
        return GoogleCredential(idToken = "placeholder", displayName = "Test user", email = "test@bitra.app")
    }

    private companion object {
        const val FAKE_PICKER_MILLIS = 400L
    }
}

/** 결제를 붙이기 전까지 쓰는 구현. 유료 권한이 없다. */
internal class FreeEntitlementRepository @Inject constructor() : EntitlementRepository {
    override val entitlements: Flow<Entitlements> = flowOf(Entitlements.NONE)
}
