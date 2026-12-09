package com.habittracker.bitra.core.database.model

import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class EntityMappersTest {

    private val t0 = Instant.parse("2026-12-01T10:15:30.123Z")

    @Test
    fun habitRoundTrips() {
        val habit = Habit(
            id = "h1",
            title = "아침 스트레칭",
            subtitle = null,
            startDate = LocalDate.of(2026, 10, 20),
            beadStyle = BeadStyle.ALTERNATING,
            createdAt = t0,
            updatedAt = t0.plusSeconds(5),
            deletedAt = null,
            sealedAtBeads = 100,
            sharedJarId = "jar-1",
        )
        assertEquals(habit, habit.asEntity().asModel())
    }

    @Test
    fun anOldHabitWithoutADailyLimitIsReadAsTheFallback() {
        val habit = Habit(
            id = "h1", title = "옛 습관", subtitle = null, startDate = LocalDate.of(2026, 10, 20),
            beadStyle = BeadStyle.WOOD, createdAt = t0, updatedAt = t0,
        )
        val old = habit.asEntity().copy(dailyLimit = null)
        assertEquals(DailyLimits.FALLBACK, old.asModel().dailyLimit)
    }

    @Test
    fun beadDropRoundTripsWithPositionAndDeletion() {
        val drop = BeadDrop(
            id = "b1",
            habitId = "h1",
            droppedAt = t0,
            restingPosition = BeadPosition(0.01f, 0.05f, -0.02f),
            updatedAt = t0.plusSeconds(2),
            deletedAt = t0.plusSeconds(3),
            note = "비 오는 날 5km",
            ownerUid = "uid-mina",
            receivedAt = t0.plusSeconds(9),
        )
        assertEquals(drop, drop.asEntity().asModel())
    }

    @Test
    fun partialPositionIsTreatedAsNotSettled() {
        val entity = BeadDrop("b1", "h1", t0).asEntity().copy(restX = 0.1f)
        assertNull(entity.asModel().restingPosition)
    }

    @Test
    fun subMillisecondPrecisionIsDropped() {
        val precise = Instant.parse("2026-12-01T10:15:30.123456Z")
        val stored = BeadDrop("b1", "h1", precise).asEntity().asModel()
        assertEquals(Instant.parse("2026-12-01T10:15:30.123Z"), stored.droppedAt)
    }

    @Test
    fun jarMemberRoundTripsAndUnknownColorFallsBackToWhite() {
        val member = JarMember("j", "u", "Mina", BeadColor.WOOD, t0, leftAt = t0.plusSeconds(1), accountDeleted = true)
        assertEquals(member, member.asEntity().asModel())
        assertEquals(BeadColor.WHITE, member.asEntity().copy(color = "TEAL").asModel().color)
    }
}
