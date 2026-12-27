package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.domain.GuestHabitTrim
import com.habittracker.bitra.core.domain.SyncMerger
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.Syncable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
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
 * 종류(습관·구슬 / 다이어리 / 함께 채우는 병 / 일정 / 월 목표)는 서로를 막지 않는다. 서버가 한 종류를 거절해도 나머지는 올라간다.
 * 로그아웃할 때 못 올려 치워 둔 기록([UnsentVault])은 다시 로그인한 뒤 맨 먼저 되돌린다 (2026-12-27).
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
    followers: SyncFollowers,
    private val guestGate: GuestHabitGate = GuestHabitGate.UNLIMITED,
) {
    private val shared = followers.sharedJars
    private val goals = followers.goals
    private val schedules = followers.schedules
    private val vault = followers.vault
    private val mutex = Mutex()

    /** 지금 도는 동기화. 로그아웃·계정 삭제가 기다리지 않고 멈출 수 있게 둔다 ([whilePaused]). */
    @Volatile
    private var running: Job? = null
    private val pauses = AtomicInteger()

    /** 이번 동기화에서 되돌린, 전에 로그아웃하며 치워 둔 습관. 무료 한도로 지우지 않는다 ([trimGuestHabits]). */
    private var returned: Set<String> = emptySet()

    /** 이 프로세스에서 한 번이라도 동기화를 끝낸 계정. 습관을 만들기 전에 서버 기록을 받았는지 볼 때 쓴다 ([hasSynced]). */
    private val syncedUids: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private val habits = KindAccess(
        kind = SyncKind.HABIT,
        pull = remote::pullHabits,
        all = local::allHabits,
        byIds = local::habits,
        save = local::saveHabits,
        firstMergeTrim = ::trimGuestHabits,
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

    /**
     * 실패하면 예외를 던진다. 받은 만큼은 반영되고, 못 올린 변경은 [SyncOutbox] 에 남아 다음에 올라간다.
     * 도는 중에 로그아웃·계정 삭제가 시작되면 [SyncInterruptedException] 으로 그만둔다.
     */
    suspend fun sync(uid: String) = mutex.withLock {
        try {
            coroutineScope {
                running = coroutineContext.job
                if (pauses.get() > 0) throw SyncInterruptedException()
                syncLocked(uid)
            }
        } catch (e: CancellationException) {
            // 부른 쪽이 취소된 것이면 취소로 두고, 로그아웃이 멈춘 것이면 실패로 알린다
            throw if (currentCoroutineContext().isActive) SyncInterruptedException(e) else e
        } finally {
            running = null
        }
    }

    /** 앱을 켠 뒤 이 계정의 병을 한 번이라도 다 받았는가. 로그아웃·계정 삭제([whilePaused]) 뒤에는 다시 false. */
    fun hasSynced(uid: String): Boolean = uid in syncedUids

    /**
     * 동기화를 멈춘 채 [block] 을 실행한다. 로그아웃·계정 삭제가 진행 중인 동기화와 엇갈리지 않게 하려는 것이다
     * (예: 서버 기록을 지운 직후 다른 동기화가 옛 기록을 다시 올리는 일).
     * [block] 안에서는 [sync] 를 부르면 같은 잠금을 기다리며 멈추므로, 인자로 받은 함수로 동기화한다.
     * 이미 도는 동기화는 기다리지 않고 멈춘다: 연결이 나쁘면 오래 걸려, 그동안 로그아웃이 안 되는 것처럼 보인다 (2026-12-27).
     */
    suspend fun <T> whilePaused(block: suspend (syncNow: suspend (uid: String) -> Unit) -> T): T {
        pauses.incrementAndGet()
        running?.cancel()
        try {
            return mutex.withLock {
                syncedUids.clear()
                block(::syncLocked)
            }
        } finally {
            // 로그아웃·계정 삭제는 기기 기록을 지우므로, 끝난 뒤에는 다시 동기화 전으로 본다
            syncedUids.clear()
            pauses.decrementAndGet()
        }
    }

    /**
     * 종류마다 따로 맞추고, 하나가 실패해도 나머지를 이어서 맞춘다 (서버 규칙을 아직 게시하지 않은 종류, 이미 떠난 병 등).
     * 맨 처음인 습관·구슬이 거절이 아닌 이유(오프라인 등)로 실패하면 나머지도 같을 테니 바로 그만둔다.
     */
    private suspend fun syncLocked(uid: String) {
        val comeBack = attempt { vault.bringBack(uid) }
        returned = comeBack.getOrNull().orEmpty()
        val personal = attempt {
            pullAndMerge(uid, habits)
            // 되돌린 기록은 이제 이 기기와 올릴 목록에 있고, 한도 확인도 지났다
            if (comeBack.getOrNull() != null) vault.discard(uid)
            pullAndMerge(uid, beads)
            pushOutbox(uid)
        }
        personal.exceptionOrNull()?.let { if (!it.isRefusal()) throw it }
        val jars = attempt { shared.sync(uid) }
        if (personal.isSuccess && jars.isSuccess) syncedUids += uid
        val pages = attempt {
            pullAndMerge(uid, diaries)
            pushDiaries(uid)
        }
        val plans = attempt { schedules.sync(uid) }
        val aims = attempt { goals.sync(uid) }
        val failures = listOf(comeBack, personal, jars, pages, plans, aims).mapNotNull { it.exceptionOrNull() }
        // 다시 하면 될 수 있는 실패를 먼저 알린다. 거절만 있으면 다시 해도 같다 ([SyncManager])
        (failures.firstOrNull { !it.isRefusal() } ?: failures.firstOrNull())?.let { throw it }
    }

    private suspend fun <T : Syncable> pullAndMerge(uid: String, access: KindAccess<T>) {
        val after = cursors.lastPulled(uid, access.kind)
        val pulled = access.pull(uid, after)
        var localItems = if (after == null) access.all() else access.byIds(pulled.items.map { it.syncId })
        // 이 계정의 첫 합치기에서만: 계정에 옮기지 않을 이 기기 기록을 뺀다 (습관의 무료 한도)
        if (after == null) localItems = localItems.filterNotIn(access.firstMergeTrim(uid, localItems, pulled.items))
        val result = SyncMerger.merge(localItems, pulled.items)
        val localById = localItems.associateBy { it.syncId }
        val changed = result.merged.filter { localById[it.syncId] != it }
        if (changed.isNotEmpty()) access.save(changed)
        // 받은 기준을 옮기기 전에 올릴 것을 변경 목록에 남긴다. 올리다 실패해도 다음 동기화가 이어서 올린다
        result.toUpload.forEach { outbox.record(access.kind, it.syncId, it.syncUpdatedAt) }
        pulled.latestSyncedAt?.let { cursors.setLastPulled(uid, access.kind, it) }
    }

    /**
     * 이 계정의 첫 합치기에서, 서버에 없는 이 기기의 습관이 무료 한도를 넘으면 넘는 만큼 옮기지 않고 이 기기에서 지운다
     * ([GuestHabitTrim], 2026-12-16 — 데이터를 지우고 비회원으로 하나 만든 뒤 로그인을 되풀이해 한도를 넘던 구멍).
     * 지운 id 를 돌려준다.
     */
    private suspend fun trimGuestHabits(uid: String, device: List<Habit>, server: List<Habit>): Set<String> {
        // 로그아웃하며 치워 뒀던 습관은 이 계정으로 만든 것이다. 서버에 없어도 비회원 습관으로 보지 않는다
        val serverIds = server.mapTo(returned.toMutableSet()) { it.id }
        // 서버에 없는 이 기기의 습관이 없으면 한도를 따질 것도 없다 (보통의 첫 동기화·재동기화). 한도를 묻는 일(구매 확인)도 하지 않는다
        val hasDeviceOnly = device.any { it.isActive && !it.isShared && it.id !in serverIds }
        val limit = if (hasDeviceOnly) guestGate.ownedLimit(uid) else null
        val dropped = if (limit == null) {
            emptyList()
        } else {
            val ownedIds = (server + device.filter { it.id in returned && !it.isShared })
                .filter { it.isActive }
                .mapTo(mutableSetOf()) { it.id }
            val serverOwned = ownedIds.size + shared.ownedJarCount(uid)
            GuestHabitTrim.overflow(device, serverIds, serverOwned, limit)
        }
        if (dropped.isNotEmpty()) {
            local.discardHabits(dropped)
            guestGate.dropped(dropped.size)
        }
        return dropped.toSet()
    }

    private suspend fun pushDiaries(uid: String) {
        val pending = outbox.pending(SyncKind.DIARY)
        if (pending.isEmpty()) return
        val entries = local.diaries(pending.keys)
        remote.pushDiaries(uid, entries)
        outbox.settle(SyncKind.DIARY, pending, entries.associate { it.syncId to it.updatedAt })
    }

    private suspend fun pushOutbox(uid: String) {
        val pendingHabits = outbox.pending(SyncKind.HABIT)
        val pendingBeads = outbox.pending(SyncKind.BEAD)
        if (pendingHabits.isEmpty() && pendingBeads.isEmpty()) return
        val habitsToPush = local.habits(pendingHabits.keys)
        val beadsToPush = local.beads(pendingBeads.keys)
        remote.push(uid, habitsToPush, beadsToPush)
        outbox.settle(SyncKind.HABIT, pendingHabits, habitsToPush.associate { it.id to it.updatedAt })
        outbox.settle(SyncKind.BEAD, pendingBeads, beadsToPush.associate { it.id to it.updatedAt })
    }

    private fun <T : Syncable> List<T>.filterNotIn(ids: Set<String>): List<T> =
        if (ids.isEmpty()) this else filterNot { it.syncId in ids }

    private class KindAccess<T : Syncable>(
        val kind: SyncKind,
        val pull: suspend (String, Instant?) -> Pulled<T>,
        val all: suspend () -> List<T>,
        val byIds: suspend (Collection<String>) -> List<T>,
        val save: suspend (List<T>) -> Unit,
        /** 첫 합치기에서 계정에 옮기지 않고 지운 이 기기 기록의 id. 기본은 없음. */
        val firstMergeTrim: FirstMergeTrim<T> = { _, _, _ -> emptySet() },
    )
}

/** 로그아웃·계정 삭제가 도는 동기화를 멈췄다. 못 올린 변경은 목록에 그대로 남아 있다. */
class SyncInterruptedException(cause: Throwable? = null) : IOException("sync interrupted by sign-out", cause)

/** (계정 uid, 이 기기 기록, 서버 기록) → 옮기지 않고 지운 이 기기 기록 id. */
private typealias FirstMergeTrim<T> = suspend (uid: String, local: List<T>, server: List<T>) -> Set<String>

/** 개인 기록과 함께 맞추는 것들: 함께 채우는 병, 월 목표, 달력 일정, 로그아웃 때 치워 둔 기록. 묶어서 [Synchronizer] 생성자를 짧게 둔다. */
class SyncFollowers @Inject constructor(
    val sharedJars: SharedJarSynchronizer,
    val goals: GoalSynchronizer,
    val schedules: ScheduleSynchronizer,
    val vault: UnsentVault = UnsentVault.NONE,
)
