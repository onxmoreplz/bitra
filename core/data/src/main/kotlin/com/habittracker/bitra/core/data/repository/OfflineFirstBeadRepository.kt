package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.database.dao.BeadDropDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.domain.BeadActions
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

internal class OfflineFirstBeadRepository @Inject constructor(
    private val beadDropDao: BeadDropDao,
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
        val drop = BeadActions.drop(habitId = habitId, id = idGenerator.newId(), now = timeSource.now())
        beadDropDao.upsert(drop.asEntity())
        record(drop)
        return drop
    }

    override suspend fun saveRestingPositions(positions: Map<String, BeadPosition>) {
        if (positions.isEmpty()) return
        val now = timeSource.now()
        val updates = beadDropDao.getByIds(positions.keys.toList())
            .map { it.asModel() }
            .filter { it.restingPosition == null }
            .mapNotNull { drop -> positions[drop.id]?.let { drop.settledAt(it, now).asEntity() } }
        if (updates.isNotEmpty()) {
            beadDropDao.upsertAll(updates)
            updates.forEach { outbox.record(SyncKind.BEAD, it.id, Instant.ofEpochMilli(it.updatedAt)) }
        }
    }

    override suspend fun clearRestingPositions(habitId: String) {
        val now = timeSource.now()
        beadDropDao.clearRestingPositions(habitId, now.toEpochMilli())
        // 위 쿼리가 바꾼 행 = 이 습관의 활성 구슬 전부
        beadDropDao.observeActive(habitId).first().forEach { outbox.record(SyncKind.BEAD, it.id, now) }
    }

    override suspend fun saveNote(beadId: String, note: String?) {
        val drop = beadDropDao.getByIds(listOf(beadId)).singleOrNull()?.asModel()?.takeIf { it.isActive } ?: return
        if (drop.note == BeadDrop.normalizeNote(note)) return
        val noted = drop.withNote(note, timeSource.now())
        beadDropDao.upsert(noted.asEntity())
        record(noted)
    }

    override suspend fun undoLast(habitId: String): BeadDrop? {
        val latest = beadDropDao.latestActive(habitId)?.asModel()
        val undone = latest?.let { BeadActions.undoLast(listOf(it), habitId, timeSource.now()) }
        undone?.let {
            beadDropDao.upsert(it.asEntity())
            record(it)
        }
        return undone
    }

    private fun record(drop: BeadDrop) = outbox.record(SyncKind.BEAD, drop.id, drop.updatedAt)
}
