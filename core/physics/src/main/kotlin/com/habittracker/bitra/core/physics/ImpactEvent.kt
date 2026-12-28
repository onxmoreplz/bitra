package com.habittracker.bitra.core.physics

/**
 * 충돌 한 번 (PHY-03). 렌더러와 무관하게 햅틱·사운드를 구동하는 데 쓴다.
 *
 * @property beadIndex 충돌한 구슬. 구슬끼리 부딪힌 경우 둘 중 인덱스가 작은 쪽.
 * @property otherIndex 구슬끼리 부딪힌 경우 나머지 한 알. 벽·바닥이면 [NONE].
 * @property speed 충돌 직전 법선 방향 접근 속력 (m/s). 햅틱 세기·소리 크기의 기준.
 */
data class ImpactEvent(
    val beadIndex: Int,
    val speed: Float,
    val surface: Surface,
    val otherIndex: Int = NONE,
) {
    enum class Surface { FLOOR, WALL, BEAD }

    companion object {
        const val NONE = -1
    }
}
