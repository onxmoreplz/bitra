package com.habittracker.bitra.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.MonthDay
import java.time.temporal.TemporalAdjusters

/** 해마다 누구에게나 오는 기념일의 표. */
internal object YearlyEventDays {

    /**
     * 움직이는 날(음력·첫째 금요일)이 늘 같은 날과 겹치는 해에는 움직이는 쪽을 하루 앞당긴다.
     * 그래야 어느 해에도 못 모으는 구슬이 없다.
     */
    fun on(date: LocalDate): EventBead? {
        val tomorrow = date.plusDays(1)
        return FIXED_DAYS[MonthDay.from(date)]
            ?: movingOn(date)
            ?: movingOn(tomorrow).takeIf { MonthDay.from(tomorrow) in FIXED_DAYS }
    }

    private fun movingOn(date: LocalDate): EventBead? = when (date) {
        in SEOLLAL_DAYS -> EventBead.LUCKY_POUCH
        in FULL_MOON_DAYS -> EventBead.FULL_MOON
        in CHUSEOK_DAYS -> EventBead.PERSIMMON
        firstFridayOfJune(date.year) -> EventBead.DONUT
        else -> null
    }

    private val FIXED_DAYS: Map<MonthDay, EventBead> = mapOf(
        MonthDay.of(1, 1) to EventBead.NEW_YEAR_SUN,
        MonthDay.of(1, 18) to EventBead.SNOWMAN,
        MonthDay.of(2, 14) to EventBead.LOVE_LETTER,
        MonthDay.of(2, 27) to EventBead.POLAR_BEAR,
        MonthDay.of(3, 1) to EventBead.TAEGEUK,
        MonthDay.of(3, 14) to EventBead.RIBBON,
        MonthDay.of(3, 20) to EventBead.SMILE,
        MonthDay.of(4, 12) to EventBead.ASTRONAUT,
        MonthDay.of(4, 22) to EventBead.EARTH,
        MonthDay.of(4, 25) to EventBead.PENGUIN,
        MonthDay.of(5, 1) to EventBead.HARD_HAT,
        MonthDay.of(5, 5) to EventBead.PINWHEEL,
        MonthDay.of(5, 8) to EventBead.CARNATION,
        MonthDay.of(5, 14) to EventBead.ROSE,
        MonthDay.of(6, 5) to EventBead.SPROUT,
        MonthDay.of(7, 2) to EventBead.ALIEN,
        MonthDay.of(7, 20) to EventBead.CHECKERBOARD,
        MonthDay.of(8, 8) to EventBead.CAT,
        MonthDay.of(8, 15) to EventBead.HIBISCUS,
        MonthDay.of(8, 26) to EventBead.PUPPY,
        MonthDay.of(9, 21) to EventBead.OLIVE,
        MonthDay.of(10, 9) to EventBead.HANGEUL,
        MonthDay.of(10, 31) to EventBead.PUMPKIN,
        MonthDay.of(11, 11) to EventBead.CHOCO_STICKS,
        MonthDay.of(12, 24) to EventBead.SANTA,
        MonthDay.of(12, 25) to EventBead.ORNAMENT,
    )

    /** 설날·정월대보름·추석은 음력이라 해마다 날이 다르다. 2040년까지 적어 두었다. */
    private val SEOLLAL_DAYS: Set<LocalDate> = days(
        "2027-02-07", "2028-01-27", "2029-02-13", "2030-02-03", "2031-01-23", "2032-02-11",
        "2033-01-31", "2034-02-19", "2035-02-08", "2036-01-28", "2037-02-15", "2038-02-04",
        "2039-01-24", "2040-02-12",
    )

    private val FULL_MOON_DAYS: Set<LocalDate> = days(
        "2027-02-21", "2028-02-10", "2029-02-27", "2030-02-17", "2031-02-06", "2032-02-25",
        "2033-02-14", "2034-03-05", "2035-02-22", "2036-02-11", "2037-03-01", "2038-02-18",
        "2039-02-07", "2040-02-26",
    )

    private val CHUSEOK_DAYS: Set<LocalDate> = days(
        "2027-09-15", "2028-10-03", "2029-09-22", "2030-09-12", "2031-10-01", "2032-09-19",
        "2033-09-08", "2034-09-27", "2035-09-16", "2036-10-04", "2037-09-24", "2038-09-13",
        "2039-10-02", "2040-09-21",
    )

    private fun days(vararg dates: String): Set<LocalDate> = dates.map(LocalDate::parse).toSet()
}

/** 도넛의 날. */
private fun firstFridayOfJune(year: Int): LocalDate =
    LocalDate.of(year, Month.JUNE, 1).with(TemporalAdjusters.firstInMonth(DayOfWeek.FRIDAY))
