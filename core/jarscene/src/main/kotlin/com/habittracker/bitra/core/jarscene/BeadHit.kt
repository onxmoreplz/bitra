package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.physics.ImpactEvent

/**
 * 떨어뜨린 구슬이 한 번 부딪힌 순간. 소리와 진동은 이것만 보고 만든다 (PHY-03).
 *
 * @property speed 부딪힌 속력 (m/s). 빈 병 바닥에 처음 닿을 때 1.5 쯤, 튕긴 뒤에는 0.2~0.7 이다.
 * @property isFirst 떨어진 뒤 처음 닿은 순간.
 * @property side 병 안의 좌우 자리 (-1 왼쪽 벽 ~ 1 오른쪽 벽).
 * @property fill 병이 찬 정도 (0~1).
 */
internal data class BeadHit(
    val speed: Float,
    val surface: ImpactEvent.Surface,
    val isFirst: Boolean,
    val side: Float,
    val fill: Float,
)
