package com.habittracker.bitra.core.model

/** 습관마다 고를 수 있는 하루 최대 구슬 수. null은 제한 없음. */
object DailyLimits {
    val OPTIONS: List<Int?> = listOf(null, 1, 3, 5, 10)
}
