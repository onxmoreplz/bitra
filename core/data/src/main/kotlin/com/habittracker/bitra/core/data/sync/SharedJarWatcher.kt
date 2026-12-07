package com.habittracker.bitra.core.data.sync

import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.habittracker.bitra.core.data.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * 함께 채우는 병의 실시간 받기 (2026-12-07). 앱이 화면에 있는 동안만 Firestore 를 지켜보다가,
 * 상대가 구슬을 담거나 병 정보·멤버가 바뀌면 신호를 보낸다. 실제로 받아 쓰는 일은 [SyncManager] 가 여는 동기화가 한다.
 *
 * 지켜보는 것
 * - 내가 멤버인 병 문서들 (이름·한도·봉인·멤버가 바뀌면)
 * - 그 병마다, 지켜보기 시작한 뒤 서버에 기록된 구슬 (그 전 구슬은 동기화가 이미 받았거나 곧 받는다)
 *
 * 신호만 보내고 동기화가 다시 서버에 묻는 이유: 받기·합치기·도착 시각 찍기를 한 길([SharedJarSynchronizer])로만 하려고.
 * 바뀐 문서를 두 번 읽는 비용이 들지만, 구슬 한 알이 문서 하나라 작다.
 * 백그라운드에서는 연결을 닫는다 (배터리). 다시 화면에 오면 병 문서의 첫 스냅숏이 동기화를 한 번 연다.
 */
class SharedJarWatcher @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val timeSource: TimeSource,
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun changes(uid: String): Flow<Unit> = foreground().flatMapLatest { visible ->
        if (visible) watchJars(uid) else emptyFlow()
    }

    private fun foreground(): Flow<Boolean> =
        ProcessLifecycleOwner.get().lifecycle.currentStateFlow
            .map { it.isAtLeast(Lifecycle.State.STARTED) }
            .distinctUntilChanged()

    /**
     * 병 문서들을 지켜보고, 병 목록이 바뀔 때마다 병마다의 구슬 지켜보기를 더하거나 뗀다.
     * 리스너 콜백은 메인 스레드에서 오고 정리는 수집하는 쪽에서 하므로, 구슬 리스너 목록은 잠가서 다룬다.
     */
    private fun watchJars(uid: String): Flow<Unit> = callbackFlow {
        val since = timeSource.now().let { Timestamp(it.epochSecond, it.nano) }
        val beadListeners = mutableMapOf<String, ListenerRegistration>()
        val jarListener = jars().whereArrayContains(JarDocuments.MEMBER_UIDS, uid)
            .addSnapshotListener { snapshot, error ->
                // 연결이 끊긴 경우: 실시간 받기만 멈추고, 동기화는 다음 기회(앱을 다시 열거나 기록을 바꿀 때)에 한다
                if (error != null) Log.w(TAG, "watching jars failed", error)
                if (snapshot == null) return@addSnapshotListener
                val ids = snapshot.documents.map { it.id }.toSet()
                synchronized(beadListeners) {
                    (beadListeners.keys - ids).forEach { beadListeners.remove(it)?.remove() }
                    (ids - beadListeners.keys).forEach { id ->
                        beadListeners[id] = watchNewBeads(id, since) { trySend(Unit) }
                    }
                }
                if (!snapshot.metadata.hasPendingWrites()) trySend(Unit)
            }
        awaitClose {
            jarListener.remove()
            synchronized(beadListeners) { beadListeners.values.forEach { it.remove() } }
        }
    }

    /** 지켜보기 시작한 뒤 서버에 기록된 구슬만. 이 기기가 막 쓴 것(아직 서버에 안 간 것)은 건너뛴다. */
    private fun watchNewBeads(jarId: String, since: Timestamp, signal: () -> Unit): ListenerRegistration =
        jars().document(jarId).collection(JarDocuments.BEADS)
            .whereGreaterThan(FirestoreDocuments.SYNCED_AT, since)
            .addSnapshotListener { snapshot, error ->
                // 떠난 병이면 권한이 없어 실패한다. 병 목록 스냅숏이 곧 이 리스너를 뗀다
                if (error != null) Log.w(TAG, "watching beads failed", error)
                val changed = snapshot?.documentChanges?.isNotEmpty() == true
                if (changed && snapshot?.metadata?.hasPendingWrites() == false) signal()
            }

    private fun jars() = firestore.collection(JarDocuments.JARS)

    private companion object {
        const val TAG = "SharedJarWatcher"
    }
}
