package com.habittracker.bitra.core.model

/**
 * 일정에 붙인 아이콘. [EVENT] 는 아이콘 없는 보통 일정이고, 나머지는 달력의 날짜에 도자기 조각을 붙인다.
 * 이름은 DB·서버에 그대로 저장하므로 바꾸지 않는다. 고르는 순서는 `CalendarPiece.kinds` 가 정한다.
 */
enum class ScheduleKind(
    /** 기념하는 날. 조각과 함께 날짜에 붉은 흙 고리를 건다. 점심·병원 같은 일상은 조각만 붙인다. */
    val isAnniversary: Boolean = false,
    /** 고르면 "매년 반복"을 미리 켜 두는 종류. */
    val comesYearly: Boolean = false,
) {
    EVENT,
    BIRTHDAY(isAnniversary = true, comesYearly = true),
    WEDDING(isAnniversary = true, comesYearly = true),
    BABY(isAnniversary = true, comesYearly = true),
    DOG(isAnniversary = true, comesYearly = true),
    CAT(isAnniversary = true, comesYearly = true),
    SPECIAL(isAnniversary = true),
    DATE(isAnniversary = true),

    // 하루하루의 일 (2026-12-23)
    GIFT,
    FLOWER,
    LUNCH,
    DINNER,
    COFFEE,
    DRINK,
    HOSPITAL,
    TRIP,
    WORKOUT,
    STUDY,
    MOVIE,
    HAIR,
    PAYDAY,
    HOME,
    ;

    /** 아이콘이 붙은 일정인가. */
    val hasIcon: Boolean get() = this != EVENT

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
