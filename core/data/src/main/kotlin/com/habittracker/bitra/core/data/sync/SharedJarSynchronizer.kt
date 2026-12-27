package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.SyncMerger
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import java.time.Instant
import javax.inject.Inject

/** 서버에서 받은 함께 채우는 병 하나: 습관 모양으로 바꾼 병 정보와 멤버(떠난 사람 포함). */
data class RemoteJar(val habit: Habit, val members: List<JarMember>)

/** 서버의 `jars/{jarId}` (Firestore). 실패하면 예외를 던진다. */
interface SharedJarRemote {
    /** 내가 지금 멤버인 병 전부. 사람마다 몇 개 안 되므로 매번 전부 받는다. */
    suspend fun pullJars(uid: String): List<RemoteJar>

    /** [after] 보다 늦게 서버에 기록된 그 병의 구슬. null이면 전부. */
    suspend fun pullBeads(jarId: String, after: Instant?): Pulled<BeadDrop>

    /** 병 정보(이름·한도·크기·봉인)와 내 구슬을 올린다. 멤버 목록은 건드리지 않는다. */
    suspend fun push(habits: List<Habit>, beads: List<BeadDrop>)

    /**
     * [uid] 가 병을 떠난다. 남은 사람이 없으면 구슬과 병을 지운다 (마지막 사람).
     * [forAccountDeletion] 이면 먼저 내 구슬의 주인을 [com.habittracker.bitra.core.model.SharedJar.DELETED_OWNER] 로
     * 바꾸고 메모를 지우며, 멤버 정보의 이름을 비운다 — 구슬과 담은 시각만 상대 병에 남는다 (2026-12-07 결정).
     * 이미 멤버가 아니거나 병이 없으면 아무것도 하지 않는다.
     */
    suspend fun leave(jarId: String, uid: String, now: Instant, forAccountDeletion: Boolean)
}

/**
 * 함께 채우는 병을 서버와 맞춘다 (2026-12-07). [Synchronizer] 가 개인 병 다음에 같은 잠금 안에서 부른다.
 *
 * 개인 병과 다른 점
 * - 받기 기준(cursor)을 병마다 따로 둔다: 병마다 다른 컬렉션(`jars/{jarId}/beads`)이라서.
 * - 구슬이 이 기기에 처음 들어오면 [BeadDrop.receivedAt] 에 지금 시각을 찍는다. 병 안의 순서가 도착 순서라,
 *   상대가 오프라인에서 먼저 담은 구슬도 무더기 위에 쌓인다. 서버 사본에는 이 값이 없으므로 이미 있던 구슬은 로컬 값을 지킨다.
 * - 올리는 것은 내 구슬뿐이다. 보안 규칙이 상대 구슬 쓰기를 막으므로, 보내면 거부되어 변경 목록이 막힌다.
 */
class SharedJarSynchronizer @Inject constructor(
    private val local: LocalSyncStore,
    private val remote: SharedJarRemote,
    private val outbox: SyncOutbox,
    private val cursors: SyncCursors,
    private val timeSource: TimeSource,
) {

    /** 서버에서 내가 만든(소유한) 함께 채우는 병 수. 무료 한도는 이 병들도 센다 ([GuestHabitGate]). */
    suspend fun ownedJarCount(uid: String): Int = remote.pullJars(uid).count { it.habit.sharedOwnerUid == uid }

    suspend fun sync(uid: String) {
        pullJars(uid)
        local.sharedHabits().filter { it.isActive }.forEach { pullBeads(uid, it) }
        push()
    }

    private suspend fun pullJars(uid: String) {
        val jars = remote.pullJars(uid)
        retireJarsILeft(jars.mapTo(HashSet()) { it.habit.id })
        if (jars.isEmpty()) return
        val pulled = jars.map { it.habit }
        val localItems = local.habits(pulled.map { it.id })
        val result = SyncMerger.merge(localItems, pulled)
        val localById = localItems.associateBy { it.id }
        result.merged.filter { localById[it.id] != it }.takeIf { it.isNotEmpty() }?.let { local.saveHabits(it) }
        result.toUpload.forEach { outbox.record(SyncKind.SHARED_HABIT, it.id, it.updatedAt) }
        // 멤버 목록은 서버가 정본이다 (참여·떠나기는 서버에서 바로 처리한다)
        local.saveMembers(jars.flatMap { it.members })
    }

    /**
     * 이 기기에는 있지만 서버에서 더는 내가 멤버가 아닌 병: 다른 기기에서 떠났다. 이 기기에서도 내린다.
     * 그대로 두면 구슬을 받을 때마다 권한이 없어 동기화 전체가 실패한다. 서버에 올리지 않는다(이미 떠났다).
     * 떠나며 만든 개인 병은 개인 기록 동기화로 따로 들어온다.
     */
    private suspend fun retireJarsILeft(stillMember: Set<String>) {
        val now = timeSource.now()
        val left = local.sharedHabits().filter { it.isActive && it.id !in stillMember }
        if (left.isNotEmpty()) local.saveHabits(left.map { it.copy(deletedAt = now) })
    }

    private suspend fun pullBeads(uid: String, habit: Habit) {
        val jarId = habit.sharedJarId ?: return
        val cursorKey = cursorKey(uid, jarId)
        val after = cursors.lastPulled(cursorKey, SyncKind.SHARED_BEAD)
        val pulled = remote.pullBeads(jarId, after)
        if (pulled.items.isEmpty()) return
        val localItems = local.beads(pulled.items.map { it.id })
        val receivedAt = localItems.associate { it.id to it.receivedAt }
        // 도착 시각은 이 기기에만 있는 값이라 비교에서 뺀다 (안 빼면 매번 "로컬이 다르다"로 보여 다시 올리게 된다)
        val result = SyncMerger.merge(localItems.map { it.copy(receivedAt = null) }, pulled.items)
        val now = timeSource.now()
        val localById = localItems.associateBy { it.id }
        val changed = result.merged
            .map { bead -> bead.copy(receivedAt = if (bead.id in receivedAt) receivedAt[bead.id] else now) }
            .filter { localById[it.id] != it }
        if (changed.isNotEmpty()) local.saveBeads(changed)
        result.toUpload
            .filter { it.ownerUid == uid }
            .forEach { outbox.record(SyncKind.SHARED_BEAD, it.id, it.updatedAt) }
        pulled.latestSyncedAt?.let { cursors.setLastPulled(cursorKey, SyncKind.SHARED_BEAD, it) }
    }

    private suspend fun push() {
        val pendingHabits = outbox.pending(SyncKind.SHARED_HABIT)
        val pendingBeads = outbox.pending(SyncKind.SHARED_BEAD)
        if (pendingHabits.isEmpty() && pendingBeads.isEmpty()) return
        // 이미 떠난 병은 서버가 받지 않는다. 보내면 거절되어 목록에 영영 남으므로 빼고 정리한다 (2026-12-27)
        val mine = local.sharedHabits().filter { it.isActive }.mapTo(HashSet()) { it.id }
        val habits = local.habits(pendingHabits.keys).filter { it.id in mine }
        val beads = local.beads(pendingBeads.keys).filter { it.habitId in mine }
        if (habits.isNotEmpty() || beads.isNotEmpty()) remote.push(habits, beads)
        outbox.settle(SyncKind.SHARED_HABIT, pendingHabits, habits.associate { it.id to it.updatedAt })
        outbox.settle(SyncKind.SHARED_BEAD, pendingBeads, beads.associate { it.id to it.updatedAt })
    }

    private fun cursorKey(uid: String, jarId: String) = "$uid/jars/$jarId"
}
