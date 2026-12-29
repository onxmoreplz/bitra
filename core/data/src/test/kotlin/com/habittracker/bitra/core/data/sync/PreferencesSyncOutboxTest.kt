package com.habittracker.bitra.core.data.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreferencesSyncOutboxTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file = context.getSharedPreferences("bitra_sync_outbox", Context.MODE_PRIVATE)

    /** 달력을 없애기 전에 못 올린 일정이 남아 있으면, 로그아웃할 때마다 못 올린 기록이 있다고 보게 된다. */
    @Test
    fun changesOfARetiredKindAreDropped() {
        file.edit().putLong("SCHEDULE:s", 1L).commit()

        assertTrue(PreferencesSyncOutbox(context).isEmpty())
    }

    @Test
    fun changesOfEveryLivingKindSurviveARestart() {
        val at = Instant.ofEpochMilli(1)
        val before = PreferencesSyncOutbox(context)
        SyncKind.entries.forEach { before.record(it, "id", at) }

        val after = PreferencesSyncOutbox(context)

        SyncKind.entries.forEach { assertEquals(mapOf("id" to at), after.pending(it)) }
    }
}
