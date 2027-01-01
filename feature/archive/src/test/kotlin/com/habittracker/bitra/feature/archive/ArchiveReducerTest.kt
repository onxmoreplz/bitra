package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.JarSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ArchiveReducerTest {

    private val t0 = Instant.parse("2026-12-01T00:00:00Z")

    // 14알 병이라 짧은 목록으로 병 하나를 채울 수 있다
    private fun habit(id: String, sealedAtBeads: Int? = null, style: BeadStyle = BeadStyle.WHITE) = Habit(
        id = id,
        title = "습관 $id",
        subtitle = null,
        startDate = LocalDate.of(2026, 12, 1),
        beadStyle = style,
        createdAt = t0,
        updatedAt = t0,
        jarSize = JarSize.TINY,
        sealedAtBeads = sealedAtBeads,
    )

    private fun drops(habitId: String, count: Int, from: Instant = t0): List<BeadDrop> =
        List(count) { BeadDrop(id = "$habitId-$it", habitId = habitId, droppedAt = from.plusSeconds(it.toLong())) }

    private fun reduce(habits: List<Habit>, drops: Map<String, List<BeadDrop>>) =
        ArchiveReducer.reduce(habits.map { HabitBeads(it, drops[it.id].orEmpty()) }, ZoneOffset.UTC)

    @Test
    fun noHabitsIsAnEmptyLoadedCabinet() {
        val state = reduce(emptyList(), emptyMap())
        assertFalse(state.isLoading)
        assertEquals(0, state.jars.size)
    }

    @Test
    fun aFullJarIsNotInTheCabinetUntilItIsSealed() {
        val waiting = reduce(listOf(habit("a")), mapOf("a" to drops("a", 14)))
        assertEquals(0, waiting.jars.size)

        val sealed = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to drops("a", 14)))
        assertEquals(1, sealed.jars.size)
    }

    @Test
    fun aJarStillFillingIsNotInTheCabinet() {
        // 14알 병에 20알: 첫 병은 봉인해 선반에 있고 둘째 병은 채우는 중이다
        val state = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to drops("a", 20)))
        assertEquals(listOf(1), state.jars.map { it.number })
    }

    @Test
    fun eachSealedJarKeepsItsPeriodAndNotes() {
        val first = drops("a", 14).mapIndexed { index, drop -> if (index % 7 == 0) drop.copy(note = "메모") else drop }
        val second = drops("a", 14, from = t0.plusSeconds(1_000)).map { it.copy(id = "b-${it.id}") }
        val state = reduce(listOf(habit("a", sealedAtBeads = 28)), mapOf("a" to first + second))

        val jars = state.jars.sortedBy { it.number }
        assertEquals(listOf(1, 2), jars.map { it.number })
        assertEquals(t0, jars[0].firstAt)
        assertEquals(t0.plusSeconds(13), jars[0].lastAt)
        // 메모 없는 구슬도 순서에는 센다
        assertEquals(listOf(1, 8), jars[0].notes.map { it.ordinal })
        assertEquals(emptyList<JarNote>(), jars[1].notes)
        assertEquals(2, state.noteCount)
    }

    @Test
    fun revertedBeadsDoNotCount() {
        val all = drops("a", 14)
        val reverted = all.mapIndexed { index, drop -> if (index == 0) drop.copy(deletedAt = t0) else drop }
        val state = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to reverted))
        assertEquals(0, state.jars.size)
    }

    @Test
    fun theNewestJarComesFirst() {
        val habits = listOf(habit("a", sealedAtBeads = 14), habit("b", sealedAtBeads = 14))
        val byHabit = mapOf(
            "a" to drops("a", 14, from = t0.plusSeconds(5_000)),
            "b" to drops("b", 14, from = t0),
        )
        val state = reduce(habits, byHabit)
        assertEquals(listOf("a", "b"), state.jars.map { it.habitId })
    }

    @Test
    fun jarsFromOtherHabitsAreKeptApart() {
        val habits = listOf(habit("a", sealedAtBeads = 14, style = BeadStyle.WOOD), habit("b"))
        val state = reduce(habits, mapOf("a" to drops("a", 14), "b" to drops("b", 14)))
        // b 는 가득 찼지만 봉인 전이라 보관함에 없다
        assertEquals(listOf("a"), state.jars.map { it.habitId })
        assertEquals(BeadStyle.WOOD, state.jars.first().beadStyle)
    }

    @Test
    fun notesKeepTheColorOfTheirBead() {
        val noted = drops("a", 14).map { it.copy(note = "메모") }
        val alternating = habit("a", sealedAtBeads = 14, style = BeadStyle.ALTERNATING)
        val colors = reduce(listOf(alternating), mapOf("a" to noted)).jars.single().notes.map { it.color }
        assertEquals(listOf(BeadColor.WOOD, BeadColor.WHITE), colors.take(2))
    }

    @Test
    fun aSharedJarIsPaintedByWhoDroppedEachBead() {
        val shared = habit("a", sealedAtBeads = 14).copy(sharedJarId = "a")
        val beads = drops("a", 14).mapIndexed { index, drop ->
            drop.copy(ownerUid = if (index < 7) "me" else "you", note = "메모")
        }
        val members = listOf(
            JarMember(jarId = "a", uid = "me", displayName = "나", color = BeadColor.WOOD, joinedAt = t0),
            JarMember(jarId = "a", uid = "you", displayName = "너", color = BeadColor.WHITE, joinedAt = t0),
        )
        val jar = ArchiveReducer.reduce(listOf(HabitBeads(shared, beads, members)), ZoneOffset.UTC).jars.single()
        val expected = List(7) { BeadColor.WOOD } + List(7) { BeadColor.WHITE }
        assertEquals(expected, jar.beadColors)
        assertEquals(expected, jar.notes.map { it.color })
    }

    @Test
    fun openingAJarShowsItUntilItIsClosed() {
        val state = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to drops("a", 14)))
        val key = state.jars.single().key
        val opened = ArchiveReducer.reduce(state, ArchiveIntent.OpenJar(key))
        assertEquals(state.jars.single(), opened.openJar)
        assertEquals(null, ArchiveReducer.reduce(opened, ArchiveIntent.CloseJar).openJar)
    }

    @Test
    fun aJarThatIsNotThereDoesNotOpen() {
        val state = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to drops("a", 14)))
        assertEquals(null, ArchiveReducer.reduce(state, ArchiveIntent.OpenJar("b#1")).openKey)
    }

    private fun jarsEndingAt(vararg days: String) = reduce(
        days.indices.map { habit("h$it", sealedAtBeads = 14) },
        days.withIndex().associate { (i, day) -> "h$i" to drops("h$i", 14, from = Instant.parse("${day}T00:00:00Z")) },
    ).jars

    @Test
    fun everyShelfHoldsFourJars() {
        val jars = jarsEndingAt("2026-12-05", "2026-12-04", "2026-12-03", "2026-12-02", "2026-12-01")
        val lines = ArchiveReducer.lines(jars, columns = 4, zone = ZoneOffset.UTC)
        assertEquals(listOf(4, 1), lines.map { it.jars.size })
        assertEquals(jars, lines.flatMap { it.jars }.map { it.jar })
        assertTrue(lines.flatMap { it.jars }.all { it.year == null })
    }

    @Test
    fun theCaseKeepsTwoShelvesEvenWhenEmpty() {
        assertEquals(listOf(0, 0), ArchiveReducer.lines(emptyList(), 4, ZoneOffset.UTC).map { it.jars.size })
        val one = ArchiveReducer.lines(jarsEndingAt("2026-12-04"), 4, ZoneOffset.UTC)
        assertEquals(listOf(1, 0), one.map { it.jars.size })
    }

    @Test
    fun theFirstJarOfEachYearCarriesTheYear() {
        val jars = jarsEndingAt("2027-02-01", "2026-12-02", "2026-12-01")
        val lines = ArchiveReducer.lines(jars, columns = 4, zone = ZoneOffset.UTC)
        assertEquals(listOf(2027, 2026, null), lines.flatMap { it.jars }.map { it.year })
    }

    @Test
    fun choosingAHabitShowsOnlyItsJars() {
        val habits = listOf(habit("a", sealedAtBeads = 28), habit("b", sealedAtBeads = 14))
        val state = reduce(habits, mapOf("a" to drops("a", 28), "b" to drops("b", 14)))
        val chosen = ArchiveReducer.reduce(state, ArchiveIntent.ShowHabit("a"))
        assertEquals(listOf("a", "a"), chosen.shownJars.map { it.habitId })
        assertEquals(3, ArchiveReducer.reduce(chosen, ArchiveIntent.ShowHabit(null)).shownJars.size)
    }

    @Test
    fun aChosenHabitWithoutJarsFallsBackToAll() {
        val state = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to drops("a", 14)))
        assertEquals(1, state.copy(shownHabitId = "gone").shownJars.size)
    }

    @Test
    fun theCabinetBelowShowsOneJarPerHabit() {
        val state = reduce(
            listOf(habit("a", sealedAtBeads = 28, style = BeadStyle.WOOD), habit("b", sealedAtBeads = 14)),
            mapOf("a" to drops("a", 28), "b" to drops("b", 14)),
        )
        assertEquals(setOf(BeadStyle.WOOD, BeadStyle.WHITE), state.cabinetJars.toSet())
        assertEquals(2, state.cabinetJars.size)
    }

    @Test
    fun habitsAreOfferedOnlyWhenThereAreManyJars() {
        val few = reduce(
            listOf(habit("a", sealedAtBeads = 14), habit("b", sealedAtBeads = 14)),
            mapOf("a" to drops("a", 14), "b" to drops("b", 14)),
        )
        assertFalse(few.canChooseHabit)
        val many = reduce(
            listOf(habit("a", sealedAtBeads = 14 * 9), habit("b", sealedAtBeads = 14)),
            mapOf("a" to drops("a", 14 * 9), "b" to drops("b", 14)),
        )
        assertTrue(many.canChooseHabit)
        val oneHabit = reduce(listOf(habit("a", sealedAtBeads = 14 * 10)), mapOf("a" to drops("a", 14 * 10)))
        assertFalse(oneHabit.canChooseHabit)
    }
}
