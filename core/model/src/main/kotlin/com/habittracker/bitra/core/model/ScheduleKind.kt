package com.habittracker.bitra.core.model

/**
 * 일정의 종류. [EVENT] 말고는 특별한 날이라 달력에서 날짜에 링을 두르고 작은 나무 조각을 붙인다.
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
