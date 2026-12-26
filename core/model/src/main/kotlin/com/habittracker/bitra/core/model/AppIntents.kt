package com.habittracker.bitra.core.model

/** 앱 밖(홈 화면 위젯, 알림)에서 앱을 열 때 넘기는 값. */
object AppIntents {
    /** 이 습관의 병 화면을 바로 연다. */
    const val EXTRA_OPEN_HABIT_ID = "com.habittracker.bitra.extra.OPEN_HABIT_ID"

    /** 달력을 바로 연다 (일정 알림). */
    const val EXTRA_OPEN_CALENDAR = "com.habittracker.bitra.extra.OPEN_CALENDAR"

    /** 다이어리를 바로 연다 (일기 알림). */
    const val EXTRA_OPEN_DIARY = "com.habittracker.bitra.extra.OPEN_DIARY"

    /** 모래시계를 바로 연다 (타이머 알림). */
    const val EXTRA_OPEN_HOURGLASS = "com.habittracker.bitra.extra.OPEN_HOURGLASS"
}
