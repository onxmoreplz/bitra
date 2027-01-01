package com.habittracker.bitra.core.domain

/**
 * 메인 화면 올리브나무는 앱을 연 서로 다른 시간대 수([ActiveHours])에 따라 21단계로 자란다. 며칠 쉬어도 시들지 않는다.
 * 앞 단계일수록 빨리 자란다 (2027-01-01 사용자 결정, 단계마다 똑같이 50시간대이던 것을 바꿈): 처음 쓰는 사람이
 * 하루 세 시간대를 열면 첫날 2단계, 열흘이면 5단계다. 다 자라는 데 드는 [MAX_HOURS] 는 그대로다.
 * 코드의 단계 0~20 이 화면의 1~21단계다.
 */
object OliveGrowth {
    /** 각 단계에서 다음 단계까지 드는 시간대 수. 뒤로 갈수록 길다. */
    private val steps = listOf(3, 5, 8, 12, 16, 21, 27, 33, 39, 45, 51, 57, 63, 69, 75, 80, 87, 93, 100, 116)

    /** 단계마다 그 단계가 되는 시간대 수. 첫 단계는 0. */
    private val reachedAt = steps.runningFold(0, Int::plus)

    /** 단계의 수. 그림의 수(`OliveStages.COUNT`)와 같다. */
    val STAGES: Int = reachedAt.size

    val MAX_HOURS: Int = reachedAt.last()

    fun stage(hours: Int): Int = reachedAt.indexOfLast { it <= hours.coerceAtLeast(0) }

    /** [stage] 단계가 되는 시간대 수. */
    fun hoursAt(stage: Int): Int = reachedAt[stage]

    /** 다음 단계까지 더 열어야 하는 서로 다른 시간대 수. 다 자랐으면 null (2026-12-17, 눌러 보는 현황에 쓴다). */
    fun hoursToNext(hours: Int): Int? = reachedAt.getOrNull(stage(hours) + 1)?.minus(hours.coerceAtLeast(0))

    /** 지금 단계에서 다음 단계까지 온 만큼 (0~1). 다 자랐으면 0. */
    fun progressToNext(hours: Int): Float {
        val remaining = hoursToNext(hours) ?: return 0f
        return 1f - remaining / steps[stage(hours)].toFloat()
    }
}
