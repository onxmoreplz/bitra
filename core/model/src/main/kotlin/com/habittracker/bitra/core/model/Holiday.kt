package com.habittracker.bitra.core.model

import java.time.LocalDate

/** 공휴일이나 모두의 기념일 하나 (2026-12-22). 자료는 `scripts/calendar/make_holidays.py` 가 만든다. */
data class Holiday(val date: LocalDate, val name: HolidayName, val type: HolidayType) {
    companion object {
        /** 자료 한 줄 "나라,날짜,이름,종류". 다른 나라의 줄이거나 읽지 못하면 null. */
        fun parse(line: String, region: HolidayRegion): Holiday? = runCatching {
            val (country, date) = line.split(",")
            val (name, type) = line.split(",").drop(2)
            Holiday(LocalDate.parse(date), HolidayName.valueOf(name), HolidayType.fromCode(type))
                .takeIf { country == region.name }
        }.getOrNull()
    }
}

enum class HolidayType(val code: String) {
    /** 쉬는 날. */
    DAY_OFF("off"),

    /** 대체공휴일 (미국은 관찰일). */
    SUBSTITUTE("sub"),

    /** 쉬지 않는 기념일 (밸런타인데이). */
    OBSERVANCE("day"),
    ;

    val isDayOff: Boolean get() = this != OBSERVANCE

    companion object {
        fun fromCode(code: String): HolidayType = entries.first { it.code == code }
    }
}

/** 공휴일을 어느 나라 기준으로 보일지. */
enum class HolidayRegion {
    KR,
    US,
    NONE,
    ;

    companion object {
        /** 기기 지역의 나라. 자료가 없는 나라는 주말만 표시한다. */
        fun ofCountry(code: String): HolidayRegion = entries.firstOrNull { it.name == code } ?: NONE
    }
}

enum class HolidayName {
    NEW_YEAR,
    SEOLLAL,
    SEOLLAL_BREAK,
    INDEPENDENCE_MOVEMENT,
    LABOR,
    CHILDREN,
    BUDDHA,
    MEMORIAL,
    CONSTITUTION,
    LIBERATION,
    CHUSEOK,
    CHUSEOK_BREAK,
    FOUNDATION,
    HANGEUL,
    CHRISTMAS,
    ELECTION,
    TEMPORARY,
    MARTIN_LUTHER_KING,
    PRESIDENTS,
    JUNETEENTH,
    INDEPENDENCE,
    COLUMBUS,
    VETERANS,
    THANKSGIVING,
    VALENTINE,
    WHITE_DAY,
}
