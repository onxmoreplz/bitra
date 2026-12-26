package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        ArchiveReducer.reduce(habits, drops, ZoneOffset.UTC)

    @Test
    fun noHabitsIsAnEmptyLoadedCabinet() {
        val state = reduce(emptyList(), emptyMap())
        assertFalse(state.isLoading)
        assertEquals(0, state.jarCount)
    }

    @Test
    fun aFullJarIsNotInTheCabinetUntilItIsSealed() {
        val waiting = reduce(listOf(habit("a")), mapOf("a" to drops("a", 14)))
        assertEquals(0, waiting.jarCount)

        val sealed = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to drops("a", 14)))
        assertEquals(1, sealed.jarCount)
    }

    @Test
    fun aJarStillFillingIsNotInTheCabinet() {
        // 14알 병에 20알: 첫 병은 봉인해 선반에 있고 둘째 병은 채우는 중이다
        val state = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to drops("a", 20)))
        assertEquals(listOf(1), state.shelves.flatMap { it.jars }.map { it.number })
    }

    @Test
    fun eachSealedJarKeepsItsPeriodAndNoteCount() {
        val first = drops("a", 14).mapIndexed { index, drop -> if (index % 7 == 0) drop.copy(note = "메모") else drop }
        val second = drops("a", 14, from = t0.plusSeconds(1_000)).map { it.copy(id = "b-${it.id}") }
        val state = reduce(listOf(habit("a", sealedAtBeads = 28)), mapOf("a" to first + second))

        val jars = state.shelves.flatMap { it.jars }.sortedBy { it.number }
        assertEquals(listOf(1, 2), jars.map { it.number })
        assertEquals(t0, jars[0].firstAt)
        assertEquals(t0.plusSeconds(13), jars[0].lastAt)
        assertEquals(2, jars[0].noteCount)
        assertEquals(0, jars[1].noteCount)
        assertEquals(2, state.noteCount)
    }

    @Test
    fun revertedBeadsDoNotCount() {
        val all = drops("a", 14)
        val reverted = all.mapIndexed { index, drop -> if (index == 0) drop.copy(deletedAt = t0) else drop }
        val state = reduce(listOf(habit("a", sealedAtBeads = 14)), mapOf("a" to reverted))
        assertEquals(0, state.jarCount)
    }

    @Test
    fun theNewestJarComesFirstAndShelvesHoldThreeEach() {
        val habits = listOf(habit("a", sealedAtBeads = 14), habit("b", sealedAtBeads = 14))
        val byHabit = mapOf(
            "a" to drops("a", 14, from = t0.plusSeconds(5_000)),
            "b" to drops("b", 14, from = t0),
        )
        val state = reduce(habits, byHabit)
        assertEquals(listOf("a", "b"), state.shelves.flatMap { it.jars }.map { it.habitId })

        val many = (1..4).map { habit("h$it", sealedAtBeads = 14) }
        val manyDrops = many.associate { it.id to drops(it.id, 14) }
        assertEquals(listOf(3, 1), reduce(many, manyDrops).shelves.map { it.jars.size })
    }

    @Test
    fun jarsFromOtherHabitsAreKeptApart() {
        val habits = listOf(habit("a", sealedAtBeads = 14, style = BeadStyle.WOOD), habit("b"))
        val state = reduce(habits, mapOf("a" to drops("a", 14), "b" to drops("b", 14)))
        // b 는 가득 찼지만 봉인 전이라 보관함에 없다
        assertEquals(listOf("a"), state.shelves.flatMap { it.jars }.map { it.habitId })
        assertEquals(BeadStyle.WOOD, state.shelves.first().jars.first().beadStyle)
    }
}
