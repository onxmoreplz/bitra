package com.example.habittracker.feature.habitdetail

import com.example.habittracker.core.model.BeadDrop
import com.example.habittracker.core.model.BeadPosition
import com.example.habittracker.core.model.BeadStyle
import com.example.habittracker.core.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HabitDetailReducerTest {

    private val seoul = ZoneId.of("Asia/Seoul")
    private val today = LocalDate.of(2026, 12, 1)
    private val habit = Habit(
        "h",
        "아침 스트레칭",
        null,
        LocalDate.of(2026, 10, 20),
        BeadStyle.ALTERNATING,
        Instant.EPOCH,
        Instant.EPOCH,
    )
    private val loaded = HabitDetailState(isLoading = false, totalBeads = 34)

    private fun drops(count: Int, at: Instant) = (0 until count).map { BeadDrop("b$it", "h", at) }

    @Test
    fun dataCountsTotalAndTodayInLocalTime() {
        // 2026-12-01 00:30 KST = 2026-11-30 15:30 UTC → 서울 기준으로는 오늘
        val todayKst = Instant.parse("2026-11-30T15:30:00Z")
        val yesterday = Instant.parse("2026-11-30T14:30:00Z")
        val state = HabitDetailReducer.reduce(
            HabitDetailState(),
            habit,
            drops(2, todayKst) + BeadDrop("old", "h", yesterday),
            today,
            seoul,
        )
        assertEquals(3, state.totalBeads)
        assertEquals(2, state.todayBeads)
        assertEquals(43L, state.dayCount)
    }

    @Test
    fun missingHabitEndsLoadingAsMissing() {
        val state = HabitDetailReducer.reduce(HabitDetailState(), null, emptyList(), today, seoul)
        assertTrue(state.isMissing)
        assertFalse(state.canDropBead)
    }

    @Test
    fun dropBeadShowsUndo() {
        assertTrue(HabitDetailReducer.reduce(loaded, HabitDetailIntent.DropBead).showUndo)
    }

    @Test
    fun undoLastBeadHidesUndo() {
        val state = HabitDetailReducer.reduce(loaded.copy(showUndo = true), HabitDetailIntent.UndoLastBead)
        assertFalse(state.showUndo)
    }

    @Test
    fun dismissUndoHidesUndo() {
        val state = HabitDetailReducer.reduce(loaded.copy(showUndo = true), HabitDetailIntent.DismissUndo)
        assertFalse(state.showUndo)
    }

    @Test
    fun fullJarBlocksDroppingUntilNewJarStarts() {
        val full = loaded.copy(totalBeads = 100)
        assertTrue(full.isJarFullPending)
        assertEquals(100, full.beadsInJar)
        assertFalse(HabitDetailReducer.reduce(full, HabitDetailIntent.DropBead).showUndo)

        val started = HabitDetailReducer.reduce(full, HabitDetailIntent.StartNewJar)
        assertFalse(started.isJarFullPending)
        assertEquals(0, started.beadsInJar)
        assertTrue(started.canDropBead)
    }

    @Test
    fun jarDropsAreTheBeadsOfTheCurrentJarOnly() {
        val drops = (0 until 103).map { BeadDrop("b$it", "h", Instant.EPOCH.plusSeconds(it.toLong())) }
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops, today, seoul)
        assertEquals(listOf("b100", "b101", "b102"), state.jarDrops.map { it.id })
    }

    @Test
    fun pileSettledSavesOnlyUnsettledBeadsWhenCountsMatch() {
        val placed = BeadPosition(0f, 0.006f, 0f)
        val drops = listOf(
            BeadDrop("old", "h", Instant.EPOCH, restingPosition = placed),
            BeadDrop("new", "h", Instant.EPOCH.plusSeconds(1)),
        )
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops, today, seoul)
        val moved = BeadPosition(0.01f, 0.006f, 0f)
        val fresh = BeadPosition(0f, 0.018f, 0f)
        assertEquals(mapOf("new" to fresh), HabitDetailReducer.positionsToSave(state, listOf(moved, fresh)))
        assertEquals(emptyMap<String, BeadPosition>(), HabitDetailReducer.positionsToSave(state, listOf(fresh)))
    }
}
