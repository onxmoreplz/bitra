package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class HistoryYearTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val state = HabitDetailState(
        isLoading = false,
        beadStyle = BeadStyle.ALTERNATING,
        dailyLimit = 2,
        startDate = LocalDate.of(2025, 12, 1),
        today = today,
        zone = ZoneOffset.UTC,
        boardYear = 2026,
    )

    private fun drop(day: LocalDate, hour: Int = 7, owner: String? = null, note: String? = null) = BeadDrop(
        id = "$day-$hour-$owner",
        habitId = "h",
        droppedAt = day.atTime(hour, 10).toInstant(ZoneOffset.UTC),
        ownerUid = owner,
        note = note,
    )

    @Test
    fun aClosedPageHasNoHistory() {
        assertNull(state.copy(boardYear = null).historyYear())
        assertNull(state.copy(today = null).historyYear())
    }

    @Test
    fun aYearCountsOnlyItsOwnBeads() {
        val lastYear = LocalDate.of(2025, 12, 31)
        val drops = listOf(drop(lastYear), drop(today.minusDays(1)), drop(today, 7), drop(today, 9))
        val history = state.copy(drops = drops).historyYear()!!
        assertEquals(3, history.beads)
        assertEquals(setOf(today.minusDays(1), today), history.beadDays)
        assertEquals(LocalDate.of(2026, 1, 1), history.from)
        assertEquals(358, history.totalDays)
        assertEquals(2, history.currentStreak)
        assertEquals(2, history.longestRun)

        val past = state.copy(drops = drops, boardYear = 2025).historyYear()!!
        assertEquals(1, past.beads)
        assertEquals(LocalDate.of(2025, 12, 1), past.from)
        assertEquals(lastYear, past.to)
        assertEquals(listOf(YearMonth.of(2025, 12)), past.months)
    }

    @Test
    fun aFullerDayFillsMore() {
        val drops = listOf(drop(today.minusDays(1)), drop(today, 7), drop(today, 9))
        val days = state.copy(drops = drops).historyYear()!!.days
        assertEquals(0.5f, days.getValue(today.minusDays(1)).fill)
        assertEquals(1f, days.getValue(today).fill)
        // 나무·흰·나무 차례로 담긴다: 하루는 마지막 구슬의 색이다
        assertEquals(1, days.getValue(today).colors.size)
    }

    @Test
    fun aSharedDayShowsWhoFilledIt() {
        val members = listOf(
            JarMember("h", "me", "Ada", BeadColor.WOOD, Instant.EPOCH),
            JarMember("h", "mina", "Mina", BeadColor.WHITE, Instant.EPOCH),
        )
        val drops = listOf("mina" to 1L, "mina" to 0L, "me" to 0L)
            .map { (who, ago) -> drop(today.minusDays(ago), owner = who) }
        val history = state.copy(shared = SharedJarInfo(members, myUid = "me"), drops = drops).historyYear()!!
        assertEquals(listOf(BeadColor.WHITE), history.days.getValue(today.minusDays(1)).colors)
        assertEquals(setOf(BeadColor.WOOD, BeadColor.WHITE), history.days.getValue(today).colors.toSet())
        assertEquals("the limit counts for each person", 0.5f, history.days.getValue(today).fill)
    }

    @Test
    fun theFirstWeekCountsDaysAsTheyAre() {
        val new = state.copy(startDate = today.minusDays(2), drops = listOf(drop(today.minusDays(2)), drop(today)))
        assertEquals(2.0, new.historyYear()!!.daysPerWeek, 0.0)
        val twoWeeks = state.copy(startDate = today.minusDays(13), drops = (0L..8L).map { drop(today.minusDays(it)) })
        assertEquals(4.5, twoWeeks.historyYear()!!.daysPerWeek, 0.0)
    }

    @Test
    fun habitsAreNamedOnlyWhenTheyAreClear() {
        // 화요일마다 7시쯤, 나머지는 제각각
        val tuesdays = (0L..5L).map { drop(LocalDate.of(2026, 12, 22).minusWeeks(it), hour = 6 + (it % 2).toInt()) }
        val clear = state.copy(drops = tuesdays + drop(today, hour = 20)).historyYear()!!.rhythm
        assertEquals(DayOfWeek.TUESDAY, clear.busiestDay)
        assertEquals(6, clear.usualHour)

        val few = state.copy(drops = tuesdays.take(3)).historyYear()!!.rhythm
        assertNull(few.busiestDay)
        assertNull(few.usualHour)

        val spread = (0L..6L).map { drop(today.minusDays(it), hour = (it * 3).toInt()) }
        val even = state.copy(drops = spread).historyYear()!!.rhythm
        assertNull(even.busiestDay)
        assertNull(even.usualHour)
    }

    @Test
    fun midnightNeighboursCountTogether() {
        val late = (0L..7L).map { drop(today.minusDays(it), hour = if (it % 2 == 0L) 23 else 0) }
        assertTrue(state.copy(drops = late).historyYear()!!.rhythm.usualHour in setOf(23, 0))
    }

    @Test
    fun notesComeNewestFirst() {
        val first = drop(today.minusDays(3), note = "first")
        val drops = listOf(first, drop(today.minusDays(1)), drop(today, note = "last"))
        assertEquals(listOf("last", "first"), state.copy(drops = drops).historyYear()!!.noted.map { it.note })
    }

    @Test
    fun aRunCarriedOverFromLastYearIsAlsoTheLongest() {
        val newYear = LocalDate.of(2027, 1, 2)
        val carried = state.copy(
            today = newYear,
            boardYear = 2027,
            drops = (0L..9L).map { drop(newYear.minusDays(it)) }.reversed(),
        ).historyYear()!!
        assertEquals(10, carried.currentStreak)
        assertEquals(10, carried.longestRun)
        assertTrue(carried.isOnLongestRun)
        // 해가 바뀐 지 이틀이라 한 주 평균은 아직 말하지 않는다
        assertFalse(carried.hasWeeklyPace)
    }
}
