package com.habittracker.bitra.core.model

/** 습관마다 고를 수 있는 하루 최대 구슬 수. 제한 없음은 없다 (2026-12-09). */
object DailyLimits {
    val OPTIONS: List<Int> = listOf(1, 3, 5, 10)

    /**
     * 고르지 않고 만들어지는 습관(첫 실행 안내, 옛 "제한 없음" 기록, 서버에 값이 없는 기록)에 쓰는 값.
     * 습관 만들기 화면은 이 값을 미리 고르지 않고 사용자가 직접 고르게 한다.
     */
    const val FALLBACK: Int = 10
}
