package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

/** 메모리 구슬 저장소. 담을 때마다 [clock]을 1초씩 밀어 순서를 구분한다. */
class TestBeadRepository(private var clock: Instant = Instant.parse("2026-12-01T00:00:00Z")) : BeadRepository {
    val drops = MutableStateFlow<List<BeadDrop>>(emptyList())

    override fun observeDrops(habitId: String): Flow<List<BeadDrop>> =
        drops.map { list -> list.filter { it.habitId == habitId && it.isActive } }

    override fun observeActiveCounts(): Flow<Map<String, Int>> =
        drops.map { list -> list.filter { it.isActive }.groupingBy { it.habitId }.eachCount() }

    override fun observeActiveCountsSince(since: Instant): Flow<Map<String, Int>> =
        drops.map { list ->
            list.filter { it.isActive && it.droppedAt >= since }.groupingBy { it.habitId }.eachCount()
        }

    override fun observeEventBeads(): Flow<Map<String, Map<Int, EventBead>>> = drops.map { list ->
        EventBeads.fromLast(list.filter { it.isActive }.sortedWith(BeadDrop.JAR_ORDER), ZoneOffset.UTC)
    }

    override fun observeEarnedEventDays(): Flow<Set<LocalDate>> =
        drops.map { list -> EventBeads.earnedDays(list.filter { it.isActive }, ZoneOffset.UTC) }

    override suspend fun drop(habitId: String, fromWidget: Boolean): BeadDrop {
        clock = clock.plusSeconds(1)
        val drop = BeadDrop(id = "bead-${drops.value.size}", habitId = habitId, droppedAt = clock)
        drops.value = drops.value + drop
        return drop
    }

    override suspend fun saveRestingPositions(positions: Map<String, BeadPosition>) {
        drops.value = drops.value.map { drop ->
            val position = positions[drop.id]
            if (position != null && drop.restingPosition == null) drop.settledAt(position, clock) else drop
        }
    }

    override suspend fun clearRestingPositions(habitId: String) {
        drops.value = drops.value.map { drop ->
            if (drop.habitId == habitId && drop.isActive) drop.copy(restingPosition = null) else drop
        }
    }

    override suspend fun saveNote(beadId: String, note: String?) {
        drops.value = drops.value.map { if (it.id == beadId && it.isActive) it.withNote(note, clock) else it }
    }

    override suspend fun undoLast(habitId: String): BeadDrop? {
        val last = drops.value.lastOrNull { it.habitId == habitId && it.isActive } ?: return null
        val undone = last.copy(deletedAt = clock, updatedAt = clock)
        drops.value = drops.value.map { if (it.id == last.id) undone else it }
        return undone
    }
}
