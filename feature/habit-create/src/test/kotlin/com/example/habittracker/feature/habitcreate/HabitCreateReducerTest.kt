package com.example.habittracker.feature.habitcreate

import com.example.habittracker.core.model.BeadStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitCreateReducerTest {

    private val ready = HabitCreateState(title = "독서", startDate = LocalDate.of(2026, 12, 1))

    @Test
    fun editTitleIsCappedAtMaxLength() {
        val state = HabitCreateReducer.reduce(ready, HabitCreateIntent.EditTitle("가".repeat(50)))
        assertEquals(HabitCreateState.TITLE_MAX_LENGTH, state.title.length)
    }

    @Test
    fun editSubtitleIsCappedAtMaxLength() {
        val state = HabitCreateReducer.reduce(ready, HabitCreateIntent.EditSubtitle("가".repeat(50)))
        assertEquals(HabitCreateState.SUBTITLE_MAX_LENGTH, state.subtitle.length)
    }

    @Test
    fun chooseBeadStyleChangesTheStyle() {
        val state = HabitCreateReducer.reduce(ready, HabitCreateIntent.ChooseBeadStyle(BeadStyle.BLACK))
        assertEquals(BeadStyle.BLACK, state.beadStyle)
    }

    @Test
    fun submitStartsSavingOnlyWhenTitleIsPresent() {
        assertTrue(HabitCreateReducer.reduce(ready, HabitCreateIntent.Submit).isSaving)
        val blank = ready.copy(title = "   ")
        assertFalse(HabitCreateReducer.reduce(blank, HabitCreateIntent.Submit).isSaving)
    }

    @Test
    fun startDateDefaultsToTodayOnce() {
        val today = LocalDate.of(2026, 12, 1)
        val started = HabitCreateReducer.startedOn(HabitCreateState(), today)
        assertEquals(today, started.startDate)
        assertEquals(today, HabitCreateReducer.startedOn(started, today.plusDays(1)).startDate)
    }
}
