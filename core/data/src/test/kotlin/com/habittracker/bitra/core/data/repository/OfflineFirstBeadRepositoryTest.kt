package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.testdouble.FakeBeadDropDao
import com.habittracker.bitra.core.data.testdouble.FakeHabitDao
import com.habittracker.bitra.core.data.testdouble.RecordingAnalyticsTracker
import com.habittracker.bitra.core.data.testdouble.TestAccountRepository
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.SequentialIds
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.AnalyticsEvent
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import org.junit.Assert.assertTrue
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.habittracker.bitra.core.data.time.TimeSource
import java.time.Clock
import java.time.ZoneId
import java.time.ZoneOffset

class OfflineFirstBeadRepositoryTest {

    private val dao = FakeBeadDropDao()
    private val outbox = FakeSyncOutbox()
    private val habitDao = FakeHabitDao()
    private val account = TestAccountRepository()
    private val analytics = RecordingAnalyticsTracker()
    private val repository = OfflineFirstBeadRepository(
        beadDropDao = dao,
        owners = BeadOwners(habitDao, account),
        timeSource = timeSourceAt("2026-12-01T00:00:00Z"),
        idGenerator = SequentialIds("bead"),
        outbox = outbox,
        analytics = analytics,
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
    fun dropsAccumulate() = runBlocking {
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

    @Test
    fun inASharedJarBeadsCarryTheOwnerAndGoToTheSharedOutbox() = runBlocking {
        habitDao.upsert(sharedHabit())
        account.account.value = Account.SignedIn("me", "Doyoung", null)
        val drop = repository.drop("jar")
        assertEquals("me", drop.ownerUid)
        assertEquals(setOf(drop.id), outbox.pending(SyncKind.SHARED_BEAD).keys)
        assertTrue(outbox.pending(SyncKind.BEAD).isEmpty())
    }

    @Test
    fun inASharedJarOnlyYourOwnBeadIsUndoneAndNoted() = runBlocking {
        habitDao.upsert(sharedHabit())
        account.account.value = Account.SignedIn("me", "Doyoung", null)
        val mine = repository.drop("jar")
        // 상대가 나중에 담은 구슬 (서버에서 받아 온 것처럼 DAO 에 바로 넣는다)
        val theirs = BeadDrop("theirs", "jar", mine.droppedAt.plusSeconds(5), ownerUid = "mina")
        dao.upsert(theirs.asEntity())
        repository.saveNote("theirs", "not mine to write")
        assertNull(dao.getByIds(listOf("theirs")).single().note)
        assertEquals(mine.id, repository.undoLast("jar")?.id)
        assertNull("되돌릴 내 구슬이 더 없다", repository.undoLast("jar"))
    }

    @Test
    fun partnerBeadPositionsStayOnThisDevice() = runBlocking {
        habitDao.upsert(sharedHabit())
        account.account.value = Account.SignedIn("me", "Doyoung", null)
        dao.upsert(BeadDrop("theirs", "jar", Instant.parse("2026-12-01T00:00:00Z"), ownerUid = "mina").asEntity())
        repository.saveRestingPositions(mapOf("theirs" to BeadPosition(0f, 0.01f, 0f)))
        assertEquals(0.01f, dao.getByIds(listOf("theirs")).single().restY!!, 0f)
        assertTrue("상대 구슬은 서버에 쓸 권한이 없다", outbox.pending(SyncKind.SHARED_BEAD).isEmpty())
    }

    private fun sharedHabit() = Habit(
        id = "jar",
        title = "Run together",
        subtitle = null,
        startDate = LocalDate.of(2026, 12, 7),
        beadStyle = BeadStyle.WOOD,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
        sharedJarId = "jar",
    ).asEntity()

    @Test
    fun everyDropIsCountedAndAnUndoIsNot() = runBlocking {
        repository.drop("h")
        repository.drop("h")
        repository.undoLast("h")
        assertEquals(listOf(AnalyticsEvent.BeadDropped(false), AnalyticsEvent.BeadDropped(false)), analytics.events)
    }

    /** 기기 시계를 손으로 돌릴 수 있는 시계. */
    private class SettableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
    }

    @Test
    fun editsAfterTheClockMovesBackStillBeatTheOlderCopy() = runBlocking {
        val clock = SettableClock(Instant.parse("2026-12-10T00:00:00Z"))
        val rewound = OfflineFirstBeadRepository(
            beadDropDao = dao,
            owners = BeadOwners(habitDao, account),
            timeSource = TimeSource(clock),
            idGenerator = SequentialIds("rw"),
            outbox = outbox,
            analytics = analytics,
        )
        val first = rewound.drop("h")
        clock.now = Instant.parse("2026-12-01T00:00:00Z") // 사용자가 날짜를 뒤로 돌렸다
        val second = rewound.drop("h")
        assertTrue("새 구슬이 앞선 구슬보다 앞서지 않는다", second.droppedAt > first.droppedAt)
        val undone = checkNotNull(rewound.undoLast("h"))
        assertTrue("되돌리기가 서버의 옛 사본보다 늦은 시각이다", undone.updatedAt > second.updatedAt)
    }
}
