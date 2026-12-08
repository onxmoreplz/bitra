package com.habittracker.bitra.feature.habitlist

/**
 * 책장 위 올리브나무가 앱을 연 시간 수([com.habittracker.bitra.core.data.repository.AppEntryRepository.activeHours])에
 * 따라 아주 조금씩 자란다 (눈치채지 못할 정도가 의도). 총 [MAX_HOURS] 시간에 15% 까지 자라고 멈춘다.
 * 멈추지 않으면 윗면 높이를 넘는다. 며칠 쉬어도 줄거나 시들지 않는다 (2026-12-09).
 */
internal object OliveGrowth {
    private const val MAX_GROWTH = 0.15f
    const val MAX_HOURS = 1000

    fun scale(hours: Int): Float = 1f + hours.coerceIn(0, MAX_HOURS) * (MAX_GROWTH / MAX_HOURS)
}
