package com.habittracker.bitra.core.data.sync

import javax.inject.Inject

/** 월 목표를 서버와 맞춘다. 순서와 규칙은 [Synchronizer] 와 같다: 받기 → 늦게 바뀐 쪽이 이김 → 올리기. */
class GoalSynchronizer @Inject constructor(
    private val local: LocalGoalSync,
    private val remote: RemoteGoalStore,
    private val outbox: SyncOutbox,
    private val cursors: SyncCursors,
) {
    suspend fun sync(uid: String) {
        pull(uid)
        push(uid)
    }

    private suspend fun pull(uid: String) {
        val after = cursors.lastPulled(uid, SyncKind.GOAL)
        val pulled = remote.pullGoals(uid, after)
        val mine = local.allGoals().associateBy { it.month }
        val theirs = pulled.items.associateBy { it.month }
        val newer = pulled.items.filter { goal -> mine[goal.month]?.let { goal.updatedAt > it.updatedAt } != false }
        if (newer.isNotEmpty()) local.saveGoals(newer)
        // 처음 받는 계정이면 이 기기에만 있거나 더 새로운 목표를 올릴 목록에 남긴다
        if (after == null) {
            mine.values
                .filter { goal -> theirs[goal.month]?.let { goal.updatedAt > it.updatedAt } != false }
                .forEach { outbox.record(SyncKind.GOAL, it.syncId, it.updatedAt) }
        }
        pulled.latestSyncedAt?.let { cursors.setLastPulled(uid, SyncKind.GOAL, it) }
    }

    private suspend fun push(uid: String) {
        val pending = outbox.pending(SyncKind.GOAL)
        if (pending.isEmpty()) return
        val goals = local.allGoals().filter { it.syncId in pending }
        remote.pushGoals(uid, goals)
        outbox.markUploaded(SyncKind.GOAL, pending + goals.associate { it.syncId to it.updatedAt })
    }
}
