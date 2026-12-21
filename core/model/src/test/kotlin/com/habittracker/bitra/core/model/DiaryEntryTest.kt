package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DiaryEntryTest {

    private val day = LocalDate.parse("2026-12-11")
    private val now = Instant.parse("2026-12-11T09:00:00Z")
    private val later = Instant.parse("2026-12-11T10:00:00Z")

    @Test
    fun idIsTheDate() {
        assertEquals("2026-12-11", DiaryEntry.idFor(day))
        assertEquals(day, DiaryEntry.dateOf("2026-12-11"))
        assertNull(DiaryEntry.dateOf("not-a-date"))
    }

    @Test
    fun daysFromJanuaryFirstUpToTodayCanBeEdited() {
        assertTrue(DiaryEntry.canEdit(day, day))
        assertTrue(DiaryEntry.canEdit(day.minusDays(1), day))
        assertTrue(DiaryEntry.canEdit(DiaryEntry.FIRST_DATE, day))
        assertFalse(DiaryEntry.canEdit(DiaryEntry.FIRST_DATE.minusDays(1), day))
        assertFalse(DiaryEntry.canEdit(day.plusDays(1), day))
    }

    @Test
    fun normalizeTrimsLineEndsAndTrailingBlankLines() {
        assertEquals("가  \n나".replace("  ", ""), DiaryEntry.normalize("가  \n나\n\n  "))
    }

    @Test
    fun normalizeKeepsInnerBlankLines() {
        assertEquals("가\n\n나", DiaryEntry.normalize("가\n\n나"))
    }

    @Test
    fun longTextIsClippedWithoutSplittingASurrogatePair() {
        val text = "a".repeat(DiaryEntry.MAX_LENGTH - 1) + "😀"
        val clipped = DiaryEntry.clip(text)
        assertEquals(DiaryEntry.MAX_LENGTH - 1, clipped.length)
        assertEquals(DiaryEntry.MAX_LENGTH, DiaryEntry.clip("a".repeat(DiaryEntry.MAX_LENGTH + 5)).length)
    }

    @Test
    fun clearingTheTextDeletesAndWritingAgainRevives() {
        val entry = DiaryEntry.create(day, "글", now)
        assertTrue(entry.isActive)
        val cleared = entry.rewritten("  ", later)
        assertFalse(cleared.isActive)
        assertEquals(later, cleared.updatedAt)
        val revived = cleared.rewritten("다시", later.plusSeconds(1))
        assertTrue(revived.isActive)
        assertEquals("다시", revived.body)
    }

    @Test
    fun blankFirstEntryComesBackDeleted() {
        assertFalse(DiaryEntry.create(day, "   ", now).isActive)
    }
}
