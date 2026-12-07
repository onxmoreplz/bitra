package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadDrop
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class BeadActionsTest {

    private val t0 = Instant.parse("2026-12-01T00:00:00Z")

    @Test
    fun undoMarksOnlyTheLatestActiveDropOfTheHabit() {
        val drops = listOf(
            BeadDrop("a", "h", t0),
            BeadDrop("b", "h", t0.plusSeconds(10)),
            BeadDrop("c", "other", t0.plusSeconds(20)),
        )
        val now = t0.plusSeconds(30)
        val undone = BeadActions.undoLast(drops, "h", now)
        assertEquals("b", undone?.id)
        assertEquals(now, undone?.deletedAt)
        assertEquals(now, undone?.updatedAt)
    }

    @Test
    fun undoSkipsAlreadyUndoneDrops() {
        val drops = listOf(
            BeadDrop("a", "h", t0),
            BeadDrop("b", "h", t0.plusSeconds(10), deletedAt = t0.plusSeconds(11)),
        )
        assertEquals("a", BeadActions.undoLast(drops, "h", t0.plusSeconds(30))?.id)
    }

    @Test
    fun undoWithNothingToUndoReturnsNull() {
        assertEquals(null, BeadActions.undoLast(emptyList(), "h", t0))
    }

    @Test
    fun manyDropsInOneDayAreAllowed() {
        val drops = (0 until 10).map { BeadActions.drop("h", "id$it", t0.plusSeconds(it.toLong())) }
        assertEquals(10, drops.count { it.isActive })
    }

    @Test
    fun inASharedJarOnlyYourOwnLastBeadIsUndone() {
        val drops = listOf(
            BeadDrop("mine", "h", t0, ownerUid = "me"),
            BeadDrop("theirs", "h", t0.plusSeconds(10), ownerUid = "mina"),
        )
        assertEquals("mine", BeadActions.undoLast(drops, "h", t0.plusSeconds(20), ownerUid = "me")?.id)
        assertEquals(null, BeadActions.undoLast(drops.drop(1), "h", t0, ownerUid = "me"))
    }

    @Test
    fun aSharedDropRemembersWhoAddedIt() {
        assertEquals("me", BeadActions.drop("h", "b1", t0, ownerUid = "me").ownerUid)
        assertEquals(null, BeadActions.drop("h", "b1", t0).ownerUid)
    }
}
