package com.example.habittracker.core.physics

import kotlin.math.PI
import kotlin.math.sin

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
        private const val NECK_RATIO = 0.80f
        private const val BULGE_RATIO = 0.24f
        private const val HEEL_START = 0.12f
        private const val HEEL_TAPER = 0.18f

        /**
         * 가운데가 볼록한 배럴형 텀블러 (제품 영상의 유리병).
         * 입구와 바닥은 [baseRadius] 의 80%, 가운데는 104% 이고 바닥 모서리는 둥글게 좁아진다.
         */
        fun barrel(height: Float, baseRadius: Float): JarShape = JarShape(height) { y ->
            val t = y / height
            var radius = baseRadius * (NECK_RATIO + BULGE_RATIO * sin(PI.toFloat() * t))
            if (t < HEEL_START) {
                val k = (HEEL_START - t) / HEEL_START
                radius *= 1f - k * k * HEEL_TAPER
            }
            radius
        }
    }
}
