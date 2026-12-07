package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.BeadActions
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

/**
 * 구슬 저장소. 함께 채우는 병(2026-12-07)에서는 담은 사람([BeadDrop.ownerUid])을 남기고,
 * 되돌리기·메모는 자기 구슬에만 한다. 서버 보안 규칙도 자기 구슬만 쓰게 하므로, 상대 구슬의 변경은
 * 이 기기에만 두고 서버로 보내지 않는다 (보내면 거부되어 변경 목록이 막힌다).
 */
internal class OfflineFirstBeadRepository @Inject constructor(
    private val beadDropDao: BeadDropDao,
    private val habitDao: HabitDao,
    private val accountRepository: AccountRepository,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
    private val outbox: SyncOutbox,
) : BeadRepository {

    override fun observeDrops(habitId: String): Flow<List<BeadDrop>> =
        beadDropDao.observeActive(habitId).map { drops -> drops.map { it.asModel() } }

    override fun observeActiveCounts(): Flow<Map<String, Int>> =
        beadDropDao.observeActiveCounts().map { counts -> counts.associate { it.habitId to it.beadCount } }

    override fun observeActiveCountsSince(since: Instant): Flow<Map<String, Int>> =
        beadDropDao.observeActiveCountsSince(since.toEpochMilli())
            .map { counts -> counts.associate { it.habitId to it.beadCount } }

    override suspend fun drop(habitId: String): BeadDrop {
        val owner = ownerFor(habitId)
        val drop = BeadActions.drop(habitId, idGenerator.newId(), timeSource.now(), owner.uid)
        beadDropDao.upsert(drop.asEntity())
        record(drop, owner)
        return drop
    }

    override suspend fun saveRestingPositions(positions: Map<String, BeadPosition>) {
        if (positions.isEmpty()) return
        val now = timeSource.now()
        val updates = beadDropDao.getByIds(positions.keys.toList())
            .map { it.asModel() }
            .filter { it.restingPosition == null }
            .mapNotNull { drop -> positions[drop.id]?.let { drop.settledAt(it, now) } }
        if (updates.isEmpty()) return
        beadDropDao.upsertAll(updates.map { it.asEntity() })
        val owners = updates.map { it.habitId }.distinct().associateWith { ownerFor(it) }
        updates.forEach { record(it, owners.getValue(it.habitId)) }
    }

    override suspend fun clearRestingPositions(habitId: String) {
        val now = timeSource.now()
        beadDropDao.clearRestingPositions(habitId, now.toEpochMilli())
        // 위 쿼리가 바꾼 행 = 이 습관의 활성 구슬 전부
        val owner = ownerFor(habitId)
        beadDropDao.observeActive(habitId).first().forEach { record(it.asModel(), owner) }
    }

    override suspend fun saveNote(beadId: String, note: String?) {
        val drop = beadDropDao.getByIds(listOf(beadId)).singleOrNull()?.asModel()?.takeIf { it.isActive } ?: return
        val owner = ownerFor(drop.habitId)
        // 함께 채우는 병에서 상대 구슬의 메모는 볼 수만 있다
        val notMine = owner.shared && drop.ownerUid != owner.uid
        if (notMine || drop.note == BeadDrop.normalizeNote(note)) return
        val noted = drop.withNote(note, timeSource.now())
        beadDropDao.upsert(noted.asEntity())
        record(noted, owner)
    }

    override suspend fun undoLast(habitId: String): BeadDrop? {
        val owner = ownerFor(habitId)
        val latest = if (owner.shared) {
            owner.uid?.let { beadDropDao.latestActiveOwnedBy(habitId, it) }
        } else {
            beadDropDao.latestActive(habitId)
        }?.asModel()
        val undone = latest?.let { BeadActions.undoLast(listOf(it), habitId, timeSource.now(), owner.uid) }
        undone?.let {
            beadDropDao.upsert(it.asEntity())
            record(it, owner)
        }
        return undone
    }

    /** 이 습관에 담는 사람: 함께 채우는 병이면 로그인한 계정, 개인 병이면 주인 없음. */
    private suspend fun ownerFor(habitId: String): Owner {
        val shared = habitDao.observe(habitId).first()?.sharedJarId != null
        val uid = if (shared) (accountRepository.account.value as? Account.SignedIn)?.uid else null
        return Owner(shared, uid)
    }

    /** 서버로 보낼 변경만 남긴다. 함께 채우는 병에서는 내 구슬만 (상대 구슬은 쓸 권한이 없다). */
    private fun record(drop: BeadDrop, owner: Owner) {
        if (owner.shared && drop.ownerUid != owner.uid) return
        outbox.record(SyncKind.forBead(owner.shared), drop.id, drop.updatedAt)
    }

    private data class Owner(val shared: Boolean, val uid: String?)
}
