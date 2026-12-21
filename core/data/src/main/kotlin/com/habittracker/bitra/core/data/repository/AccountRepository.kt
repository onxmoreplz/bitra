package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.Entitlements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 로그인 상태와 계정 작업. 화면은 로그인 여부와 무관하게 늘 기기 DB(Room)만 읽는다 (AGENTS.md 계정·저장 규칙).
 *
 * 로그인은 두 단계다: 화면이 [GoogleCredentialRequester] 로 Google 계정을 고르게 하고(계정 선택 창은 Activity가 필요),
 * 받은 [GoogleCredential] 을 [signIn] 에 넘긴다. ViewModel이 Activity를 들고 있지 않게 하려고 나눴다.
 */
interface AccountRepository {
    val account: StateFlow<Account>

    suspend fun signIn(credential: GoogleCredential): SignInResult

    /**
     * 로그아웃. 기록은 서버 백업에 남고, 이 기기에서는 지운다 (다음 사람이 보지 않게).
     * 아직 올리지 못한 기록이 있으면(오프라인 등) 지우면 사라지므로 로그아웃하지 않고 [SignOutResult.NOT_BACKED_UP] 을 돌려준다.
     * [force] 는 사용자가 "올리지 못한 기록이 사라진다"는 것을 알고 고른 경우다: 동기화 없이 바로 로그아웃한다.
     */
    suspend fun signOut(force: Boolean = false): SignOutResult

    /**
     * 계정과 서버 백업, 이 기기의 기록을 모두 지운다. 되돌릴 수 없다.
     * 지우기 직전에 Google 계정을 다시 고르게 해서 받은 [credential] 로 본인 확인을 한다
     * (Firebase 는 로그인한 지 오래되면 계정 삭제를 거부한다).
     */
    suspend fun deleteAccount(credential: GoogleCredential): DeleteAccountResult
}

/** Google 계정 선택 창에서 받은 값. [idToken] 으로 서버(Firebase Auth)에 로그인한다. */
data class GoogleCredential(
    val idToken: String,
    val displayName: String?,
    val email: String?,
)

/** Google 계정 선택 창 (Credential Manager). 사용자가 닫으면 null. 실패하면 예외를 던진다. */
interface GoogleCredentialRequester {
    suspend fun request(activity: Context): GoogleCredential?
}

enum class SignInResult { SIGNED_IN, FAILED }

enum class SignOutResult {
    SIGNED_OUT,

    /** 아직 서버에 올리지 못한 기록이 있어 로그아웃하지 않았다. */
    NOT_BACKED_UP,
}

enum class DeleteAccountResult {
    DELETED,

    /** 본인 확인 때 로그인한 계정과 다른 Google 계정을 골랐다. */
    WRONG_ACCOUNT,
    FAILED,
}

interface EntitlementRepository {
    val entitlements: Flow<Entitlements>
}
