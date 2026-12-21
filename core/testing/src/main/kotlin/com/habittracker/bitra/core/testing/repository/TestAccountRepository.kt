package com.habittracker.bitra.core.testing.repository

import android.content.Context
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.DeleteAccountResult
import com.habittracker.bitra.core.data.repository.GoogleCredential
import com.habittracker.bitra.core.data.repository.GoogleCredentialRequester
import com.habittracker.bitra.core.data.repository.SignInResult
import com.habittracker.bitra.core.data.repository.SignOutResult
import com.habittracker.bitra.core.domain.Account
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** 메모리 계정. 다음 결과를 [nextSignIn]·[nextSignOut]·[nextDelete] 로 정해 실패 흐름도 시험한다. */
class TestAccountRepository(initial: Account = Account.Guest) : AccountRepository {
    override val account: MutableStateFlow<Account> = MutableStateFlow(initial)
    var nextSignIn: SignInResult = SignInResult.SIGNED_IN
    var nextSignOut: SignOutResult = SignOutResult.SIGNED_OUT
    var nextDelete: DeleteAccountResult = DeleteAccountResult.DELETED
    var signOutCount = 0
        private set

    /** 계정 삭제 때 본인 확인으로 받은 계정. */
    var deleteCredential: GoogleCredential? = null
        private set

    override suspend fun signIn(credential: GoogleCredential): SignInResult {
        if (nextSignIn == SignInResult.SIGNED_IN) {
            account.value = Account.SignedIn("uid", credential.displayName, credential.email)
        }
        return nextSignIn
    }

    /** 설정하면 [signOut] 이 이 값이 끝날 때까지 기다린다 (로그아웃이 오래 걸리는 동안의 화면을 시험하려고). */
    var signOutGate: CompletableDeferred<Unit>? = null

    /** 마지막 [signOut] 이 force 였는지. */
    var lastSignOutForced = false
        private set

    override suspend fun signOut(force: Boolean): SignOutResult {
        signOutCount++
        lastSignOutForced = force
        signOutGate?.await()
        if (force || nextSignOut == SignOutResult.SIGNED_OUT) {
            account.value = Account.Guest
            return SignOutResult.SIGNED_OUT
        }
        return nextSignOut
    }

    override suspend fun deleteAccount(credential: GoogleCredential): DeleteAccountResult {
        deleteCredential = credential
        if (nextDelete == DeleteAccountResult.DELETED) account.value = Account.Guest
        return nextDelete
    }
}

/** 정해 둔 계정을 돌려주는 계정 선택 창. [result] 가 null 이면 사용자가 닫은 것. */
class TestGoogleCredentialRequester(
    var result: GoogleCredential? = GoogleCredential("token", "Ada", "ada@example.com"),
) : GoogleCredentialRequester {
    override suspend fun request(activity: Context): GoogleCredential? = result
}
