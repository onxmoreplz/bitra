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

        /**
         * 우유병형 병 (2026-12-16 시안 "The Habit Jar"): 곧은 원통 몸통, 둥근 어깨, 짧게 잘록한 목(끈 자리), 살짝 벌어진 입구.
         * [maxRadius] 는 몸통 반지름이다. 목(바닥에서 84~88%)은 62%, 입구는 79%다.
         */
        fun vase(height: Float, maxRadius: Float): JarShape = JarShape(height) { y ->
            maxRadius * catmullRom(VASE_HEIGHTS, VASE_RADII, y / height)
        }

        // 바닥(0) → 입구(1) 높이 비율과 그 높이의 안쪽 반지름 비율
        private val VASE_HEIGHTS = floatArrayOf(
            0f, 0.03f, 0.08f, 0.18f, 0.30f, 0.42f, 0.55f, 0.62f, 0.70f, 0.78f, 0.84f, 0.88f, 0.92f, 0.97f, 1f,
        )
        private val VASE_RADII = floatArrayOf(
            1f, 1f, 1f, 1f, 1f, 1f, 0.994f, 0.965f, 0.862f, 0.703f, 0.623f, 0.624f, 0.658f, 0.764f, 0.789f,
        )

        /** 점들을 부드럽게 잇는 Catmull-Rom 곡선의 [t] 위치 값. */
        private fun catmullRom(keys: FloatArray, values: FloatArray, t: Float): Float {
            val clamped = t.coerceIn(0f, 1f)
            var i = 0
            while (i < keys.size - 2 && clamped >= keys[i + 1]) i++
            val p0 = values[maxOf(i - 1, 0)]
            val p1 = values[i]
            val p2 = values[i + 1]
            val p3 = values[minOf(i + 2, values.size - 1)]
            val u = (clamped - keys[i]) / (keys[i + 1] - keys[i])
            val a = 2f * p1
            val b = (p2 - p0) * u
            val c = (2f * p0 - CR_FIVE * p1 + CR_FOUR * p2 - p3) * u * u
            val d = (CR_THREE * p1 - p0 - CR_THREE * p2 + p3) * u * u * u
            return (a + b + c + d) / 2f
        }

        // Catmull-Rom 계수
        private const val CR_THREE = 3f
        private const val CR_FOUR = 4f
        private const val CR_FIVE = 5f

        private const val HALF_PI = (PI / 2).toFloat()
    }
}
