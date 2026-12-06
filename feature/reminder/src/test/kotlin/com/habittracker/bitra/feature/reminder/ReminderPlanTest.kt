package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReminderPlanTest {

    private val now = ZonedDateTime.of(LocalDate.of(2026, 12, 6), LocalTime.of(9, 0), ZoneOffset.UTC)

    @Test
    fun onlyActiveHabitsWithRemindersOnAreScheduled() {
        val habits = listOf(habit("on"), habit("off"), habit("none"), habit("deleted", deleted = true))
        val reminders = mapOf(
            "on" to ReminderSettings(enabled = true),
            "off" to ReminderSettings(enabled = false),
            "deleted" to ReminderSettings(enabled = true),
        )
        assertEquals(
            mapOf("on" to Instant.parse("2026-12-06T20:00:00Z")),
            ReminderPlan.next(habits, reminders, now),
        )
    }

    private fun habit(id: String, deleted: Boolean = false) = Habit(
        id = id,
        title = id,
        subtitle = null,
        startDate = LocalDate.of(2026, 12, 1),
        beadStyle = BeadStyle.WOOD,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
        deletedAt = if (deleted) Instant.EPOCH else null,
    )
}
