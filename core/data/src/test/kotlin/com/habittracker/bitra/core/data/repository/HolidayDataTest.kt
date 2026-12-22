package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.HolidayType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** 앱에 넣은 공휴일 자료(`res/raw/holidays.csv`)를 앱과 같은 방법으로 읽어 본다. */
class HolidayDataTest {

    private val lines = File("src/main/res/raw/holidays.csv").readLines()

    private fun holidays(region: HolidayRegion) = lines.mapNotNull { Holiday.parse(it, region) }

    @Test
    fun everyLineIsReadable() {
        assertEquals(lines.size, holidays(HolidayRegion.KR).size + holidays(HolidayRegion.US).size)
    }

    @Test
    fun korea2027MatchesTheOfficialCalendar() {
        val off = holidays(HolidayRegion.KR).filter { it.date.year == 2027 && it.type.isDayOff }
        assertEquals(24, off.size)
        val seollal = off.single { it.name == HolidayName.SEOLLAL && it.type == HolidayType.DAY_OFF }
        assertEquals(LocalDate.of(2027, 2, 7), seollal.date)
        assertEquals(LocalDate.of(2027, 9, 15), off.single { it.name == HolidayName.CHUSEOK }.date)
        assertEquals(7, off.count { it.type == HolidayType.SUBSTITUTE })
    }

    @Test
    fun whiteDayIsOnlyInKorea() {
        assertEquals(true, holidays(HolidayRegion.KR).any { it.name == HolidayName.WHITE_DAY })
        assertEquals(false, holidays(HolidayRegion.US).any { it.name == HolidayName.WHITE_DAY })
    }
}
