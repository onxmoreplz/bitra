package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class DayPartTest {

    @Test
    fun eachPartStartsOnItsOwnMinute() {
        DayPart.entries.forEach { part -> assertEquals(part, DayPart.at(part.from)) }
        assertEquals(DayPart.MORNING, DayPart.at(LocalTime.of(10, 59)))
        assertEquals(DayPart.EVENING, DayPart.at(LocalTime.of(18, 29)))
    }

    @Test
    fun nightLastsPastMidnightUntilMorning() {
        assertEquals(DayPart.NIGHT, DayPart.at(LocalTime.of(23, 59)))
        assertEquals(DayPart.NIGHT, DayPart.at(LocalTime.MIDNIGHT))
        assertEquals(DayPart.NIGHT, DayPart.at(LocalTime.of(5, 59)))
    }
}
