package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.model.Habit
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

    @Test
    fun todayCountsMarkWhichJarsGotABeadToday() {
        val state = HabitListReducer.reduce(
            HabitListState(),
            listOf(habit("a"), habit("b"), habit("c")),
            mapOf("a" to 10, "b" to 3),
            todayCounts = mapOf("a" to 2),
        )
        assertEquals(listOf(2, 0, 0), state.habits.map { it.todayBeads })
        assertEquals(1, state.habitsDoneToday)
        assertEquals("b", state.nextHabitToFill?.id)
    }

    @Test
    fun smallJarProgressUsesThirtyBeadsPerJar() {
        val small = habit("s").copy(jarSize = JarSize.SMALL)
        val state = HabitListReducer.reduce(HabitListState(), listOf(small), mapOf("s" to 42))
        assertEquals(listOf(12), state.habits.map { it.beadsInCurrentJar })
        assertEquals(listOf(1), state.habits.map { it.completedJars })
        assertEquals(listOf(30), state.habits.map { it.jarCapacity })
    }
}
