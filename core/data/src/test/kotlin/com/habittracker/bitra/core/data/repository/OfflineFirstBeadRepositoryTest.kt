package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.testdouble.FakeBeadDropDao
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.SequentialIds
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.model.BeadPosition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineFirstBeadRepositoryTest {

    private val dao = FakeBeadDropDao()
    private val outbox = FakeSyncOutbox()
    private val repository = OfflineFirstBeadRepository(
        beadDropDao = dao,
        timeSource = timeSourceAt("2026-12-01T00:00:00Z"),
        idGenerator = SequentialIds("bead"),
        outbox = outbox,
    )

    @Test
    fun everyChangeIsLeftForTheServer() = runBlocking {
        repository.drop("h")
        repository.drop("h")
        repository.undoLast("h")
        val pending = outbox.pending(SyncKind.BEAD)
        assertEquals(setOf("bead0", "bead1"), pending.keys)
        // 되돌린 구슬은 지운 시각으로 남는다 (서버에서도 지워지도록)
        assertEquals(dao.getByIds(listOf("bead1")).single().updatedAt, pending.getValue("bead1").toEpochMilli())
    }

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

    @Test
    fun noteIsSavedAndLeftForTheServer() = runBlocking {
        val drop = repository.drop("h")
        repository.saveNote(drop.id, "  ran 5k ")
        assertEquals("ran 5k", repository.observeDrops("h").first().single().note)
        assertEquals(setOf(drop.id), outbox.pending(SyncKind.BEAD).keys)
        repository.saveNote(drop.id, "")
        assertNull(repository.observeDrops("h").first().single().note)
    }

    @Test
    fun undoneBeadKeepsItsNoteUntouched() = runBlocking {
        val drop = repository.drop("h")
        repository.undoLast("h")
        repository.saveNote(drop.id, "too late")
        assertNull(dao.getByIds(listOf(drop.id)).single().note)
    }
}
