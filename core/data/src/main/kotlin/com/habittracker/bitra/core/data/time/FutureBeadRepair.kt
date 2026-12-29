package com.habittracker.bitra.core.data.time

import com.habittracker.bitra.core.data.repository.BeadOwners
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.BeadDrop
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * 뒷날로 적힌 구슬을 서버 시각의 오늘로 옮긴다 (2026-12-24).
 *
 * 서버 시각을 받기 전에 기기 날짜를 앞으로 돌려 담은 구슬은 뒷날로 남는다. 개인 병은 새 구슬이 앞선 구슬보다 앞서지 않게
 * 담는 시각을 정하므로, 그 뒤에 담은 구슬도 모두 뒷날이 되어 "오늘 담은 수"가 0 에 머물고 하루 한도가 걸리지 않았다.
 * 실제로 담은 날은 알 수 없지만 오늘보다 뒤일 수는 없으므로, 담은 순서를 지켜 지금 바로 앞에 놓는다.
 * 서버 시각을 확인한 뒤에만 부른다. 함께 채우는 병에서는 내 구슬만 고친다 (상대 구슬은 쓸 권한이 없다).
 */
internal class FutureBeadRepair @Inject constructor(
    private val beadDropDao: BeadDropDao,
    private val owners: BeadOwners,
    private val timeSource: TimeSource,
    private val outbox: SyncOutbox,
) {
    suspend fun run() {
        val tomorrow = timeSource.today().plusDays(1).atStartOfDay(timeSource.zone()).toInstant()
        beadDropDao.observeActiveSince(tomorrow.toEpochMilli()).first()
            .map { it.asModel() }
            .filter { it.droppedAt >= tomorrow }
            .groupBy { it.habitId }
            .forEach { (habitId, ahead) -> pullBack(habitId, ahead) }
    }

    private suspend fun pullBack(habitId: String, ahead: List<BeadDrop>) {
        val owner = owners.ownerFor(habitId)
        val mine = ahead.filter { !owner.shared || it.ownerUid == owner.uid }.sortedWith(BeadDrop.JAR_ORDER)
        val first = timeSource.now().minusMillis(mine.size.toLong())
        val moved = mine.mapIndexed { index, drop ->
            val at = first.plusMillis(index.toLong())
            drop.copy(
                droppedAt = at,
                receivedAt = drop.receivedAt?.let { minOf(it, at) },
                // 서버의 옛 사본보다 늦어야 고친 기록이 이긴다
                updatedAt = timeSource.after(drop.updatedAt),
            )
        }
        beadDropDao.upsertAll(moved.map { it.asEntity() })
        moved.forEach { outbox.record(SyncKind.forBead(owner.shared), it.id, it.updatedAt) }
    }
}
