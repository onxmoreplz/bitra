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
            mapOf("on" to entry("2026-12-06T20:00:00Z")),
            ReminderPlan.next(habits, reminders, now),
        )
    }

    @Test
    fun aReminderThatIsLateButNotYetFiredIsKeptAndFiresNow() {
        val late = ZonedDateTime.of(LocalDate.of(2026, 12, 6), LocalTime.of(20, 7), ZoneOffset.UTC)
        val target = Instant.parse("2026-12-06T20:00:00Z")
        val plan = ReminderPlan.next(listOf(habit("a")), on("a"), late, pending = mapOf("a" to target))
        assertEquals(mapOf("a" to ReminderPlan.Entry(target, late.toInstant())), plan)
    }

    @Test
    fun withoutAPendingRecordTheNextDayIsPlanned() {
        val late = ZonedDateTime.of(LocalDate.of(2026, 12, 6), LocalTime.of(20, 7), ZoneOffset.UTC)
        assertEquals(
            mapOf("a" to entry("2026-12-07T20:00:00Z")),
            ReminderPlan.next(listOf(habit("a")), on("a"), late),
        )
    }

    @Test
    fun aReminderMoreThanTwoHoursLateIsGivenUp() {
        val late = ZonedDateTime.of(LocalDate.of(2026, 12, 6), LocalTime.of(22, 1), ZoneOffset.UTC)
        val pending = mapOf("a" to Instant.parse("2026-12-06T20:00:00Z"))
        assertEquals(
            mapOf("a" to entry("2026-12-07T20:00:00Z")),
            ReminderPlan.next(listOf(habit("a")), on("a"), late, pending),
        )
    }

    @Test
    fun changingTheTimeDropsTheLateReminder() {
        val late = ZonedDateTime.of(LocalDate.of(2026, 12, 6), LocalTime.of(20, 7), ZoneOffset.UTC)
        val moved = mapOf("a" to ReminderSettings(enabled = true, time = LocalTime.of(7, 0)))
        val pending = mapOf("a" to Instant.parse("2026-12-06T20:00:00Z"))
        assertEquals(
            mapOf("a" to entry("2026-12-07T07:00:00Z")),
            ReminderPlan.next(listOf(habit("a")), moved, late, pending),
        )
    }

    private fun on(id: String) = mapOf(id to ReminderSettings(enabled = true))

    private fun entry(at: String) = Instant.parse(at).let { ReminderPlan.Entry(it, it) }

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
