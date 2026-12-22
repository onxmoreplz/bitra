package com.habittracker.bitra.core.model

/**
 * 일정에 붙인 아이콘. [EVENT] 는 아이콘 없는 보통 일정이고, 나머지는 달력에서 날짜에 고리를 걸고 도자기 조각을 붙인다.
 * 이름은 DB·서버에 그대로 저장하므로 바꾸지 않는다.
 */
enum class ScheduleKind {
    EVENT,
    BIRTHDAY,
    WEDDING,
    BABY,
    DOG,
    CAT,
    SPECIAL,
    ;

    val isSpecial: Boolean get() = this != EVENT

    /** 고르면 "매년 반복"을 미리 켜 두는 종류. 별은 병원 예약처럼 한 번뿐인 일에도 붙인다. */
    val comesYearly: Boolean get() = isSpecial && this != SPECIAL

    companion object {
        /** 모르는 값(더 새 버전에서 적은 종류)은 보통 일정으로 본다. */
        fun fromStored(name: String?): ScheduleKind = entries.firstOrNull { it.name == name } ?: EVENT
    }
}

/** 일정 알림: 당일이나 하루 전 오전 9시. */
enum class ScheduleReminder(val daysBefore: Long?) {
    NONE(null),
    SAME_DAY(0),
    DAY_BEFORE(1),
    ;

    companion object {
        fun fromStored(name: String?): ScheduleReminder = entries.firstOrNull { it.name == name } ?: NONE
    }
}
