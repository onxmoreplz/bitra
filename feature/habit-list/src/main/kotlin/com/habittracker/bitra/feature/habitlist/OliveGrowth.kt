package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.designsystem.component.OliveStages

/**
 * 메인 화면 올리브나무가 앱을 연 시간 수([com.habittracker.bitra.core.data.repository.AppEntryRepository.activeHours])에
 * 따라 [OliveStages.COUNT] 단계로 자란다. [MAX_HOURS] 시간에 마지막 단계에서 멈춘다. 며칠 쉬어도 줄거나 시들지 않는다.
 * 단계 사이는 약 25시간(하루 5개 시간대면 5일)이다. 40단계는 새싹 → 가지 → 꽃 → 열매로 자란다 (2026-12-14, 13단계에서 개편).
 */
internal object OliveGrowth {
    const val MAX_HOURS = 1000

    fun stage(hours: Int): Int = hours.coerceIn(0, MAX_HOURS) * (OliveStages.COUNT - 1) / MAX_HOURS
}
