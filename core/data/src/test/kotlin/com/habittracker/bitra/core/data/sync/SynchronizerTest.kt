package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.testdouble.FakeLocalGoalSync
import com.habittracker.bitra.core.data.testdouble.FakeLocalScheduleSync
import com.habittracker.bitra.core.data.testdouble.FakeRemoteScheduleStore
import com.habittracker.bitra.core.data.testdouble.FakeLocalSyncStore
import com.habittracker.bitra.core.data.testdouble.FakeRemoteGoalStore
import com.habittracker.bitra.core.data.testdouble.FakeRemoteSyncStore
import com.habittracker.bitra.core.data.testdouble.FakeSharedJarRemote
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.data.testdouble.FakeSyncCursors
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.Schedule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class SynchronizerTest {

    private val local = FakeLocalSyncStore()
    private val remote = FakeRemoteSyncStore()
    private val outbox = FakeSyncOutbox()
    private val cursors = FakeSyncCursors()
    private val sharedRemote = FakeSharedJarRemote()
    private val localGoals = FakeLocalGoalSync()
    private val remoteGoals = FakeRemoteGoalStore()
    private val localSchedules = FakeLocalScheduleSync()
    private val remoteSchedules = FakeRemoteScheduleStore()
    private val synchronizer = Synchronizer(
        local,
        remote,
        outbox,
        cursors,
        SyncFollowers(
            SharedJarSynchronizer(local, sharedRemote, outbox, cursors, timeSourceAt("2026-12-07T09:00:00Z")),
            GoalSynchronizer(localGoals, remoteGoals, outbox, cursors),
            ScheduleSynchronizer(localSchedules, remoteSchedules, outbox, cursors),
        ),
    )

    @Test
    fun goalsOfTheAccountComeBackAfterTheDeviceIsCleared() = runBlocking {
        val goal = MonthlyGoal(YearMonth.parse("2026-12"), "매일 읽기", Instant.parse("2026-12-15T00:00:00Z"))
        localGoals.saveGoals(listOf(goal))
        synchronizer.sync(UID)
        // 로그아웃: 기기 기록과 동기화 상태를 지운다
        localGoals.goals.clear()
        outbox.clear()
        cursors.clear()

        synchronizer.sync(UID)

        assertEquals("매일 읽기", localGoals.goals.getValue("2026-12").text)
    }

    @Test
    fun schedulesWrittenAsAGuestGoUpAndServerOnesComeDown() = runBlocking {
        localSchedules.schedules["guest"] = schedule("guest", "치과", T1)
        localSchedules.schedules["both"] = schedule("both", "옛 이름", T1)
        remoteSchedules.schedules["both"] = schedule("both", "새 이름", T2)
        remoteSchedules.schedules["server"] = schedule("server", "회의", T1)

        synchronizer.sync(UID)

        assertEquals(setOf("guest", "both", "server"), localSchedules.schedules.keys)
        assertEquals(setOf("guest", "both", "server"), remoteSchedules.schedules.keys)
        assertEquals("새 이름", localSchedules.schedules.getValue("both").title)
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun goalsAreStillSyncedWhenTheServerRefusesSchedules() = runBlocking {
        remoteSchedules.refuses = true
        localGoals.saveGoals(listOf(MonthlyGoal(YearMonth.parse("2026-12"), "매일 읽기", T1)))

        assertTrue(runCatching { synchronizer.sync(UID) }.isFailure)

        assertEquals("매일 읽기", remoteGoals.goals.getValue(UID).getValue("2026-12").text)
    }

    @Test
    fun goalsAreNotSharedBetweenAccounts() = runBlocking {
        remoteGoals.pushGoals(
            "other",
            listOf(MonthlyGoal(YearMonth.parse("2026-12"), "남의 목표", Instant.parse("2026-12-15T00:00:00Z"))),
        )

        synchronizer.sync(UID)

        assertTrue(localGoals.goals.isEmpty())
    }

    @Test
    fun diariesAreMergedByDateAndTheNewerWriteWins() = runBlocking {
        val day = LocalDate.parse("2026-12-10")
        local.diaries[DiaryEntry.idFor(day)] = DiaryEntry(day, "이 기기", Instant.parse("2026-12-10T10:00:00Z"))
        remote.putFromAnotherDevice(
            DiaryEntry(day, "다른 기기", Instant.parse("2026-12-10T08:00:00Z"), Instant.parse("2026-12-10T22:00:00Z")),
        )
        val other = LocalDate.parse("2026-12-09")
        remote.putFromAnotherDevice(DiaryEntry(other, "어제", Instant.parse("2026-12-09T10:00:00Z")))

        synchronizer.sync(UID)

        assertEquals("다른 기기", local.diaries.getValue("2026-12-10").body)
        assertEquals("어제", local.diaries.getValue("2026-12-09").body)
        assertEquals(setOf("2026-12-10", "2026-12-09"), remote.diaryValues.keys)
    }

    @Test
    fun changedDiaryIsUploadedFromTheOutbox() = runBlocking {
        val day = LocalDate.parse("2026-12-11")
        val entry = DiaryEntry(day, "오늘", Instant.parse("2026-12-11T09:00:00Z"))
        local.diaries[entry.syncId] = entry
        outbox.record(SyncKind.DIARY, entry.syncId, entry.updatedAt)

        synchronizer.sync(UID)

        assertEquals("오늘", remote.diaryValues.getValue("2026-12-11").body)
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun firstSyncUploadsGuestRecordsAndDownloadsServerRecords() = runBlocking {
        // 비로그인 때 만든 습관과 구슬 (변경 목록에는 아무것도 없어도 첫 동기화가 전체를 올린다)
        local.habits["guest"] = habit("guest", "Read")
        local.beads["g1"] = bead("g1", "guest")
        remote.putFromAnotherDevice(habit("server", "Run"))

        synchronizer.sync(UID)

        assertEquals(setOf("guest", "server"), local.habits.keys)
        assertEquals(setOf("guest", "server"), remote.habitValues.keys)
        assertEquals(setOf("g1"), remote.beadValues.keys)
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun newerServerCopyReplacesLocalAndNewerLocalCopyIsUploaded() = runBlocking {
        local.habits["a"] = habit("a", "old local", updatedAt = T1)
        local.habits["b"] = habit("b", "new local", updatedAt = T2)
        remote.putFromAnotherDevice(habit("a", "new server", updatedAt = T2))
        remote.putFromAnotherDevice(habit("b", "old server", updatedAt = T1))

        synchronizer.sync(UID)

        assertEquals("new server", local.habits.getValue("a").title)
        assertEquals("new local", remote.habitValues.getValue("b").title)
    }

    @Test
    fun localChangesAreUploadedAndClearedFromTheOutbox() = runBlocking {
        synchronizer.sync(UID)
        val drop = bead("x", "h")
        local.beads["x"] = drop
        outbox.record(SyncKind.BEAD, "x", drop.updatedAt)

        synchronizer.sync(UID)

        assertEquals(drop, remote.beadValues["x"])
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun changeMadeWhileUploadingStaysInTheOutbox() = runBlocking {
        synchronizer.sync(UID)
        local.beads["x"] = bead("x", "h", updatedAt = T1)
        outbox.record(SyncKind.BEAD, "x", T1)
        remote.duringPush = {
            // 올리는 사이 같은 구슬의 정지 위치가 저장됐다
            local.beads["x"] = bead("x", "h", updatedAt = T2)
            outbox.record(SyncKind.BEAD, "x", T2)
        }

        synchronizer.sync(UID)

        assertEquals(mapOf("x" to T2), outbox.pending(SyncKind.BEAD))
    }

    @Test
    fun habitsAreUploadedEvenWhenTheServerRefusesDiaries() = runBlocking {
        remote.refusesDiaries = true
        local.habits["h"] = habit("h", "Read")
        outbox.record(SyncKind.HABIT, "h", T1)

        assertTrue(runCatching { synchronizer.sync(UID) }.isFailure)

        assertTrue("h" in remote.habitValues)
        assertTrue(outbox.isEmpty())
        assertTrue("병을 다 맞췄으면 새 병을 만들 때 기다리지 않는다", synchronizer.hasSynced(UID))
    }

    @Test
    fun aPendingChangeOlderThanTheServerCopyLeavesTheOutbox() = runBlocking {
        remote.putFromAnotherDevice(habit("h", "New name", updatedAt = T2))
        local.habits["h"] = habit("h", "Old name", updatedAt = T1)
        outbox.record(SyncKind.HABIT, "h", T1)

        synchronizer.sync(UID)

        assertEquals("New name", local.habits.getValue("h").title)
        assertTrue("더 새로운 서버 값을 받았으니 올릴 것이 남지 않는다", outbox.isEmpty())
    }

    @Test
    fun pausingDoesNotWaitForAnUploadThatNeverEnds() = runBlocking {
        local.habits["h"] = habit("h", "Read")
        outbox.record(SyncKind.HABIT, "h", T1)
        val uploading = CompletableDeferred<Unit>()
        remote.duringPush = {
            uploading.complete(Unit)
            awaitCancellation()
        }
        val stuck = async { runCatching { synchronizer.sync(UID) } }
        uploading.await()

        val signedOut = withTimeoutOrNull(WAIT_MILLIS) { synchronizer.whilePaused { true } }

        assertEquals(true, signedOut)
        assertTrue(stuck.await().exceptionOrNull() is SyncInterruptedException)
        assertEquals(setOf("h"), outbox.pending(SyncKind.HABIT).keys)
    }

    @Test
    fun failedUploadKeepsEverythingForTheNextTry() = runBlocking {
        local.habits["guest"] = habit("guest", "Read")
        remote.failPush = true

        val failed = runCatching { synchronizer.sync(UID) }.isFailure

        assertTrue(failed)
        assertEquals(setOf("guest"), outbox.pending(SyncKind.HABIT).keys)
        remote.failPush = false
        synchronizer.sync(UID)
        assertEquals(setOf("guest"), remote.habitValues.keys)
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun laterSyncsReadOnlyWhatChangedOnTheServer() = runBlocking {
        repeat(5) { remote.putFromAnotherDevice(bead("b$it", "h")) }
        synchronizer.sync(UID)
        val readsAfterFirstSync = remote.reads

        remote.putFromAnotherDevice(bead("new", "h"))
        synchronizer.sync(UID)

        assertEquals(1, remote.reads - readsAfterFirstSync)
        assertTrue("new" in local.beads)
    }

    @Test
    fun serverDeletionReachesThisDevice() = runBlocking {
        local.beads["x"] = bead("x", "h", updatedAt = T1)
        synchronizer.sync(UID)

        remote.putFromAnotherDevice(bead("x", "h", updatedAt = T2, deletedAt = T2))
        synchronizer.sync(UID)

        assertFalse(local.beads.getValue("x").isActive)
    }

    private fun habit(id: String, title: String, updatedAt: Instant = T1) = Habit(
        id = id,
        title = title,
        subtitle = null,
        startDate = LocalDate.of(2026, 12, 1),
        beadStyle = BeadStyle.WOOD,
        createdAt = T1,
        updatedAt = updatedAt,
    )

    private fun bead(id: String, habitId: String, updatedAt: Instant = T1, deletedAt: Instant? = null) = BeadDrop(
        id = id,
        habitId = habitId,
        droppedAt = T1,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
    )

    private fun schedule(id: String, title: String, updatedAt: Instant) =
        Schedule(id, LocalDate.of(2026, 12, 24), null, title, createdAt = T1, updatedAt = updatedAt)

    private companion object {
        const val WAIT_MILLIS = 5_000L
        const val UID = "uid"
        val T1: Instant = Instant.parse("2026-12-01T09:00:00Z")
        val T2: Instant = Instant.parse("2026-12-01T10:00:00Z")
    }

    @Test
    fun sharedJarsNeverGoToThePersonalBackup() = runBlocking {
        local.habits["jar"] = habit("jar", "Run together").copy(sharedJarId = "jar")
        local.beads["s1"] = bead("s1", "jar")
        local.habits["mine"] = habit("mine", "Read")

        synchronizer.sync(UID)

        assertEquals(setOf("mine"), remote.habitValues.keys)
        assertTrue(remote.beadValues.isEmpty())
    }
}
