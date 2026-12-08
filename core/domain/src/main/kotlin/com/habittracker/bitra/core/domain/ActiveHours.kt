package com.habittracker.bitra.core.domain

/**
 * 앱을 연 시각을 1시간 단위로 묶어 센다. 같은 시간대에 여러 번 열어도 한 번으로 본다.
 * 시간대는 기기의 지역과 무관하게 UTC 정시 기준이다 (시차가 바뀌어도 센 기준이 흔들리지 않게).
 */
object ActiveHours {
    private const val MILLIS_PER_HOUR = 3_600_000L

    fun hourOf(millis: Long): Long = Math.floorDiv(millis, MILLIS_PER_HOUR)

    /** [lastCountedHour] 로 센 시간대와 다른 시간대에 열었으면 새로 센다. 처음(null)이면 센다. */
    fun isNewHour(lastCountedHour: Long?, nowMillis: Long): Boolean = hourOf(nowMillis) != lastCountedHour
}
