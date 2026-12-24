package com.habittracker.bitra.core.data.time

import com.habittracker.bitra.core.data.repository.BeadOwners
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.testdouble.FakeBeadDropDao
import com.habittracker.bitra.core.data.testdouble.FakeHabitDao
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.TestAccountRepository
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.domain.BeadDropRule
import com.habittracker.bitra.core.model.BeadDrop
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FutureBeadRepairTest {

    private val now = Instant.parse("2026-12-24T09:00:00Z")
    private val today = LocalDate.of(2026, 12, 24)
    private val dao = FakeBeadDropDao()
    private val outbox = FakeSyncOutbox()
    private val repair = FutureBeadRepair(
        beadDropDao = dao,
        owners = BeadOwners(FakeHabitDao(), TestAccountRepository()),
        timeSource = TimeSource(Clock.fixed(now, ZoneOffset.UTC)),
        outbox = outbox,
    )

    private suspend fun jar() = dao.observeActive("h").first().map { it.asModel() }

    /** 기기 날짜를 앞으로 돌려 담은 구슬이 오늘로 돌아와, 하루 한도가 다시 걸린다. */
    @Test
    fun beadsDatedAheadComeBackToTodayInOrder() = runBlocking {
        val kept = BeadDrop("kept", "h", Instant.parse("2026-12-20T09:00:00Z"))
        val nextYear = Instant.parse("2027-06-01T09:00:00Z")
        val ahead = (0L until 3L).map { BeadDrop("ahead$it", "h", nextYear.plusSeconds(it)) }
        dao.upsertAll((ahead + kept).map { it.asEntity() })
        assertEquals(0, BeadDropRule.countOn(jar(), today, ZoneOffset.UTC))

        repair.run()

        assertEquals(listOf("kept", "ahead0", "ahead1", "ahead2"), jar().map { it.id })
        assertEquals(3, BeadDropRule.countOn(jar(), today, ZoneOffset.UTC))
        assertTrue(jar().all { it.droppedAt <= now })
    }

    @Test
    fun theRepairReachesTheServerAndBeatsTheOldCopy() = runBlocking {
        val ahead = BeadDrop("ahead", "h", Instant.parse("2027-06-01T09:00:00Z"), note = "note")
        dao.upsert(ahead.asEntity())

        repair.run()

        val fixed = jar().single()
        assertEquals("note", fixed.note)
        assertTrue(fixed.updatedAt > ahead.updatedAt)
        assertEquals(fixed.updatedAt, outbox.pending(SyncKind.BEAD).getValue("ahead"))
    }

    @Test
    fun beadsUpToTodayAreLeftAlone() = runBlocking {
        val drops = listOf(
            BeadDrop("old", "h", Instant.parse("2026-12-01T09:00:00Z")),
            BeadDrop("today", "h", Instant.parse("2026-12-24T08:00:00Z")),
        )
        dao.upsertAll(drops.map { it.asEntity() })
        repair.run()
        assertEquals(drops, jar())
        assertTrue(outbox.pending(SyncKind.BEAD).isEmpty())
    }
}
