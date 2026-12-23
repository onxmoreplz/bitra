package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.model.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DiaryReminderPlanTest {

    private val zone = ZoneId.of("Asia/Seoul")
    private val atTen = ReminderSettings(enabled = true, time = LocalTime.of(22, 0))

    private fun at(text: String): ZonedDateTime = ZonedDateTime.of(LocalDateTime.parse(text), zone)

    @Test
    fun itRingsTodayBeforeTheTimeAndTomorrowAfterIt() {
        assertEquals(at("2026-12-23T22:00").toInstant(), DiaryReminderPlan.next(atTen, at("2026-12-23T21:59")))
        assertEquals(at("2026-12-24T22:00").toInstant(), DiaryReminderPlan.next(atTen, at("2026-12-23T22:00")))
    }

    @Test
    fun turnedOffItNeverRings() {
        val planned = at("2026-12-23T22:00").toInstant()
        assertNull(DiaryReminderPlan.next(atTen.copy(enabled = false), at("2026-12-23T22:10"), planned))
    }

    @Test
    fun aLateAlarmStillRingsWithinTwoHoursUnlessTheTimeWasChanged() {
        val planned = at("2026-12-23T22:00").toInstant()
        val now = at("2026-12-23T22:40")
        assertEquals(now.toInstant(), DiaryReminderPlan.next(atTen, now, planned))
        val moved = atTen.copy(time = LocalTime.of(21, 0))
        assertEquals(at("2026-12-24T21:00").toInstant(), DiaryReminderPlan.next(moved, now, planned))
        val tooLate = at("2026-12-24T00:00")
        assertEquals(at("2026-12-24T22:00").toInstant(), DiaryReminderPlan.next(atTen, tooLate, planned))
    }

    @Test
    fun aReminderPastMidnightAsksAboutTheDayThatJustEnded() {
        assertEquals(LocalDate.parse("2026-12-23"), DiaryReminderPlan.dayAt(at("2026-12-23T22:00")))
        assertEquals(LocalDate.parse("2026-12-23"), DiaryReminderPlan.dayAt(at("2026-12-24T00:30")))
    }
}
