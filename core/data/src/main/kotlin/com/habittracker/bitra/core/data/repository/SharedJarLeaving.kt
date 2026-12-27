package com.habittracker.bitra.core.data.repository

import android.util.Log
import com.habittracker.bitra.core.data.sync.SharedJarRemote
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.sync.Synchronizer
import com.habittracker.bitra.core.data.sync.answeredInTime
import com.habittracker.bitra.core.data.sync.attempt
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.SharedJar
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * 함께 채우는 병 떠나기 (2026-12-07). 순서가 중요하다.
 *
 * 1. 동기화를 멈추고, 아직 못 올린 내 구슬을 먼저 올린다. 떠난 뒤에는 이 병에 쓸 수 없어 상대가 그 구슬을 영영 못 본다.
 *    못 올렸으면 떠나지 않는다.
 * 2. 서버에서 떠난다 (마지막 사람이면 병과 구슬을 지운다).
 * 3. 이 기기: 내 구슬만 담은 개인 병을 만들고(서버에 올리도록 표시), 함께 채우던 병을 내린다.
 */
internal class SharedJarLeaving @Inject constructor(
    private val synchronizer: Synchronizer,
    private val remote: SharedJarRemote,
    private val device: SharedJarDeviceStore,
    private val outbox: SyncOutbox,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
) {
    suspend fun leave(jarId: String, uid: String): LeaveResult = synchronizer.whilePaused { syncNow ->
        attempt { withTimeoutOrNull(SYNC_BEFORE_LEAVE_MILLIS) { syncNow(uid) } }
        // 병을 다 맞췄는지만 본다: 일정·월 목표처럼 병과 무관한 종류가 거절되어도 떠날 수 있어야 한다 (2026-12-27)
        val uploaded = synchronizer.hasSynced(uid)
        val jar = device.habit(jarId)
        val me = device.members(jarId).firstOrNull { it.uid == uid }
        val allSent = uploaded && !hasUnsentBeads(jarId)
        if (!allSent || jar == null || me == null) {
            Log.w(TAG, "not leaving: sent=$allSent jar=${jar != null} member=${me != null}")
            return@whilePaused LeaveResult.Failed
        }
        val now = timeSource.now()
        val leftOnServer = attempt { answeredInTime { remote.leave(jarId, uid, now, forAccountDeletion = false) } }
            .onFailure { Log.w(TAG, "leave failed", it) }
            .isSuccess
        if (!leftOnServer) return@whilePaused LeaveResult.Failed

        val copy = SharedJar.personalCopy(jar, device.activeDrops(jarId), me, idGenerator::newId, now)
            .takeIf { (_, beads) -> beads.isNotEmpty() }
        device.replaceWithPersonalCopy(jar, copy, me, now)
        copy?.let { (habit, beads) ->
            outbox.record(SyncKind.HABIT, habit.id, habit.updatedAt)
            beads.forEach { outbox.record(SyncKind.BEAD, it.id, it.updatedAt) }
        }
        LeaveResult.Left(copy?.first?.id)
    }

    /** 이 병에 아직 못 올린 구슬이 있다 (동기화가 일부만 됐다). */
    private suspend fun hasUnsentBeads(jarId: String): Boolean {
        val pending = outbox.pending(SyncKind.SHARED_BEAD).keys
        return device.activeDrops(jarId).any { it.id in pending }
    }

    /**
     * 계정을 지우기 전에 내가 멤버인 모든 병에서 떠난다: 내 구슬은 주인을 끊고 메모를 지운 채 상대 병에 남긴다
     * (2026-12-07 결정). 마지막 사람이면 병째 지운다. 개인 사본은 만들지 않는다 (기기 기록도 곧 지운다).
     * 계정 삭제가 이미 동기화를 멈춘 상태에서 부르므로 여기서는 잠그지 않는다. 실패하면 예외를 던진다.
     */
    suspend fun leaveAllForAccountDeletion(uid: String) {
        val now = timeSource.now()
        remote.pullJars(uid).forEach { remote.leave(it.habit.id, uid, now, forAccountDeletion = true) }
    }

    private companion object {
        const val TAG = "SharedJarLeaving"

        /** 떠나기 전에 남은 구슬을 올리며 기다리는 최대 시간. */
        const val SYNC_BEFORE_LEAVE_MILLIS = 15_000L
    }
}
