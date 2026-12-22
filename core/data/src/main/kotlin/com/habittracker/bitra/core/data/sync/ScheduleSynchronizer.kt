package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.domain.SyncMerger
import javax.inject.Inject

/** 달력 일정을 서버와 맞춘다. 순서와 규칙은 [Synchronizer] 와 같다: 받기 → 늦게 바뀐 쪽이 이김 → 올리기. */
class ScheduleSynchronizer @Inject constructor(
    private val local: LocalScheduleSync,
    private val remote: RemoteScheduleStore,
    private val outbox: SyncOutbox,
    private val cursors: SyncCursors,
) {
    suspend fun sync(uid: String) {
        pull(uid)
        push(uid)
    }

    private suspend fun pull(uid: String) {
        val after = cursors.lastPulled(uid, SyncKind.SCHEDULE)
        val pulled = remote.pullSchedules(uid, after)
        // 이 계정으로 처음이면 전체를 합쳐, 비회원 때 적은 일정도 올라가게 한다
        val mine = if (after == null) local.allSchedules() else local.schedules(pulled.items.map { it.id })
        val result = SyncMerger.merge(mine, pulled.items)
        val mineById = mine.associateBy { it.id }
        val changed = result.merged.filter { mineById[it.id] != it }
        if (changed.isNotEmpty()) local.saveSchedules(changed)
        result.toUpload.forEach { outbox.record(SyncKind.SCHEDULE, it.id, it.updatedAt) }
        pulled.latestSyncedAt?.let { cursors.setLastPulled(uid, SyncKind.SCHEDULE, it) }
    }

    private suspend fun push(uid: String) {
        val pending = outbox.pending(SyncKind.SCHEDULE)
        if (pending.isEmpty()) return
        val schedules = local.schedules(pending.keys)
        remote.pushSchedules(uid, schedules)
        outbox.markUploaded(SyncKind.SCHEDULE, pending + schedules.associate { it.id to it.updatedAt })
    }
}
