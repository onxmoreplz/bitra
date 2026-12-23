package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** 구독해서 여러 습관을 만든 뒤 구독이 끝났을 때 (2026-12-23). */
class LockedHabitsTest {

    private val policy = HabitLimitPolicy()
    private val me = Account.SignedIn("me")
    private val pro = Entitlements(setOf(Feature.UNLIMITED_HABITS))
    private val five = (1..5).map { habit("h$it", day = it) }

    @Test
    fun onlyTheFirstHabitStaysOpenAfterTheSubscriptionEnds() {
        assertEquals(setOf("h2", "h3", "h4", "h5"), policy.lockedHabits(five.shuffled(), me, Entitlements.NONE))
    }

    @Test
    fun subscribingAgainOpensEverything() {
        assertEquals(emptySet<String>(), policy.lockedHabits(five, me, pro))
    }

    @Test
    fun deletingTheOpenHabitOpensTheNextOne() {
        val deleted = five.map { if (it.id == "h1") it.copy(deletedAt = Instant.EPOCH) else it }
        assertEquals(setOf("h3", "h4", "h5"), policy.lockedHabits(deleted, me, Entitlements.NONE))
    }

    @Test
    fun jarsSomeoneElseMadeAreCountedSeparately() {
        val mine = habit("mine", day = 1).copy(sharedJarId = "mine", sharedOwnerUid = "me")
        val firstJoined = habit("joined1", day = 2).copy(sharedJarId = "joined1", sharedOwnerUid = "mina")
        val secondJoined = habit("joined2", day = 3).copy(sharedJarId = "joined2", sharedOwnerUid = "jun")
        val personal = habit("personal", day = 4)
        assertEquals(
            setOf("personal", "joined2"),
            policy.lockedHabits(listOf(mine, firstJoined, secondJoined, personal), me, Entitlements.NONE),
        )
    }

    @Test
    fun guestsAreNeverLocked() {
        assertEquals(emptySet<String>(), policy.lockedHabits(five, Account.Guest, Entitlements.NONE))
    }

    private fun habit(id: String, day: Int): Habit {
        val created = Instant.parse("2026-12-0${day}T00:00:00Z")
        return Habit(
            id = id,
            title = id,
            subtitle = null,
            startDate = LocalDate.of(2026, 12, day),
            beadStyle = BeadStyle.WOOD,
            createdAt = created,
            updatedAt = created,
        )
    }
}
