package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class BeadCalendarTest {

    private val seoul = ZoneId.of("Asia/Seoul")

    @Test
    fun countsBeadsPerLocalDay() {
        val drops = listOf(
            BeadDrop("a", "h", Instant.parse("2026-11-30T15:30:00Z")), // 12/1 00:30 KST
            BeadDrop("b", "h", Instant.parse("2026-12-01T09:00:00Z")), // 12/1 18:00 KST
            BeadDrop("c", "h", Instant.parse("2026-11-30T14:30:00Z")), // 11/30 23:30 KST
        )
        val counts = beadCountsByDay(drops, seoul)
        assertEquals(mapOf(LocalDate.of(2026, 12, 1) to 2, LocalDate.of(2026, 11, 30) to 1), counts)
    }

    @Test
    fun undoneBeadsAreNotCounted() {
        val at = Instant.parse("2026-12-01T09:00:00Z")
        val drops = listOf(BeadDrop("a", "h", at), BeadDrop("b", "h", at, deletedAt = at))
        assertEquals(mapOf(LocalDate.of(2026, 12, 1) to 1), beadCountsByDay(drops, seoul))
    }
}
