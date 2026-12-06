package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderRuleTest {

    private val on = ReminderSettings(enabled = true)

    // 2026-12-06 은 일요일
    private val sunday = LocalDate.of(2026, 12, 6)

    @Test
    fun remindsOnlyWhenNoBeadWasAddedToday() {
        assertTrue(ReminderRule.shouldRemind(habit(), on, todayBeads = 0, today = sunday))
        assertFalse(ReminderRule.shouldRemind(habit(), on, todayBeads = 1, today = sunday))
    }

    @Test
    fun skipsOffDaysDeletedHabitsAndTurnedOffReminders() {
        val weekdays = on.copy(days = DayOfWeek.entries.toSet() - DayOfWeek.SATURDAY - DayOfWeek.SUNDAY)
        assertFalse(ReminderRule.shouldRemind(habit(), weekdays, 0, sunday))
        assertFalse(ReminderRule.shouldRemind(habit().copy(deletedAt = Instant.EPOCH), on, 0, sunday))
        assertFalse(ReminderRule.shouldRemind(null, on, 0, sunday))
        assertFalse(ReminderRule.shouldRemind(habit(), on.copy(enabled = false), 0, sunday))
    }

    @Test
    fun nextReminderIsLaterTodayOrTheNextChosenDay() {
        val seoul = ZoneId.of("Asia/Seoul")
        val morning = ZonedDateTime.of(sunday, LocalTime.of(9, 0), seoul)
        assertEquals(ZonedDateTime.of(sunday, LocalTime.of(20, 0), seoul), on.nextAfter(morning))

        val night = ZonedDateTime.of(sunday, LocalTime.of(21, 0), seoul)
        assertEquals(ZonedDateTime.of(sunday.plusDays(1), LocalTime.of(20, 0), seoul), on.nextAfter(night))

        val sundaysOnly = on.copy(days = setOf(DayOfWeek.SUNDAY))
        assertEquals(ZonedDateTime.of(sunday.plusDays(7), LocalTime.of(20, 0), seoul), sundaysOnly.nextAfter(night))
    }

    @Test
    fun noNextReminderWhenOffOrNoDays() {
        val now = ZonedDateTime.of(sunday, LocalTime.NOON, ZoneId.of("UTC"))
        assertNull(on.copy(enabled = false).nextAfter(now))
        assertNull(on.copy(days = emptySet()).nextAfter(now))
    }

    private fun habit() = Habit(
        id = "h",
        title = "Read",
        subtitle = null,
        startDate = sunday,
        beadStyle = BeadStyle.WOOD,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )
}
