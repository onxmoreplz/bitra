package com.example.habittracker.core.data.repository

import com.example.habittracker.core.data.testdouble.FakeBeadDropDao
import com.example.habittracker.core.data.testdouble.SequentialIds
import com.example.habittracker.core.data.testdouble.timeSourceAt
import com.example.habittracker.core.model.BeadPosition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineFirstBeadRepositoryTest {

    private val dao = FakeBeadDropDao()
    private val repository = OfflineFirstBeadRepository(
        beadDropDao = dao,
        timeSource = timeSourceAt("2026-12-01T00:00:00Z"),
        idGenerator = SequentialIds("bead"),
    )

    @Test
    fun dropsAccumulateWithoutDailyLimit() = runBlocking {
        repeat(10) { repository.drop("h") }
        assertEquals(10, repository.observeDrops("h").first().size)
    }

    @Test
    fun undoRemovesOnlyTheLastDropButKeepsTheRow() = runBlocking {
        repository.drop("h")
        repository.drop("h")
        val undone = repository.undoLast("h")
        assertEquals("bead1", undone?.id)
        assertEquals(listOf("bead0"), repository.observeDrops("h").first().map { it.id })
        // 소프트 삭제라 동기화용 전체 조회에는 남아 있다 (ARCH-05)
        assertEquals(2, dao.getAll().size)
    }

    @Test
    fun countsArePerHabitAndSkipUndoneDrops() = runBlocking {
        repeat(3) { repository.drop("a") }
        repository.drop("b")
        repository.undoLast("a")
        assertEquals(mapOf("a" to 2, "b" to 1), repository.observeActiveCounts().first())
    }

    @Test
    fun restingPositionIsSavedOnlyOnce() = runBlocking {
        repository.drop("h")
        val first = BeadPosition(0.01f, 0.006f, 0f)
        repository.saveRestingPositions(mapOf("bead0" to first))
        repository.saveRestingPositions(mapOf("bead0" to BeadPosition(0.02f, 0.006f, 0f)))
        assertEquals(first, repository.observeDrops("h").first().single().restingPosition)
    }

    @Test
    fun undoWithNoDropsReturnsNull() = runBlocking {
        assertNull(repository.undoLast("h"))
    }

    @Test
    fun undoIsScopedToTheHabit() = runBlocking {
        repository.drop("a")
        repository.drop("b")
        assertEquals("bead0", repository.undoLast("a")?.id)
        assertEquals(1, repository.observeDrops("b").first().size)
    }
}
