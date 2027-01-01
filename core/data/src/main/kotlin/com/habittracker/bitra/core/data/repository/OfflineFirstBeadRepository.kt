package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.domain.AnalyticsEvent
import com.habittracker.bitra.core.domain.BeadActions
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/**
 * 구슬 저장소. 함께 채우는 병(2026-12-07)에서는 담은 사람([BeadDrop.ownerUid])을 남기고,
 * 되돌리기·메모는 자기 구슬에만 한다. 서버 보안 규칙도 자기 구슬만 쓰게 하므로, 상대 구슬의 변경은
 * 이 기기에만 두고 서버로 보내지 않는다 (보내면 거부되어 변경 목록이 막힌다).
 */
internal class OfflineFirstBeadRepository @Inject constructor(
    private val beadDropDao: BeadDropDao,
    private val owners: BeadOwners,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
    private val outbox: SyncOutbox,
    private val analytics: AnalyticsTracker,
) : BeadRepository {

    override fun observeDrops(habitId: String): Flow<List<BeadDrop>> =
        timeSource.recheck(beadDropDao.observeActive(habitId)).map { drops -> drops.map { it.asModel() } }

    override fun observeActiveCounts(): Flow<Map<String, Int>> =
        beadDropDao.observeActiveCountsSince(Long.MIN_VALUE)
            .map { counts -> counts.associate { it.habitId to it.beadCount } }

    override fun observeActiveCountsSince(since: Instant): Flow<Map<String, Int>> =
        beadDropDao.observeActiveCountsSince(since.toEpochMilli())
            .map { counts -> counts.associate { it.habitId to it.beadCount } }

    /** 몇 해 치 구슬을 훑을 수 있어 화면 스레드에서 세지 않는다. */
    override fun observeEventBeads(): Flow<Map<String, Map<Int, EventBead>>> {
        val zone = timeSource.zone()
        val since = EventBeads.firstDay.atStartOfDay(zone).toInstant().toEpochMilli()
        // 생일을 알려 주거나 바꾸면 이미 담은 구슬의 모양도 다시 정한다
        return timeSource.recheck(beadDropDao.observeActiveSince(since))
            .map { rows -> EventBeads.fromLast(rows.map { it.asModel() }, zone) }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
    }

    override fun observeEarnedEventDays(): Flow<Set<LocalDate>> {
        val zone = timeSource.zone()
        val since = EventBeads.firstDay.atStartOfDay(zone).toInstant().toEpochMilli()
        return combine(timeSource.recheck(beadDropDao.observeActiveSince(since)), owners.signedInUid) { rows, uid ->
            val mine = rows.map { it.asModel() }.filter { it.ownerUid == null || it.ownerUid == uid }
            EventBeads.earnedDays(mine, zone)
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
    }

    override suspend fun drop(habitId: String, fromWidget: Boolean): BeadDrop {
        val owner = owners.ownerFor(habitId)
        // 개인 병은 시계가 뒤로 돌아가도 새 구슬이 앞선 구슬보다 앞서지 않게 한다 (병 안의 순서는 담은 시각 순이다).
        // 함께 채우는 병은 상대 기기의 시계에 끌려가지 않도록 그대로 둔다
        val dropTime = if (owner.shared) {
            timeSource.now()
        } else {
            beadDropDao.latestActive(habitId)?.let { timeSource.after(it.asModel().droppedAt) } ?: timeSource.now()
        }
        val drop = BeadActions.drop(habitId, idGenerator.newId(), dropTime, owner.uid)
        beadDropDao.upsert(drop.asEntity())
        outbox.record(drop, owner)
        analytics.log(AnalyticsEvent.BeadDropped(shared = owner.shared, fromWidget = fromWidget))
        return drop
    }

    override suspend fun saveRestingPositions(positions: Map<String, BeadPosition>) {
        if (positions.isEmpty()) return
        val updates = beadDropDao.getByIds(positions.keys.toList())
            .map { it.asModel() }
            .filter { it.restingPosition == null }
            .mapNotNull { drop -> positions[drop.id]?.let { drop.settledAt(it, timeSource.after(drop.updatedAt)) } }
        if (updates.isEmpty()) return
        beadDropDao.upsertAll(updates.map { it.asEntity() })
        val ownerByHabit = updates.map { it.habitId }.distinct().associateWith { owners.ownerFor(it) }
        updates.forEach { outbox.record(it, ownerByHabit.getValue(it.habitId)) }
    }

    override suspend fun clearRestingPositions(habitId: String) {
        val now = timeSource.now()
        beadDropDao.clearRestingPositions(habitId, now.toEpochMilli())
        // 위 쿼리가 바꾼 행 = 이 습관의 활성 구슬 전부
        val owner = owners.ownerFor(habitId)
        beadDropDao.observeActive(habitId).first().forEach { outbox.record(it.asModel(), owner) }
    }

    override suspend fun saveNote(beadId: String, note: String?) {
        val drop = beadDropDao.getByIds(listOf(beadId)).singleOrNull()?.asModel()?.takeIf { it.isActive } ?: return
        val owner = owners.ownerFor(drop.habitId)
        // 함께 채우는 병에서 상대 구슬의 메모는 볼 수만 있다
        val notMine = owner.shared && drop.ownerUid != owner.uid
        if (notMine || drop.note == BeadDrop.normalizeNote(note)) return
        val noted = drop.withNote(note, timeSource.after(drop.updatedAt))
        beadDropDao.upsert(noted.asEntity())
        outbox.record(noted, owner)
    }

    override suspend fun undoLast(habitId: String): BeadDrop? {
        val owner = owners.ownerFor(habitId)
        val latest = if (owner.shared) {
            owner.uid?.let { beadDropDao.latestActiveOwnedBy(habitId, it) }
        } else {
            beadDropDao.latestActive(habitId)
        }?.asModel()
        val undone = latest?.let {
            BeadActions.undoLast(listOf(it), habitId, timeSource.after(it.updatedAt), owner.uid)
        }
        undone?.let {
            beadDropDao.upsert(it.asEntity())
            outbox.record(it, owner)
        }
        return undone
    }
}

/** 서버로 보낼 변경만 남긴다. 함께 채우는 병에서는 내 구슬만 (상대 구슬은 쓸 권한이 없다). */
private fun SyncOutbox.record(drop: BeadDrop, owner: BeadOwner) {
    if (owner.shared && drop.ownerUid != owner.uid) return
    record(SyncKind.forBead(owner.shared), drop.id, drop.updatedAt)
}
