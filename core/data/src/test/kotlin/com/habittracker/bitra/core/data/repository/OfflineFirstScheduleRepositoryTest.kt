package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.testdouble.FakeScheduleDao
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.SequentialIds
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class OfflineFirstScheduleRepositoryTest {

    private val dao = FakeScheduleDao()
    private val outbox = FakeSyncOutbox()
    private val repository =
        OfflineFirstScheduleRepository(dao, timeSourceAt("2026-12-22T09:00:00Z"), SequentialIds(), outbox)
    private val day = LocalDate.of(2026, 12, 24)

    private suspend fun all() = repository.observeAll().first()

    @Test
    fun aNewScheduleKeepsItsTimeAndIsLeftForTheServer() = runBlocking {
        repository.save(ScheduleDraft(null, day, LocalTime.of(19, 30), "저녁 약속"))
        val saved = all().single()
        assertEquals(LocalTime.of(19, 30), saved.time)
        assertEquals(setOf(saved.id), outbox.pending(SyncKind.SCHEDULE).keys)
    }

    @Test
    fun editingKeepsTheSameRecordAndMovesItsTimeForward() = runBlocking {
        repository.save(ScheduleDraft(null, day, null, "휴가"))
        val before = all().single()
        repository.save(ScheduleDraft(before.id, day.plusDays(1), null, "휴가"))
        val after = all().single()
        assertEquals(before.id, after.id)
        assertEquals(day.plusDays(1), after.date)
        assertTrue(after.updatedAt > before.updatedAt)
    }

    @Test
    fun savingWithoutAChangeWritesNothing() = runBlocking {
        repository.save(ScheduleDraft(null, day, null, "휴가"))
        val before = all().single()
        repository.save(ScheduleDraft(before.id, day, null, " 휴가 "))
        assertEquals(before, all().single())
    }

    @Test
    fun theKindRepeatAndReminderAreKept() = runBlocking {
        val draft = ScheduleDraft(null, day, null, "엄마 생신", ScheduleKind.BIRTHDAY, true, ScheduleReminder.DAY_BEFORE)
        repository.save(draft)
        val saved = all().single()
        assertEquals(ScheduleKind.BIRTHDAY, saved.kind)
        assertTrue(saved.yearly)
        assertEquals(ScheduleReminder.DAY_BEFORE, saved.reminder)
    }

    @Test
    fun theLastDayAndEndTimeAreKept() = runBlocking {
        val evening = LocalTime.of(19, 0)
        repository.save(ScheduleDraft(null, day, evening, "송년회", moreDays = 1, endTime = LocalTime.of(1, 0)))
        val saved = all().single()
        assertEquals(1L, saved.moreDays)
        assertEquals(LocalTime.of(1, 0), saved.endTime)
        // 하루 종일로 바꾸면 끝나는 시각도 함께 지운다
        repository.save(ScheduleDraft(saved.id, day, null, "송년회", moreDays = 1, endTime = LocalTime.of(1, 0)))
        assertEquals(null, all().single().endTime)
    }

    @Test
    fun aBlankTitleIsIgnored() = runBlocking {
        repository.save(ScheduleDraft(null, day, null, "  "))
        assertTrue(all().isEmpty())
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun deletingLeavesATraceForOtherDevices() = runBlocking {
        repository.save(ScheduleDraft(null, day, null, "취소된 약속"))
        val id = all().single().id
        repository.delete(id)
        assertTrue(all().isEmpty())
        assertTrue(dao.getAll().single().deletedAt != null)
        assertEquals(setOf(id), outbox.pending(SyncKind.SCHEDULE).keys)
    }
}
