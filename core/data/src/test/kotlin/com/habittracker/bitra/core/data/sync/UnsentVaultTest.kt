package com.habittracker.bitra.core.data.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.habittracker.bitra.core.data.testdouble.FakeLocalGoalSync
import com.habittracker.bitra.core.data.testdouble.FakeLocalScheduleSync
import com.habittracker.bitra.core.data.testdouble.FakeLocalSyncStore
import com.habittracker.bitra.core.data.testdouble.FakeRemoteGoalStore
import com.habittracker.bitra.core.data.testdouble.FakeRemoteScheduleStore
import com.habittracker.bitra.core.data.testdouble.FakeRemoteSyncStore
import com.habittracker.bitra.core.data.testdouble.FakeSharedJarRemote
import com.habittracker.bitra.core.data.testdouble.FakeSyncCursors
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.database.KeptDatabases
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.Schedule
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** 로그아웃은 언제든 되고, 못 올린 기록은 같은 계정으로 돌아올 때까지 사라지지 않는다 (2026-12-27). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UnsentVaultTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val store = FakeLocalSyncStore()
    private val schedules = FakeLocalScheduleSync()
    private val goals = FakeLocalGoalSync()
    private val outbox = FakeSyncOutbox()
    private val cursors = FakeSyncCursors()
    private val remote = FakeRemoteSyncStore()
    private val remoteSchedules = FakeRemoteScheduleStore()
    private var signedIn: String? = ADA
    private val vault =
        RoomUnsentVault(context, KeptDatabases(context), LocalRecords(store, schedules, goals), outbox) { signedIn }
    private val synchronizer = Synchronizer(
        store,
        remote,
        outbox,
        cursors,
        SyncFollowers(
            SharedJarSynchronizer(store, FakeSharedJarRemote(), outbox, cursors, timeSourceAt("2026-12-27T09:00:00Z")),
            GoalSynchronizer(goals, FakeRemoteGoalStore(), outbox, cursors),
            ScheduleSynchronizer(schedules, remoteSchedules, outbox, cursors),
            vault,
        ),
        OneHabitGate,
    )

    @After
    fun tearDown() = runBlocking {
        vault.discard(ADA)
    }

    @Test
    fun everyKindOfUnsentRecordComesBackToTheSameAccount() = runBlocking {
        writeOneOfEach()

        assertTrue(vault.keep(ADA))
        signOut()
        signedIn = ADA

        assertEquals(setOf("h"), vault.bringBack(ADA))
        assertEquals("Read", store.habits.getValue("h").title)
        assertEquals("rainy", store.beads.getValue("b").note)
        assertEquals("오늘의 글", store.diaries.getValue(DiaryEntry.idFor(DAY)).body)
        assertEquals("치과", schedules.schedules.getValue("s").title)
        assertEquals("매일 | 읽기", goals.goals.getValue("2026-12").text)
        val waiting = SyncKind.entries.filter { outbox.pending(it).isNotEmpty() }
        assertEquals(listOf(SyncKind.HABIT, SyncKind.BEAD, SyncKind.DIARY, SyncKind.GOAL, SyncKind.SCHEDULE), waiting)
    }

    @Test
    fun nobodyElseSeesTheKeptRecords() = runBlocking {
        writeOneOfEach()
        vault.keep(ADA)
        signOut()

        // 로그아웃한 뒤 늦게 도는 옛 계정의 동기화
        assertNull(vault.bringBack(ADA))
        signedIn = "someone-else"
        assertNull(vault.bringBack("someone-else"))
        assertNull(vault.bringBack(ADA))

        assertTrue(store.habits.isEmpty())
        assertTrue(store.diaries.isEmpty())
    }

    @Test
    fun aLaterChangeOnThisPhoneIsNotOverwritten() = runBlocking {
        writeOneOfEach()
        vault.keep(ADA)
        signOut()
        store.saveDiaries(listOf(DiaryEntry(DAY, "비회원으로 다시 쓴 글", T2)))
        signedIn = ADA

        vault.bringBack(ADA)

        assertEquals("비회원으로 다시 쓴 글", store.diaries.getValue(DiaryEntry.idFor(DAY)).body)
    }

    @Test
    fun nothingIsKeptWhenEverythingWasSent() = runBlocking {
        store.habits["h"] = habit("h")

        assertFalse(vault.keep(ADA))
        assertNull(vault.bringBack(ADA))
    }

    /** 신고된 상황: 서버가 일정을 거절해(규칙 미게시) 못 올린 기록이 늘 남아 있다. */
    @Test
    fun recordsTheServerRefusedAreUploadedAfterSigningInAgain() = runBlocking {
        remoteSchedules.refuses = true
        writeOneOfEach()
        runCatching { synchronizer.sync(ADA) }
        assertEquals(setOf("s"), outbox.pending(SyncKind.SCHEDULE).keys)

        assertTrue(vault.keep(ADA))
        signOut()
        remoteSchedules.refuses = false
        signedIn = ADA
        synchronizer.sync(ADA)

        assertEquals("치과", remoteSchedules.schedules.getValue("s").title)
        assertEquals("치과", schedules.schedules.getValue("s").title)
        assertTrue(outbox.isEmpty())
        assertNull("돌아온 뒤에는 치워 둔 것이 남지 않는다", vault.bringBack(ADA))
    }

    /** 무료 한도(1개)가 찬 계정이라도, 치워 둔 습관과 비회원으로 만든 습관이 모두 남는다. */
    @Test
    fun keptAndGuestHabitsAllSurviveTheFreeLimit() = runBlocking {
        remote.putFromAnotherDevice(habit("on-server"))
        store.habits["kept"] = habit("kept")
        outbox.record(SyncKind.HABIT, "kept", T1)
        vault.keep(ADA)
        signOut()
        store.habits["guest"] = habit("guest", createdAt = T2)
        signedIn = ADA

        synchronizer.sync(ADA)

        assertEquals(setOf("on-server", "kept", "guest"), remote.habitValues.keys)
        assertEquals(setOf("on-server", "kept", "guest"), store.habits.keys)
    }

    private fun writeOneOfEach() {
        store.habits["h"] = habit("h")
        store.beads["b"] = BeadDrop(id = "b", habitId = "h", droppedAt = T1, updatedAt = T1, note = "rainy")
        store.diaries[DiaryEntry.idFor(DAY)] = DiaryEntry(DAY, "오늘의 글", T1)
        schedules.schedules["s"] = Schedule("s", DAY, null, "치과", createdAt = T1)
        goals.saveGoals(listOf(MonthlyGoal(YearMonth.parse("2026-12"), "매일 | 읽기", T1)))
        outbox.record(SyncKind.HABIT, "h", T1)
        outbox.record(SyncKind.BEAD, "b", T1)
        outbox.record(SyncKind.DIARY, DiaryEntry.idFor(DAY), T1)
        outbox.record(SyncKind.SCHEDULE, "s", T1)
        outbox.record(SyncKind.GOAL, "2026-12", T1)
    }

    /** 로그아웃: 이 기기의 기록과 동기화 상태를 모두 지운다. */
    private fun signOut() {
        signedIn = null
        store.habits.clear()
        store.beads.clear()
        store.diaries.clear()
        schedules.schedules.clear()
        goals.goals.clear()
        outbox.clear()
        cursors.clear()
    }

    private object OneHabitGate : GuestHabitGate {
        override suspend fun ownedLimit(uid: String): Int = 1

        override fun overLimit(count: Int) = Unit
    }

    private fun habit(id: String, createdAt: Instant = T1) = Habit(
        id = id,
        title = "Read",
        subtitle = null,
        startDate = DAY,
        beadStyle = BeadStyle.WOOD,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    private companion object {
        const val ADA = "ada"
        val DAY: LocalDate = LocalDate.of(2026, 12, 27)
        val T1: Instant = Instant.parse("2026-12-27T01:00:00Z")
        val T2: Instant = Instant.parse("2026-12-27T02:00:00Z")
    }
}
