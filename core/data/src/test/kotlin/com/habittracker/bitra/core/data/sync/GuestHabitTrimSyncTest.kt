package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.testdouble.FakeLocalGoalSync
import com.habittracker.bitra.core.data.testdouble.FakeLocalScheduleSync
import com.habittracker.bitra.core.data.testdouble.FakeRemoteScheduleStore
import com.habittracker.bitra.core.data.testdouble.FakeLocalSyncStore
import com.habittracker.bitra.core.data.testdouble.FakeRemoteGoalStore
import com.habittracker.bitra.core.data.testdouble.FakeRemoteSyncStore
import com.habittracker.bitra.core.data.testdouble.FakeSharedJarRemote
import com.habittracker.bitra.core.data.testdouble.FakeSyncCursors
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** 앱 데이터를 지우고 비회원으로 하나 만든 뒤 다시 로그인해 무료 한도를 넘던 구멍 (2026-12-16). */
class GuestHabitTrimSyncTest {

    private val local = FakeLocalSyncStore()
    private val remote = FakeRemoteSyncStore()
    private val outbox = FakeSyncOutbox()
    private val cursors = FakeSyncCursors()
    private val gate = RecordingGate(limit = 1)
    private val synchronizer = Synchronizer(
        local,
        remote,
        outbox,
        cursors,
        SyncFollowers(
            SharedJarSynchronizer(local, FakeSharedJarRemote(), outbox, cursors, timeSourceAt("2026-12-16T09:00:00Z")),
            GoalSynchronizer(FakeLocalGoalSync(), FakeRemoteGoalStore(), outbox, cursors),
            ScheduleSynchronizer(FakeLocalScheduleSync(), FakeRemoteScheduleStore(), outbox, cursors),
        ),
        gate,
    )

    @Test
    fun guestHabitIsNotMovedIntoAFullAccount() = runBlocking {
        remote.putFromAnotherDevice(habit("account", T1))
        // 데이터를 지운 기기에서 비회원으로 만든 습관과 구슬
        local.habits["guest"] = habit("guest", T2)
        local.beads["b"] = BeadDrop(id = "b", habitId = "guest", droppedAt = T2, updatedAt = T2)
        outbox.record(SyncKind.HABIT, "guest", T2)

        synchronizer.sync(UID)

        assertEquals(setOf("account"), local.habits.keys)
        assertTrue(local.beads.isEmpty())
        assertFalse("guest" in remote.habitValues)
        assertEquals(listOf(1), gate.dropped)
    }

    @Test
    fun guestHabitMovesIntoAnEmptyAccount() = runBlocking {
        local.habits["guest"] = habit("guest", T2)

        synchronizer.sync(UID)

        assertTrue("guest" in remote.habitValues)
        assertTrue(gate.dropped.isEmpty())
    }

    @Test
    fun repeatingTheTrickNeverGrowsTheAccount() = runBlocking {
        remote.putFromAnotherDevice(habit("account", T1))
        repeat(3) { round ->
            // 로그아웃·데이터 삭제: 이 기기 기록과 동기화 상태가 비어 다음 동기화가 첫 동기화가 된다
            local.habits.clear()
            local.beads.clear()
            outbox.clear()
            cursors.clear()
            local.habits["guest$round"] = habit("guest$round", T2)
            synchronizer.sync(UID)
        }
        assertEquals(setOf("account"), remote.habitValues.filterValues { it.isActive }.keys)
    }

    @Test
    fun ordinaryResyncAsksNothing() = runBlocking {
        remote.putFromAnotherDevice(habit("account", T1))
        synchronizer.sync(UID)
        cursors.clear()

        synchronizer.sync(UID)

        assertEquals(0, gate.asked)
    }

    private class RecordingGate(private val limit: Int?) : GuestHabitGate {
        val dropped = mutableListOf<Int>()
        var asked = 0

        override suspend fun ownedLimit(uid: String): Int? {
            asked++
            return limit
        }

        override fun dropped(count: Int) {
            dropped += count
        }
    }

    private fun habit(id: String, createdAt: Instant) = Habit(
        id = id,
        title = id,
        subtitle = null,
        startDate = LocalDate.of(2026, 12, 16),
        beadStyle = BeadStyle.WOOD,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    private companion object {
        const val UID = "uid"
        val T1: Instant = Instant.parse("2026-12-01T09:00:00Z")
        val T2: Instant = Instant.parse("2026-12-16T09:00:00Z")
    }
}
