package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertNull

class HabitListReducerTest {

    private val t0 = Instant.parse("2026-12-01T00:00:00Z")
    private fun habit(id: String) = Habit(id, "습관 $id", null, LocalDate.of(2026, 12, 1), BeadStyle.WHITE, t0, t0)

    @Test
    fun lockedHabitsStayOnTheShelfButAreNotCountedForToday() {
        val both = listOf(habit("a"), habit("b"))
        val locked = HabitListState(lockedIds = setOf("b"))
        val state = HabitListReducer.reduce(locked, both, mapOf("a" to 3), mapOf("a" to 1))
        assertEquals(2, state.habits.size)
        assertEquals(1, state.habitsToDoToday)
        assertEquals(1, state.habitsDoneToday)
    }

    @Test
    fun eventBeadsInFinishedJarsDoNotShowInTheCurrentOne() {
        val state = HabitListReducer.reduce(HabitListState(), listOf(habit("a")), mapOf("a" to 103))
        val shown = HabitListReducer.withEventBeads(
            state,
            mapOf("a" to mapOf(1 to EventBead.CAT, 5 to EventBead.PUPPY)),
        )
        assertEquals(mapOf(1 to EventBead.CAT), shown.habits.single().eventBeads)
    }

    @Test
    fun theEventBeadStaysOnTheShelfForTheDayAndRemembersBeingEarned() {
        val christmas = LocalDate.of(2027, 12, 25)
        assertEquals(
            EventBead.ORNAMENT,
            HabitListReducer.withEarnedDays(HabitListState(), emptySet(), christmas).todayEvent,
        )
        val received = HabitListReducer.withEarnedDays(HabitListState(), setOf(christmas), christmas)
        assertEquals(EventBead.ORNAMENT, received.todayEvent)
        assertEquals(true, received.todayEventEarned)
        val days = setOf(christmas.minusDays(1), christmas)
        val earned = HabitListReducer.withEarnedDays(HabitListState(), days, christmas)
        assertEquals(listOf(EventBead.ORNAMENT, EventBead.SANTA), earned.cabinet.beads)
        assertNull(HabitListReducer.withEarnedDays(HabitListState(), emptySet(), christmas.plusDays(1)).todayEvent)
    }

    @Test
    fun dataArrivalEndsLoadingAndMapsProgress() {
        val state = HabitListReducer.reduce(HabitListState(), listOf(habit("a"), habit("b")), mapOf("a" to 134))
        assertFalse(state.isLoading)
        assertEquals(listOf(34, 0), state.habits.map { it.beadsInCurrentJar })
        assertEquals(listOf(1, 0), state.habits.map { it.completedJars })
    }

    @Test
    fun aFullJarAwaitingTheSealIsNotInTheCabinetYet() {
        // 100알이 딱 찼다: 봉인하기 전에는 선반(보관함)에 없고, 봉인하면(sealedAtBeads) 올라간다
        val waiting = HabitListReducer.reduce(HabitListState(), listOf(habit("a")), mapOf("a" to 100))
        assertEquals(listOf(1), waiting.habits.map { it.completedJars })
        assertEquals(listOf(0), waiting.habits.map { it.sealedJars })
        assertEquals(0, waiting.sealedJarCount)
        assertEquals(emptyList<BeadStyle>(), waiting.archiveJarStyles)

        val sealedHabit = habit("a").copy(sealedAtBeads = 100)
        val sealed = HabitListReducer.reduce(HabitListState(), listOf(sealedHabit), mapOf("a" to 100))
        assertEquals(listOf(1), sealed.habits.map { it.sealedJars })
        assertEquals(1, sealed.sealedJarCount)
        assertEquals(listOf(BeadStyle.WHITE), sealed.archiveJarStyles)
    }

    @Test
    fun earlierJarsAreSealedWhileTheNextOneIsStillFilling() {
        // 134알: 첫 병은 봉인해 선반에 있고 둘째 병은 채우는 중이다
        val state = HabitListReducer.reduce(HabitListState(), listOf(habit("a")), mapOf("a" to 134))
        assertEquals(listOf(1), state.habits.map { it.sealedJars })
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
