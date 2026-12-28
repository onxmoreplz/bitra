package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class GuestHabitOverflowTest {

    @Test
    fun guestHabitIsNotMovedIntoAnAccountThatIsAlreadyFull() {
        val guest = habit("guest", "2026-12-16T01:00:00Z")
        val dropped = GuestHabitOverflow.overflow(listOf(guest), setOf("old"), serverOwnedCount = 1, limit = 1)
        assertEquals(listOf("guest"), dropped)
    }

    @Test
    fun guestHabitMovesIntoAnEmptyAccount() {
        val guest = habit("guest", "2026-12-16T01:00:00Z")
        assertEquals(emptyList<String>(), GuestHabitOverflow.overflow(listOf(guest), emptySet(), 0, limit = 1))
    }

    @Test
    fun habitsAlreadyOnTheServerAreNeverDropped() {
        // 예전 한도(2개)나 구독 때 만든 습관은 서버에 있으니 한도를 넘어도 그대로 둔다
        val a = habit("a", "2026-12-01T00:00:00Z")
        val b = habit("b", "2026-12-02T00:00:00Z")
        assertEquals(emptyList<String>(), GuestHabitOverflow.overflow(listOf(a, b), setOf("a", "b"), 2, limit = 1))
    }

    @Test
    fun oldestDeviceHabitsFillTheRemainingRoom() {
        val newer = habit("newer", "2026-12-16T02:00:00Z")
        val older = habit("older", "2026-12-16T01:00:00Z")
        assertEquals(listOf("newer"), GuestHabitOverflow.overflow(listOf(newer, older), emptySet(), 0, limit = 1))
    }

    @Test
    fun deletedAndSharedHabitsAreNotCounted() {
        val deleted = habit("deleted", "2026-12-16T01:00:00Z").copy(deletedAt = Instant.parse("2026-12-16T03:00:00Z"))
        val shared = habit("shared", "2026-12-16T01:00:00Z").copy(sharedJarId = "jar")
        val over = GuestHabitOverflow.overflow(listOf(deleted, shared), emptySet(), 1, limit = 1)
        assertEquals(emptyList<String>(), over)
    }

    @Test
    fun noLimitKeepsEverything() {
        val guest = habit("guest", "2026-12-16T01:00:00Z")
        assertEquals(emptyList<String>(), GuestHabitOverflow.overflow(listOf(guest), setOf("old"), 5, limit = null))
    }

    private fun habit(id: String, createdAt: String): Habit {
        val at = Instant.parse(createdAt)
        return Habit(
            id = id,
            title = id,
            subtitle = null,
            startDate = LocalDate.of(2026, 12, 16),
            beadStyle = BeadStyle.WOOD,
            createdAt = at,
            updatedAt = at,
        )
    }
}
