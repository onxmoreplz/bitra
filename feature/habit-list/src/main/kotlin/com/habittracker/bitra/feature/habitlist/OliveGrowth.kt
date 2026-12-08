package com.habittracker.bitra.feature.habitlist

/**
 * 책장 위 올리브나무가 앱을 열 때마다 아주 조금씩 자란다 (눈치채지 못할 정도가 의도).
 * 한 번에 0.15% 씩, 100번째에서 멈춘다. 멈추지 않으면 윗면 높이를 넘는다.
 */
internal object OliveGrowth {
    private const val STEP = 0.0015f
    const val MAX_ENTRIES = 100

    fun scale(entries: Int): Float = 1f + entries.coerceIn(0, MAX_ENTRIES) * STEP
}
