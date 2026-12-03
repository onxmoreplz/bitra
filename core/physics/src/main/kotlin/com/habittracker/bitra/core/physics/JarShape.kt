package com.habittracker.bitra.core.physics

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 세로축(y)을 중심으로 한 회전체 모양의 병 안쪽 공간.
 *
 * 좌표계: 단위는 미터, y축이 위쪽이며 y = 0 이 병 바닥 안쪽 면, y = [height] 가 입구다.
 * 병의 중심축은 x = 0, z = 0 을 지난다.
 *
 * 회전체이므로 높이 y 에서의 안쪽 반지름 하나만 알면 벽 충돌을 계산할 수 있다 (PHY-01).
 */
class JarShape(
    val height: Float,
    private val radiusProfile: (y: Float) -> Float,
) {
    init {
        require(height > 0f) { "height must be positive: $height" }
    }

    /** 높이 [y] 에서의 안쪽 반지름. 범위를 벗어난 y는 바닥/입구 값으로 고정한다. */
    fun innerRadiusAt(y: Float): Float = radiusProfile(y.coerceIn(0f, height))

    companion object {
        private const val MOUTH_RATIO = 0.5f
        private const val WIDEST_FROM_TOP = 0.7f
        private const val TAPER_POWER = 0.9f
        private const val BASE_CURVE = 0.82f

        /**
         * 물방울형 화병 (2026-12-03 시안, 참고 사진 기준).
         * 입구는 [maxRadius] 의 50%이고 아래로 갈수록 넓어져 위에서 70% 높이(바닥에서 30%)가 가장 넓다.
         * 그 아래는 타원 곡선으로 둥글게 모여 바닥에서 약 57%가 된다.
         */
        fun teardrop(height: Float, maxRadius: Float): JarShape = JarShape(height) { y ->
            val fromTop = 1f - y / height
            if (fromTop <= WIDEST_FROM_TOP) {
                val rise = sin(fromTop / WIDEST_FROM_TOP * HALF_PI).pow(TAPER_POWER)
                maxRadius * (MOUTH_RATIO + (1f - MOUTH_RATIO) * rise)
            } else {
                val u = (fromTop - WIDEST_FROM_TOP) / (1f - WIDEST_FROM_TOP) * BASE_CURVE
                maxRadius * sqrt(1f - u * u)
            }
        }

        private const val HALF_PI = (PI / 2).toFloat()
    }
}
