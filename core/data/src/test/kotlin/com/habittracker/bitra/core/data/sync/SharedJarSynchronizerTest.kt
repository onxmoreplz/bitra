package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.testdouble.FakeLocalSyncStore
import com.habittracker.bitra.core.data.testdouble.FakeSharedJarRemote
import com.habittracker.bitra.core.data.testdouble.FakeSyncCursors
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class SharedJarSynchronizerTest {

    private val local = FakeLocalSyncStore()
    private val remote = FakeSharedJarRemote()
    private val outbox = FakeSyncOutbox()
    private val cursors = FakeSyncCursors()
    private val synchronizer =
        SharedJarSynchronizer(local, remote, outbox, cursors, timeSourceAt("2026-12-07T09:00:00Z"))

    private val me = JarMember(JAR, ME, "Doyoung", BeadColor.WOOD, T0)
    private val mina = JarMember(JAR, MINA, "Mina", BeadColor.WHITE, T0)

    @Test
    fun aJarImJoinedIsDownloadedWithItsMembers() = runBlocking {
        remote.jars[JAR] = RemoteJar(jarHabit(), listOf(me, mina))

        synchronizer.sync(ME)

        assertEquals("Run together", local.habits.getValue(JAR).title)
        assertEquals(setOf(ME, MINA), local.members.keys.map { it.second }.toSet())
    }

    @Test
    fun aJarILeftOnAnotherDeviceIsRetiredHereWithoutUploading() = runBlocking {
        // 다른 기기에서 떠났다: 서버의 멤버 목록에 내가 없다
        remote.jars[JAR] = RemoteJar(jarHabit(), listOf(me.copy(leftAt = T0), mina))
        local.habits[JAR] = jarHabit()

        synchronizer.sync(ME)

        assertNotNull("이 기기에서도 내린다", local.habits.getValue(JAR).deletedAt)
        assertTrue("이미 떠난 병이라 올리지 않는다", outbox.pending(SyncKind.SHARED_HABIT).isEmpty())
    }

    @Test
    fun partnerBeadsArriveStampedWithTheirArrivalTime() = runBlocking {
        remote.jars[JAR] = RemoteJar(jarHabit(), listOf(me, mina))
        // 상대가 오프라인에서 오래전에 담은 구슬
        remote.putFromPartner(BeadDrop("m1", JAR, T0, ownerUid = MINA))

        synchronizer.sync(ME)

        val arrived = local.beads.getValue("m1")
        assertNotNull("도착 순서로 쌓이도록 받은 시각을 남긴다", arrived.receivedAt)
        assertTrue(arrived.receivedAt!! > arrived.droppedAt)
    }

    @Test
    fun arrivalTimeSurvivesALaterServerCopy() = runBlocking {
        remote.jars[JAR] = RemoteJar(jarHabit(), listOf(me, mina))
        remote.putFromPartner(BeadDrop("m1", JAR, T0, ownerUid = MINA))
        synchronizer.sync(ME)
        val firstArrival = local.beads.getValue("m1").receivedAt

        // 상대가 나중에 메모를 달았다 (서버 사본에는 도착 시각이 없다)
        remote.putFromPartner(BeadDrop("m1", JAR, T0, ownerUid = MINA, note = "rainy", updatedAt = T0.plusSeconds(60)))
        synchronizer.sync(ME)

        assertEquals("rainy", local.beads.getValue("m1").note)
        assertEquals("무더기 순서가 바뀌지 않게 처음 도착 시각을 지킨다", firstArrival, local.beads.getValue("m1").receivedAt)
        assertTrue("상대 구슬은 다시 올리지 않는다", outbox.pending(SyncKind.SHARED_BEAD).isEmpty())
    }

    @Test
    fun onlyMyBeadsAreUploadedAndTheOutboxEmpties() = runBlocking {
        remote.jars[JAR] = RemoteJar(jarHabit(), listOf(me, mina))
        local.habits[JAR] = jarHabit()
        local.beads["mine"] = BeadDrop("mine", JAR, T0, ownerUid = ME)
        outbox.record(SyncKind.SHARED_BEAD, "mine", T0)

        synchronizer.sync(ME)

        assertEquals(setOf("mine"), remote.beadValues.keys)
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun beadsOfAJarILeftDoNotStayInTheOutbox() = runBlocking {
        // 다른 기기에서 이미 떠난 병에, 이 기기에서 못 올린 구슬이 남아 있다
        remote.jars[JAR] = RemoteJar(jarHabit(), listOf(me.copy(leftAt = T0), mina))
        local.habits[JAR] = jarHabit()
        local.beads["mine"] = BeadDrop("mine", JAR, T0, ownerUid = ME)
        outbox.record(SyncKind.SHARED_BEAD, "mine", T0)

        synchronizer.sync(ME)

        assertTrue("서버가 받지 않을 구슬이라 보내지 않는다", remote.beadValues.isEmpty())
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun aFailedUploadIsKeptForNextTime() = runBlocking {
        remote.jars[JAR] = RemoteJar(jarHabit(), listOf(me, mina))
        local.habits[JAR] = jarHabit()
        local.beads["mine"] = BeadDrop("mine", JAR, T0, ownerUid = ME)
        outbox.record(SyncKind.SHARED_BEAD, "mine", T0)
        remote.failPush = true

        runCatching { synchronizer.sync(ME) }

        assertEquals(setOf("mine"), outbox.pending(SyncKind.SHARED_BEAD).keys)
    }

    private fun jarHabit() = Habit(
        id = JAR,
        title = "Run together",
        subtitle = null,
        startDate = LocalDate.of(2026, 12, 7),
        beadStyle = BeadStyle.WOOD,
        createdAt = T0,
        updatedAt = T0,
        sharedJarId = JAR,
    )

    private companion object {
        const val JAR = "jar-1"
        const val ME = "me"
        const val MINA = "mina"
        val T0: Instant = Instant.parse("2026-12-01T09:00:00Z")
    }
}
