package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleReminderPlanTest {

    private val zone = ZoneId.of("Asia/Seoul")

    private fun at(text: String): ZonedDateTime = ZonedDateTime.of(LocalDateTime.parse(text), zone)

    private fun schedule(date: String, reminder: ScheduleReminder, yearly: Boolean = false) =
        Schedule(date, LocalDate.parse(date), null, "일정", Instant.EPOCH, yearly = yearly, reminder = reminder)

    @Test
    fun theDayBeforeReminderComesAtNineTheDayBefore() {
        val plan = listOf(schedule("2026-12-24", ScheduleReminder.DAY_BEFORE))
        assertEquals(at("2026-12-23T09:00").toInstant(), ScheduleReminderPlan.next(plan, at("2026-12-22T21:00")))
    }

    @Test
    fun aYearlyBirthdayIsRemindedAgainNextYear() {
        val plan = listOf(schedule("2026-01-01", ScheduleReminder.DAY_BEFORE, yearly = true))
        assertEquals(at("2026-12-31T09:00").toInstant(), ScheduleReminderPlan.next(plan, at("2026-12-22T10:00")))
        assertEquals(at("2027-12-31T09:00").toInstant(), ScheduleReminderPlan.next(plan, at("2026-12-31T09:00")))
    }

    @Test
    fun pastAndSilentSchedulesAreNotReminded() {
        val plan = listOf(
            schedule("2026-12-20", ScheduleReminder.SAME_DAY),
            schedule("2026-12-30", ScheduleReminder.NONE),
        )
        assertNull(ScheduleReminderPlan.next(plan, at("2026-12-22T10:00")))
    }

    @Test
    fun aLateReminderStillRingsTheSameDay() {
        val plan = listOf(schedule("2026-12-22", ScheduleReminder.SAME_DAY))
        val now = at("2026-12-22T11:00")
        assertEquals(now.toInstant(), ScheduleReminderPlan.next(plan, now, at("2026-12-22T09:00").toInstant()))
        // 9시가 지난 뒤 새로 적은 오늘 일정은 울리지 않는다
        assertNull(ScheduleReminderPlan.next(plan, now))
    }

    @Test
    fun aLongScheduleIsRemindedOnlyWhenItStarts() {
        val trip = listOf(schedule("2026-12-22", ScheduleReminder.SAME_DAY).copy(moreDays = 3))
        assertEquals(1, ScheduleReminderPlan.dueOn(trip, LocalDate.of(2026, 12, 22)).size)
        assertEquals(0, ScheduleReminderPlan.dueOn(trip, LocalDate.of(2026, 12, 23)).size)
        assertNull(ScheduleReminderPlan.next(trip, at("2026-12-22T10:00")))
    }

    @Test
    fun dueSchedulesAreGatheredByDay() {
        val plan = listOf(
            schedule("2026-12-23", ScheduleReminder.DAY_BEFORE),
            schedule("2026-12-22", ScheduleReminder.SAME_DAY),
            schedule("2026-12-22", ScheduleReminder.DAY_BEFORE),
        )
        assertEquals(2, ScheduleReminderPlan.dueOn(plan, LocalDate.of(2026, 12, 22)).size)
    }
}
