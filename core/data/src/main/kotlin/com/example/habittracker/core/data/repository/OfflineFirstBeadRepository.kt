package com.example.habittracker.core.data.repository

import com.example.habittracker.core.data.time.IdGenerator
import com.example.habittracker.core.data.time.TimeSource
import com.example.habittracker.core.database.dao.BeadDropDao
import com.example.habittracker.core.database.model.asEntity
import com.example.habittracker.core.database.model.asModel
import com.example.habittracker.core.domain.BeadActions
import com.example.habittracker.core.model.BeadDrop
import com.example.habittracker.core.model.BeadPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class OfflineFirstBeadRepository @Inject constructor(
    private val beadDropDao: BeadDropDao,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
) : BeadRepository {

    override fun observeDrops(habitId: String): Flow<List<BeadDrop>> =
        beadDropDao.observeActive(habitId).map { drops -> drops.map { it.asModel() } }

    override fun observeActiveCounts(): Flow<Map<String, Int>> =
        beadDropDao.observeActiveCounts().map { counts -> counts.associate { it.habitId to it.beadCount } }

    override suspend fun drop(habitId: String): BeadDrop {
        val drop = BeadActions.drop(habitId = habitId, id = idGenerator.newId(), now = timeSource.now())
        beadDropDao.upsert(drop.asEntity())
        return drop
    }

    override suspend fun saveRestingPositions(positions: Map<String, BeadPosition>) {
        if (positions.isEmpty()) return
        val now = timeSource.now()
        val updates = beadDropDao.getByIds(positions.keys.toList())
            .map { it.asModel() }
            .filter { it.restingPosition == null }
            .mapNotNull { drop -> positions[drop.id]?.let { drop.settledAt(it, now).asEntity() } }
        if (updates.isNotEmpty()) beadDropDao.upsertAll(updates)
    }

    override suspend fun undoLast(habitId: String): BeadDrop? {
        val latest = beadDropDao.latestActive(habitId)?.asModel()
        val undone = latest?.let { BeadActions.undoLast(listOf(it), habitId, timeSource.now()) }
        undone?.let { beadDropDao.upsert(it.asEntity()) }
        return undone
    }
}
