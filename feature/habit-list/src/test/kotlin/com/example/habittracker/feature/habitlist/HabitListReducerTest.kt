package com.example.habittracker.feature.habitlist

import com.example.habittracker.core.model.BeadStyle
import com.example.habittracker.core.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class HabitListReducerTest {

    private val t0 = Instant.parse("2026-12-01T00:00:00Z")
    private fun habit(id: String) = Habit(id, "습관 $id", null, LocalDate.of(2026, 12, 1), BeadStyle.WHITE, t0, t0)

    @Test
    fun dataArrivalEndsLoadingAndMapsProgress() {
        val state = HabitListReducer.reduce(HabitListState(), listOf(habit("a"), habit("b")), mapOf("a" to 134))
        assertFalse(state.isLoading)
        assertEquals(listOf(34, 0), state.habits.map { it.beadsInCurrentJar })
        assertEquals(listOf(1, 0), state.habits.map { it.completedJars })
    }

    @Test
    fun noHabitsIsAnEmptyLoadedList() {
        val state = HabitListReducer.reduce(HabitListState(), emptyList(), emptyMap())
        assertFalse(state.isLoading)
        assertEquals(emptyList<HabitCardUi>(), state.habits)
    }
}
