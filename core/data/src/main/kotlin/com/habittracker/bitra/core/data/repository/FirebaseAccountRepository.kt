package com.habittracker.bitra.core.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.habittracker.bitra.core.data.sync.DeviceSyncState
import com.habittracker.bitra.core.data.sync.RemoteSyncStore
import com.habittracker.bitra.core.data.sync.Synchronizer
import com.habittracker.bitra.core.data.sync.attempt
import com.habittracker.bitra.core.domain.Account
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase Auth(Google) 계정. 기록 동기화는 [Synchronizer] 가 맡고, 여기서는 로그인 상태와
 * 로그아웃·계정 삭제처럼 "기기 기록을 지우는" 작업의 순서를 지킨다.
 *
 * 로그아웃과 계정 삭제는 동기화를 멈춘 채 진행한다. 그 사이 다른 동기화가 돌면
 * 지운 서버 기록을 옛 사본으로 다시 올리거나, 지운 기기에 서버 기록을 다시 받아 올 수 있다.
 */
@Singleton
internal class FirebaseAccountRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: FirebaseAuth,
    private val remote: RemoteSyncStore,
    private val synchronizer: Synchronizer,
    private val device: DeviceSyncState,
    private val sharedJars: SharedJarLeaving,
) : AccountRepository {
    private val state = MutableStateFlow(auth.currentUser.asAccount())

    override val account: StateFlow<Account> = state.asStateFlow()

    init {
        // 로그인·로그아웃·계정 삭제와, 서버가 세션을 끊은 경우(계정 사용 중지 등)가 모두 여기로 온다
        auth.addAuthStateListener { state.value = it.currentUser.asAccount() }
    }

    override suspend fun signIn(credential: GoogleCredential): SignInResult =
        attempt { auth.signInWithCredential(credential.toFirebase()).await() }.fold(
            onSuccess = { result ->
                state.value = result.user.asAccount()
                SignInResult.SIGNED_IN
            },
            onFailure = {
                Log.w(TAG, "sign-in failed", it)
                SignInResult.FAILED
            },
        )

    /** 설정 화면을 떠나도 끝까지 한다: 도중에 멈추면 로그아웃이 안 되거나, 로그아웃했는데 기기에 기록이 남는다. */
    override suspend fun signOut(): SignOutResult = withContext(NonCancellable) {
        synchronizer.whilePaused { syncNow ->
            val uid = auth.currentUser?.uid
            val kept = uid != null && setUnsentAside(uid, syncNow)
            auth.signOut()
            forgetThisDevice()
            if (kept) SignOutResult.SIGNED_OUT_KEEPING else SignOutResult.SIGNED_OUT
        }
    }

    /** 남은 기록을 잠깐 올려 보고, 그래도 남으면 이 계정의 것으로 치워 둔다. 치워 두었으면 true. */
    private suspend fun setUnsentAside(uid: String, syncNow: suspend (String) -> Unit): Boolean {
        if (device.unsent().isEmpty()) return false
        attempt { withTimeoutOrNull(SIGN_OUT_SYNC_MILLIS) { syncNow(uid) } }
            .onFailure { Log.w(TAG, "sync before sign-out failed", it) }
        val unsent = device.unsent()
        if (unsent.isNotEmpty()) Log.w(TAG, "signing out with unsent records: $unsent")
        return attempt { device.keepUnsent(uid) }
            .onFailure { Log.e(TAG, "unsent records could not be kept", it) }
            .getOrDefault(false)
    }

    override suspend fun deleteAccount(credential: GoogleCredential): DeleteAccountResult {
        val user = auth.currentUser ?: return DeleteAccountResult.FAILED
        return attempt { user.reauthenticate(credential.toFirebase()).await() }.fold(
            onSuccess = { deleteEverything(user) },
            onFailure = {
                Log.w(TAG, "re-authentication failed", it)
                if (it.isUserMismatch()) DeleteAccountResult.WRONG_ACCOUNT else DeleteAccountResult.FAILED
            },
        )
    }

    /** 함께 채우는 병 → 서버 기록 → 계정 → 기기 기록 순서. 계정을 먼저 지우면 권한이 사라져 서버 기록을 지울 수 없다. */
    private suspend fun deleteEverything(user: FirebaseUser): DeleteAccountResult = synchronizer.whilePaused {
        val deleted = attempt {
            // 함께 채우는 병을 먼저: 멤버여야 내 구슬을 고칠 수 있다
            sharedJars.leaveAllForAccountDeletion(user.uid)
            remote.deleteAll(user.uid)
            user.delete().await()
        }
        if (deleted.isSuccess) {
            attempt { device.discardKept(user.uid) }
            forgetThisDevice()
            DeleteAccountResult.DELETED
        } else {
            Log.w(TAG, "account deletion failed", deleted.exceptionOrNull())
            // 서버 기록만 지워지고 계정은 남았을 수 있다. 다음 동기화가 처음처럼 기기 기록 전체를 다시 올리게 한다
            device.resyncEverythingNextTime()
            DeleteAccountResult.FAILED
        }
    }

    private suspend fun forgetThisDevice() {
        device.eraseAll()
        // 다음에 로그인 창을 열 때 방금 쓴 계정으로 자동 로그인하지 않게 한다
        attempt {
            withTimeoutOrNull(CLEAR_CREDENTIAL_MILLIS) {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    private companion object {
        const val TAG = "FirebaseAccount"

        /** 로그아웃 전에 남은 기록을 올리며 기다리는 최대 시간. 넘기면 남은 것을 치워 두고 로그아웃한다. */
        const val SIGN_OUT_SYNC_MILLIS = 5_000L

        /** 계정 선택 창이 응답하지 않아도 로그아웃은 끝난다. */
        const val CLEAR_CREDENTIAL_MILLIS = 3_000L
    }
}

private fun GoogleCredential.toFirebase(): AuthCredential = GoogleAuthProvider.getCredential(idToken, null)

private fun FirebaseUser?.asAccount(): Account =
    this?.let { Account.SignedIn(uid = it.uid, displayName = it.displayName, email = it.email) } ?: Account.Guest

/** 본인 확인 때 다른 Google 계정을 고르면 Firebase 가 이 코드로 거부한다. */
private fun Throwable.isUserMismatch(): Boolean = (this as? FirebaseAuthException)?.errorCode == "ERROR_USER_MISMATCH"
