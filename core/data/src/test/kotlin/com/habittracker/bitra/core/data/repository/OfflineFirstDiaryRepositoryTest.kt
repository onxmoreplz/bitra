package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.testdouble.FakeDiaryDao
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstDiaryRepositoryTest {

    private val dao = FakeDiaryDao()
    private val outbox = FakeSyncOutbox()
    private val repository = OfflineFirstDiaryRepository(dao, timeSourceAt("2026-12-11T09:00:00Z"), outbox)
    private val today = LocalDate.parse("2026-12-11")

    @Test
    fun writingTodayStoresOneEntryAndLeavesItForTheServer() = runBlocking {
        assertTrue(repository.save(today, "첫 줄\n둘째 줄"))
        assertEquals("첫 줄\n둘째 줄", repository.observe(today).first()?.body)
        assertEquals(setOf("2026-12-11"), outbox.pending(SyncKind.DIARY).keys)
    }

    @Test
    fun pastDaysCanBeWrittenButFutureAndPreStartDaysCannot() = runBlocking {
        assertTrue(repository.save(today.minusDays(1), "어제 글"))
        assertFalse(repository.save(today.plusDays(1), "내일 글"))
        assertFalse(repository.save(DiaryEntry.FIRST_DATE.minusDays(1), "2025 글"))
        assertEquals(listOf("어제 글"), repository.observeEntries().first().map { it.body })
        assertEquals(setOf("2026-12-10"), outbox.pending(SyncKind.DIARY).keys)
    }

    @Test
    fun rewritingTodayKeepsOneEntry() = runBlocking {
        repository.save(today, "처음")
        assertTrue(repository.save(today, "고친 글"))
        assertEquals(listOf("고친 글"), repository.observeEntries().first().map { it.body })
    }

    @Test
    fun savingTheSameTextWritesNothing() = runBlocking {
        repository.save(today, "그대로")
        val before = outbox.pending(SyncKind.DIARY)
        assertFalse(repository.save(today, "그대로  "))
        assertEquals(before, outbox.pending(SyncKind.DIARY))
    }

    @Test
    fun clearingTheTextDeletesTheEntryAndWritingAgainRevivesIt() = runBlocking {
        repository.save(today, "지울 글")
        assertTrue(repository.save(today, "  \n "))
        assertNull(repository.observe(today).first())
        assertTrue(repository.save(today, "다시"))
        assertEquals("다시", repository.observe(today).first()?.body)
    }

    @Test
    fun latestEntriesComeNewestFirstUpToTheLimit() = runBlocking {
        repository.save(today.minusDays(2), "그제")
        repository.save(today, "오늘")
        repository.save(today.minusDays(1), "어제")
        assertEquals(listOf("오늘", "어제"), repository.observeLatest(2).first().map { it.body })
    }

    @Test
    fun entriesAreCountedPerHalfAndCanBeReadOneBookAtATime() = runBlocking {
        val nextYear = OfflineFirstDiaryRepository(dao, timeSourceAt("2027-01-02T09:00:00Z"), outbox)
        repository.save(today, "올해")
        nextYear.save(LocalDate.parse("2026-12-31"), "마지막 날")
        nextYear.save(LocalDate.parse("2026-06-30"), "상반기")
        nextYear.save(LocalDate.parse("2027-01-01"), "새해")
        val lateBook = DiaryHalf(2026, 2)
        assertEquals(
            listOf(DiaryVolume(DiaryHalf(2027, 1), 1), DiaryVolume(lateBook, 2), DiaryVolume(DiaryHalf(2026, 1), 1)),
            nextYear.observeVolumes().first(),
        )
        assertEquals(listOf("마지막 날", "올해"), nextYear.observeLatest(5, half = lateBook).first().map { it.body })
        assertEquals(DiaryHalf(2027, 1), nextYear.currentBook())
    }

    @Test
    fun searchingFindsOnlyEntriesWithThatTextAndTakesSignsLiterally() = runBlocking {
        repository.save(today, "매출이 100% 올랐다")
        repository.save(today.minusDays(1), "친구 100명을 만났다")
        assertEquals(listOf("매출이 100% 올랐다"), repository.observeLatest(5, "100%").first().map { it.body })
        assertEquals(2, repository.observeLatest(5, " 100 ").first().size)
        assertEquals(emptyList<DiaryEntry>(), repository.observeLatest(5, "여행").first())
    }

    @Test
    fun aBlankFirstEntryIsNotStored() = runBlocking {
        assertFalse(repository.save(today, "   "))
        assertTrue(outbox.isEmpty())
    }
}
