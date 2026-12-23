package com.habittracker.bitra.feature.widget

import com.habittracker.bitra.core.domain.DropBlock
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.JarSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class WidgetUiStateTest {

    private val today = LocalDate.of(2026, 12, 6)
    private val zone = ZoneOffset.UTC

    @Test
    fun missingOrDeletedHabitShowsNoHabit() {
        assertEquals(WidgetUiState.NoHabit, WidgetUiState.of(null, emptyList(), today, zone, null))
        val deleted = habit().copy(deletedAt = Instant.parse("2026-12-06T00:00:00Z"))
        assertEquals(WidgetUiState.NoHabit, WidgetUiState.of(deleted, emptyList(), today, zone, null))
    }

    @Test
    fun countsTheCurrentJarAndToday() {
        val drops = (1..37).map { drop("b$it", day = if (it > 35) 6 else 1) }
        val state = WidgetUiState.of(habit(), drops, today, zone, null) as WidgetUiState.Jar
        assertEquals(37, state.beadsInJar)
        assertEquals(2, state.todayBeads)
        assertEquals(null, state.block)
    }

    @Test
    fun dailyLimitAndFullJarBlockDropping() {
        val limited = habit().copy(dailyLimit = 1)
        val oneToday = listOf(drop("a", day = 6))
        assertEquals(
            DropBlock.DAILY_LIMIT,
            (WidgetUiState.of(limited, oneToday, today, zone, null) as WidgetUiState.Jar).block,
        )
        val small = habit().copy(jarSize = JarSize.SMALL)
        val full = (1..30).map { drop("b$it", day = 1) }
        val state = WidgetUiState.of(small, full, today, zone, null) as WidgetUiState.Jar
        assertEquals(DropBlock.JAR_FULL, state.block)
        assertEquals(30, state.beadsInJar)
    }

    @Test
    fun aJarSealedInTheAppContinuesAsANewEmptyJar() {
        val sealed = habit().copy(jarSize = JarSize.SMALL, sealedAtBeads = 30)
        val full = (1..30).map { drop("b$it", day = 1) }
        val state = WidgetUiState.of(sealed, full, today, zone, null) as WidgetUiState.Jar
        assertEquals(null, state.block)
        assertEquals(0, state.beadsInJar)
    }

    @Test
    fun aLockedHabitStillShowsItsJarButCannotTakeABead() {
        val jar = WidgetUiState.of(habit(), listOf(drop("b", day = 5)), today, zone, null)
        val locked = WidgetUiState.withLock(jar, locked = true) as WidgetUiState.Jar
        assertEquals(DropBlock.LOCKED, locked.block)
        assertEquals(1, locked.beadsInJar)
        assertEquals(jar, WidgetUiState.withLock(jar, locked = false))
    }

    @Test
    fun undoIsOfferedOnlyWhileTheWidgetsBeadIsStillTheLastOne() {
        val mine = drop("mine", day = 6, hour = 9)
        val later = drop("later", day = 6, hour = 10)
        assertTrue((WidgetUiState.of(habit(), listOf(mine), today, zone, "mine") as WidgetUiState.Jar).justAdded)
        assertFalse(
            (WidgetUiState.of(habit(), listOf(mine, later), today, zone, "mine") as WidgetUiState.Jar).justAdded,
        )
        // 어제 담은 구슬은 되돌리기를 보여주지 않는다
        val yesterday = drop("old", day = 5)
        assertFalse((WidgetUiState.of(habit(), listOf(yesterday), today, zone, "old") as WidgetUiState.Jar).justAdded)
    }

    @Test
    fun sharedJarCarriesBothColorsButAPersonalJarDoesNot() {
        val t0 = Instant.parse("2026-12-01T00:00:00Z")
        val members = listOf(
            JarMember("h", "me", "Me", BeadColor.WOOD, t0),
            JarMember("h", "mina", "Mina", BeadColor.WHITE, t0),
        )
        val drops = listOf(
            drop("1", day = 2).copy(ownerUid = "me"),
            drop("2", day = 3).copy(ownerUid = "mina"),
        )
        val sharedHabit = habit().copy(sharedJarId = "h")
        val shared = WidgetUiState.of(sharedHabit, drops, today, zone, null)
        val colored = WidgetUiState.withSharedColors(shared, sharedHabit, drops, members) as WidgetUiState.Jar
        assertEquals(0.5f, colored.woodShare!!, 1e-6f)
        val personal = WidgetUiState.of(habit(), drops, today, zone, null)
        assertNull((WidgetUiState.withSharedColors(personal, habit(), drops, members) as WidgetUiState.Jar).woodShare)
    }

    private fun habit() = Habit(
        id = "h",
        title = "Read 10 pages",
        subtitle = null,
        startDate = LocalDate.of(2026, 12, 1),
        beadStyle = BeadStyle.WOOD,
        createdAt = Instant.parse("2026-12-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-12-01T00:00:00Z"),
    )

    private fun drop(id: String, day: Int, hour: Int = 8) =
        BeadDrop(id = id, habitId = "h", droppedAt = Instant.parse("2026-12-%02dT%02d:00:00Z".format(day, hour)))
}
