package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.notice.AppNotice
import com.habittracker.bitra.core.data.notice.AppNotices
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

/** 로그인이 저절로 풀리면 그 계정의 기록이 다음 사람에게 넘어가지 않는다 (2026-12-28). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccountSessionTest {

    private val device = FakeAccountDevice()
    private val notices = AppNotices()
    private var signedIn: String? = null
    private val session = AccountSession(synchronizer(), device, { signedIn }, notices)

    @Test
    fun aSessionEndedByTheServerClearsTheDeviceAndSaysSo() = runBlocking {
        signIn(ADA)

        signedIn = null
        session.endIfLost()

        assertEquals(listOf("keep $ADA", "forget"), device.done)
        assertNull(device.owner)
        assertEquals(AppNotice.SessionEnded, notice())
    }

    @Test
    fun guestRecordsAreLeftAlone() = runBlocking {
        session.endIfLost()

        assertEquals(emptyList<String>(), device.done)
        assertNull(notice())
    }

    @Test
    fun aLivingSessionIsLeftAlone() = runBlocking {
        signIn(ADA)

        session.endIfLost()

        assertEquals(emptyList<String>(), device.done)
        assertEquals(ADA, device.owner)
    }

    /** 로그아웃 버튼으로 끝낸 뒤에도 로그인 상태 신호가 온다. 두 번 비우거나 "로그인이 풀렸다"고 알리지 않는다. */
    @Test
    fun signingOutOnPurposeIsNotReportedAsALostSession() = runBlocking {
        signIn(ADA)

        signedIn = null
        session.forgetDevice()
        session.endIfLost()

        assertEquals(listOf("forget"), device.done)
        assertNull(notice())
    }

    /** 기기를 비우다 앱이 꺼졌다: 주인이 그대로 적혀 있어 다음에 이어서 비운다. */
    @Test
    fun anInterruptedCleanUpIsFinishedNextTime() = runBlocking {
        signIn(ADA)
        signedIn = null
        device.failsToForget = true
        runCatching { session.endIfLost() }
        assertEquals(ADA, device.owner)

        device.failsToForget = false
        session.endIfLost()

        assertNull(device.owner)
        assertEquals(AppNotice.SessionEnded, notice())
    }

    private fun signIn(uid: String) {
        signedIn = uid
        session.opened(uid)
    }

    private suspend fun notice(): AppNotice? = withTimeoutOrNull(NOTICE_MILLIS) { notices.posted.first() }

    private fun synchronizer(): Synchronizer {
        val store = FakeLocalSyncStore()
        val outbox = FakeSyncOutbox()
        val cursors = FakeSyncCursors()
        val time = timeSourceAt("2026-12-28T09:00:00Z")
        return Synchronizer(
            store,
            FakeRemoteSyncStore(),
            outbox,
            cursors,
            SyncFollowers(
                SharedJarSynchronizer(store, FakeSharedJarRemote(), outbox, cursors, time),
                GoalSynchronizer(FakeLocalGoalSync(), FakeRemoteGoalStore(), outbox, cursors),
                ScheduleSynchronizer(FakeLocalScheduleSync(), FakeRemoteScheduleStore(), outbox, cursors),
            ),
        )
    }

    private class FakeAccountDevice : AccountDevice {
        override var owner: String? = null
        val done = mutableListOf<String>()
        var failsToForget = false

        override suspend fun keepUnsent(uid: String): Boolean {
            done += "keep $uid"
            return true
        }

        override suspend fun forget() {
            if (failsToForget) throw IOException("disk")
            done += "forget"
            owner = null
        }
    }

    private companion object {
        const val ADA = "ada"
        const val NOTICE_MILLIS = 200L
    }
}
