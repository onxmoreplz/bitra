package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.domain.SyncMerger
import com.habittracker.bitra.core.model.Syncable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 이 기기 DB와 서버를 한 번 맞춘다. 순서는 받기 → 합치기 → 올리기다.
 *
 * 1. 받기: 서버에서 지난번 이후 바뀐 기록만 받는다. 이 계정으로 처음이면 전부 받아 로컬 전체와 합친다.
 *    그래서 비로그인 때 만든 기록이 로그인하면서 서버로 올라간다 (AGENTS.md 계정·저장 규칙).
 * 2. 합치기: [SyncMerger] (id 기준, 늦게 바뀐 쪽이 이긴다). 서버 쪽이 이기면 로컬 DB에 쓴다.
 * 3. 올리기: [SyncOutbox] 에 남은 로컬 변경을 올린다. 받기를 먼저 해서, 다른 기기의 새 기록을 옛 사본으로 덮을 틈을 줄인다.
 * 4. 함께 채우는 병: [SharedJarSynchronizer] 가 같은 순서로 `jars/{jarId}` 와 맞춘다.
 *
 * 한계: 받기와 올리기 사이(보통 1초 미만)에 다른 기기가 같은 기록을 바꾸면 이 기기의 값이 덮어쓴다.
 * 기록 하나를 두 기기에서 동시에 고칠 일이 드물어(구슬은 기기마다 새 id) 서버 트랜잭션 비용을 쓰지 않았다.
 */
@Singleton
class Synchronizer @Inject constructor(
    private val local: LocalSyncStore,
    private val remote: RemoteSyncStore,
    private val outbox: SyncOutbox,
    private val cursors: SyncCursors,
    private val shared: SharedJarSynchronizer,
    private val goals: GoalSynchronizer,
) {
    private val mutex = Mutex()

    private val habits = KindAccess(
        kind = SyncKind.HABIT,
        pull = remote::pullHabits,
        all = local::allHabits,
        byIds = local::habits,
        save = local::saveHabits,
    )
    private val beads = KindAccess(
        kind = SyncKind.BEAD,
        pull = remote::pullBeads,
        all = local::allBeads,
        byIds = local::beads,
        save = local::saveBeads,
    )

    private val diaries = KindAccess(
        kind = SyncKind.DIARY,
        pull = remote::pullDiaries,
        all = local::allDiaries,
        byIds = local::diaries,
        save = local::saveDiaries,
    )

    /** 실패하면 예외를 던진다. 받은 만큼은 반영되고, 못 올린 변경은 [SyncOutbox] 에 남아 다음에 올라간다. */
    suspend fun sync(uid: String) = mutex.withLock { syncLocked(uid) }

    /**
     * 동기화를 멈춘 채 [block] 을 실행한다. 로그아웃·계정 삭제가 진행 중인 동기화와 엇갈리지 않게 하려는 것이다
     * (예: 서버 기록을 지운 직후 다른 동기화가 옛 기록을 다시 올리는 일).
     * [block] 안에서는 [sync] 를 부르면 같은 잠금을 기다리며 멈추므로, 인자로 받은 함수로 동기화한다.
     */
    suspend fun <T> whilePaused(block: suspend (syncNow: suspend (uid: String) -> Unit) -> T): T =
        mutex.withLock { block(::syncLocked) }

    private suspend fun syncLocked(uid: String) {
        pullAndMerge(uid, habits)
        pullAndMerge(uid, beads)
        pullAndMerge(uid, diaries)
        pushOutbox(uid)
        pushDiaries(uid)
        // 함께 채우는 병은 개인 기록과 다른 경로(jars/{jarId})라 따로 맞춘다. 개인 병을 먼저 끝내서,
        // 함께 채우는 병 쪽이 실패해도(오프라인, 이미 떠난 병 등) 개인 기록의 백업은 막히지 않게 한다
        shared.sync(uid)
        // 월 목표는 맨 뒤: 실패해도(서버 규칙을 아직 게시하지 않은 경우 등) 위의 기록은 올라가 있다
        goals.sync(uid)
    }

    private suspend fun <T : Syncable> pullAndMerge(uid: String, access: KindAccess<T>) {
        val after = cursors.lastPulled(uid, access.kind)
        val pulled = access.pull(uid, after)
        val localItems = if (after == null) access.all() else access.byIds(pulled.items.map { it.syncId })
        val result = SyncMerger.merge(localItems, pulled.items)
        val localById = localItems.associateBy { it.syncId }
        val changed = result.merged.filter { localById[it.syncId] != it }
        if (changed.isNotEmpty()) access.save(changed)
        // 받은 기준을 옮기기 전에 올릴 것을 변경 목록에 남긴다. 올리다 실패해도 다음 동기화가 이어서 올린다
        result.toUpload.forEach { outbox.record(access.kind, it.syncId, it.syncUpdatedAt) }
        pulled.latestSyncedAt?.let { cursors.setLastPulled(uid, access.kind, it) }
    }

    private suspend fun pushDiaries(uid: String) {
        val pending = outbox.pending(SyncKind.DIARY)
        if (pending.isEmpty()) return
        val entries = local.diaries(pending.keys)
        remote.pushDiaries(uid, entries)
        outbox.markUploaded(SyncKind.DIARY, pending + entries.associate { it.syncId to it.updatedAt })
    }

    private suspend fun pushOutbox(uid: String) {
        val pendingHabits = outbox.pending(SyncKind.HABIT)
        val pendingBeads = outbox.pending(SyncKind.BEAD)
        if (pendingHabits.isEmpty() && pendingBeads.isEmpty()) return
        val habitsToPush = local.habits(pendingHabits.keys)
        val beadsToPush = local.beads(pendingBeads.keys)
        remote.push(uid, habitsToPush, beadsToPush)
        // 로컬에 없는 항목은 올릴 것이 없으니 남긴 시각 그대로 지운다. 있는 항목은 실제로 올린 시각으로 지운다
        outbox.markUploaded(SyncKind.HABIT, pendingHabits + habitsToPush.associate { it.id to it.updatedAt })
        outbox.markUploaded(SyncKind.BEAD, pendingBeads + beadsToPush.associate { it.id to it.updatedAt })
    }

    private class KindAccess<T : Syncable>(
        val kind: SyncKind,
        val pull: suspend (String, Instant?) -> Pulled<T>,
        val all: suspend () -> List<T>,
        val byIds: suspend (Collection<String>) -> List<T>,
        val save: suspend (List<T>) -> Unit,
    )
}
