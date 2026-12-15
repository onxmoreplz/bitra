package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadDrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

class NoteResurfacingTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 15)

    private fun drop(
        id: String,
        daysAgo: Long,
        note: String?,
        owner: String? = null,
        deleted: Boolean = false,
    ): BeadDrop {
        val at = ZonedDateTime.of(today.minusDays(daysAgo).atTime(21, 0), zone).toInstant()
        return BeadDrop(id, "h", at, note = note, ownerUid = owner, deletedAt = if (deleted) at else null)
    }

    /** 되살리는 날이 되는 날짜를 찾는다 (정해진 비율이라 몇 날 안에 나온다). */
    private fun firstResurfacingDay(drops: List<BeadDrop>, myUid: String? = null): Pair<LocalDate, ResurfacedNote> {
        for (offset in 0L until SEARCH_DAYS) {
            val day = today.plusDays(offset)
            NoteResurfacing.pick("h", drops, day, zone, myUid)?.let { return day to it }
        }
        error("$SEARCH_DAYS 일 안에 되살리는 날이 없다")
    }

    @Test
    fun nothingWithoutNotes() {
        val drops = listOf(drop("a", 30, null), drop("b", 20, "  "))
        repeat(SEARCH_DAYS.toInt()) { assertNull(NoteResurfacing.pick("h", drops, today.plusDays(it.toLong()), zone)) }
    }

    @Test
    fun sameDayGivesSameAnswer() {
        val drops = (10L..40L).map { drop("d$it", it, "note $it") }
        val first = NoteResurfacing.pick("h", drops, today, zone)
        repeat(5) { assertEquals(first, NoteResurfacing.pick("h", drops, today, zone)) }
    }

    @Test
    fun onlyAboutOneDayInThreeResurfaces() {
        val drops = (10L..40L).map { drop("d$it", it, "note $it") }
        val days = 300
        val hits = (0 until days).count { NoteResurfacing.pick("h", drops, today.plusDays(it.toLong()), zone) != null }
        assertTrue("$hits / $days", hits in (days / 5)..(days / 2))
    }

    @Test
    fun skipsRecentDeletedAndOthersNotes() {
        val drops = listOf(
            drop("recent", 3, "too recent"),
            drop("deleted", 30, "deleted", deleted = true),
            drop("partner", 30, "partner", owner = "partner-uid"),
            drop("mine", 30, "mine", owner = "me"),
        )
        val (_, picked) = firstResurfacingDay(drops, myUid = "me")
        assertEquals("mine", picked.beadId)
    }

    @Test
    fun reportsHowLongAgo() {
        val drops = listOf(drop("old", 47, "Rainy, but I still went."))
        val (day, picked) = firstResurfacingDay(drops)
        assertEquals("Rainy, but I still went.", picked.note)
        assertEquals(today.minusDays(47), picked.date)
        assertEquals(47 + (day.toEpochDay() - today.toEpochDay()), picked.daysAgo)
        assertNotNull(picked.beadId)
    }

    @Test
    fun noteExactlyAtTheMinimumAgeCounts() {
        val drops = listOf(drop("edge", NoteResurfacing.MIN_AGE_DAYS, "edge"))
        val (_, picked) = firstResurfacingDay(drops)
        assertEquals("edge", picked.beadId)
    }

    private companion object {
        const val SEARCH_DAYS = 60L
    }
}
