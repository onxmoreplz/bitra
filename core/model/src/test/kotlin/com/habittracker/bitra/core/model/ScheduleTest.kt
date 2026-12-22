package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class ScheduleTest {

    private val day = LocalDate.of(2026, 12, 24)
    private val at = Instant.parse("2026-12-22T00:00:00Z")

    @Test
    fun allDayComesBeforeTimedAndThenByTime() {
        val evening = Schedule("a", day, LocalTime.of(19, 0), "저녁", at)
        val morning = Schedule("b", day, LocalTime.of(9, 0), "병원", at)
        val allDay = Schedule("c", day, null, "휴가", at)
        val before = Schedule("d", day.minusDays(1), LocalTime.of(23, 0), "전날", at)
        val sorted = listOf(evening, morning, allDay, before).sortedWith(Schedule.ORDER)
        assertEquals(listOf("d", "c", "b", "a"), sorted.map { it.id })
    }

    @Test
    fun titleIsOneTrimmedLineWithinTheLimit() {
        assertEquals("치과 예약", Schedule.normalize("  치과\n예약 "))
        assertEquals(Schedule.MAX_LENGTH, Schedule.normalize("가".repeat(80)).length)
        // 한도에 이모지가 걸치면 반만 남기지 않는다
        val cut = Schedule.normalize("a".repeat(Schedule.MAX_LENGTH - 1) + "😀")
        assertEquals("a".repeat(Schedule.MAX_LENGTH - 1), cut)
    }
}
