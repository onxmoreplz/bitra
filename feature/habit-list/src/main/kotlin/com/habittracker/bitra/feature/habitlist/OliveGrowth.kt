package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.designsystem.component.OliveStages

/**
 * 메인 화면 올리브나무가 앱을 연 시간 수([com.habittracker.bitra.core.data.repository.AppEntryRepository.activeHours])에
 * 따라 [OliveStages.COUNT] 단계로 자란다. [MAX_HOURS] 시간에 마지막 단계에서 멈춘다. 며칠 쉬어도 줄거나 시들지 않는다.
 * 단계 사이는 50시간대(하루 5개 시간대면 10일)다. 21단계는 어린 나무 → 가지 → 꽃 → 열매 → 완성으로 자란다.
 */
internal object OliveGrowth {
    const val MAX_HOURS = 1000

    fun stage(hours: Int): Int = hours.coerceIn(0, MAX_HOURS) * (OliveStages.COUNT - 1) / MAX_HOURS

    /** 다음 단계까지 더 열어야 하는 서로 다른 시간대 수. 다 자랐으면 null (2026-12-17, 눌러 보는 현황에 쓴다). */
    fun hoursToNext(hours: Int): Int? {
        val current = hours.coerceIn(0, MAX_HOURS)
        val stage = stage(current)
        if (stage >= OliveStages.COUNT - 1) return null
        val steps = OliveStages.COUNT - 1
        val needed = ((stage + 1) * MAX_HOURS + steps - 1) / steps
        return needed - current
    }

    /** 지금 단계에서 다음 단계까지 온 만큼 (0~1). 다 자랐으면 0. */
    fun progressToNext(hours: Int): Float {
        val remaining = hoursToNext(hours) ?: return 0f
        val step = MAX_HOURS / (OliveStages.COUNT - 1f)
        return (1f - remaining / step).coerceIn(0f, 1f)
    }
}
