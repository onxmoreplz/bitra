package com.habittracker.bitra.core.data.sync

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.domain.Account
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 언제 동기화할지 정한다. 로그인한 동안에만 돈다.
 *
 * - 앱을 켤 때와 로그인한 직후: 서버의 새 기록을 받고 남은 변경을 올린다.
 * - 이 기기에서 기록이 바뀔 때: 잠깐 모았다가(구슬을 연달아 담거나, 담은 뒤 정지 위치가 저장되는 것) 한 번에 올린다.
 * - 실패하면(오프라인 등) 간격을 늘려 가며 다시 시도한다. 그 사이 네트워크가 돌아오거나 새 변경이 생기면 그때 바로 다시 시도한다.
 *
 * - 함께 채우는 병: 앱이 화면에 있는 동안 상대의 변경이 서버에 올라오면 받는다 ([SharedJarWatcher], 2026-12-07).
 *
 * 한계: 개인 병의 다른 기기 변경은 앱을 다시 켜거나 이 기기에서 기록을 바꿀 때 받는다 (실시간 구독은 함께 채우는 병만).
 */
@Singleton
class SyncManager @Inject constructor(
    private val accountRepository: AccountRepository,
    private val synchronizer: Synchronizer,
    private val outbox: SyncOutbox,
    private val sharedJarWatcher: SharedJarWatcher,
    private val networkReturn: NetworkReturn,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    fun start() {
        scope.launch {
            accountRepository.account
                .map { (it as? Account.SignedIn)?.uid }
                .distinctUntilChanged()
                .flatMapLatest { uid ->
                    if (uid == null) {
                        // 로그아웃하면 다시 시도하며 돌던 것도 그만두게 한다. 아무것도 보내지 않으면 옛 계정으로 계속 돈다
                        flowOf(null)
                    } else {
                        merge(outbox.changes.onStart { emit(Unit) }, sharedJarWatcher.changes(uid))
                            .debounce(CHANGE_DEBOUNCE_MILLIS)
                            .map { uid }
                    }
                }
                .collectLatest { uid -> if (uid != null) syncWithRetry(uid) }
        }
    }

    private suspend fun syncWithRetry(uid: String) {
        var wait = FIRST_RETRY_MILLIS
        var retry = true
        while (retry) {
            val failure = attempt { synchronizer.sync(uid) }.exceptionOrNull()
            retry = failure != null && !failure.isPermanent()
            failure?.let { Log.w(TAG, "sync failed", it) }
            if (retry) {
                networkReturn.waitUpTo(wait)
                wait = (wait * 2).coerceAtMost(MAX_RETRY_MILLIS)
            }
        }
    }

    /** 다시 해도 같은 결과인 실패(권한 거부·로그인 만료). 서버 읽기·쓰기 비용과 배터리만 쓰므로 다음 변경이나 앱 시작 때까지 쉰다. */
    private fun Throwable.isPermanent(): Boolean =
        this is FirebaseFirestoreException && code in PERMANENT_CODES

    private companion object {
        const val TAG = "SyncManager"
        val PERMANENT_CODES = setOf(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            FirebaseFirestoreException.Code.UNAUTHENTICATED,
        )
        const val CHANGE_DEBOUNCE_MILLIS = 2_000L
        const val FIRST_RETRY_MILLIS = 10_000L
        const val MAX_RETRY_MILLIS = 10 * 60_000L
    }
}
