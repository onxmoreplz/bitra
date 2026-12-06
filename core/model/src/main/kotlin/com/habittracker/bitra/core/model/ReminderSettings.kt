package com.habittracker.bitra.core.model

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * 습관 하나의 알림 설정. 이 기기에만 저장한다 (서버로 동기화하지 않는다).
 * 알림은 기기 안에서 예약하므로, 다른 기기에서는 그 기기에서 따로 켠다.
 */
data class ReminderSettings(
    val enabled: Boolean = false,
    val time: LocalTime = DEFAULT_TIME,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
) {
    /** 켜져 있고 요일이 하나라도 골라져 있다. */
    val isActive: Boolean get() = enabled && days.isNotEmpty()

    /** 요일 하나를 넣거나 뺀 설정. */
    fun withDayToggled(day: DayOfWeek): ReminderSettings = copy(days = if (day in days) days - day else days + day)

    /**
     * [after] 보다 늦은 첫 알림 시각. 꺼져 있으면 null.
     * 서머타임으로 그 시각이 없는 날은 [ZonedDateTime.of] 가 뒤로 미룬 시각을 쓴다.
     */
    fun nextAfter(after: ZonedDateTime): ZonedDateTime? = takeIf { isActive }?.let {
        (0L..DAYS_TO_SEARCH).asSequence()
            .map { after.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek in days }
            .map { ZonedDateTime.of(it, time, after.zone) }
            .firstOrNull { it.isAfter(after) }
    }

    companion object {
        /** 처음 켤 때의 시각: 저녁 8시. 하루를 돌아보며 담기 좋은 때. */
        val DEFAULT_TIME: LocalTime = LocalTime.of(20, 0)

        /** 오늘 시각이 지났고 고른 요일이 다음 주 오늘뿐이어도 찾도록 7일 뒤까지 본다. */
        private const val DAYS_TO_SEARCH = 7L
    }
}
