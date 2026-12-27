package com.habittracker.bitra.feature.hourglass

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 유리의 모양 (cm). 그림을 만든 `scripts/main/render_hourglass.py` 와 같은 치수라야 모래가 유리에 맞는다.
 * 목에는 두꺼운 유리 고리가 있고, 그 위아래로 물방울처럼 불룩해졌다가 납작한 끝으로 오므라든다 (2026-12-27 사용자 참고 사진).
 */
internal object GlassShape {
    const val HEIGHT = 25f
    const val MIDDLE = HEIGHT / 2f

    /** 유리 두께. 아래 모래는 돌에서 이만큼 위에 놓인다. */
    const val WALL = 0.17f

    /** 가장 불룩한 곳의 바깥 반지름과, 목에서 거기까지의 거리. */
    const val RADIUS = 5.5f
    const val BELLY = 8f

    /** 유리 안쪽 끝까지, 목에서 잰 거리. */
    const val REACH = MIDDLE - WALL

    /** 목의 고리: 반높이, 바깥 반지름, 가장 좁은 구멍. */
    private const val COLLAR = 0.55f
    private const val RING = 0.86f
    private const val BORE = 0.15f
    private const val BORE_CURVE = 1.6f
    private const val SWELL = 1.06f

    /** 불룩한 곳에서 끝으로 오므라드는 타원의 반길이. */
    private const val CURVE = 5.5f

    /** 모래와 유리 사이의 틈. */
    private const val GAP = 0.04f

    /** 목에서 [d] 떨어진 곳의 안쪽 반지름. */
    fun inside(d: Float): Float =
        if (d < COLLAR) BORE + (RING - WALL - BORE) * (d / COLLAR).pow(BORE_CURVE) else outside(d) - WALL

    /** 그곳에서 모래가 닿는 반지름. */
    fun reach(d: Float): Float = max(0f, inside(d) - GAP)

    /** 그곳의 바깥 반지름. */
    fun outside(d: Float): Float = when {
        d < COLLAR -> RING
        d < BELLY -> {
            val along = ((d - COLLAR) / (BELLY - COLLAR)).pow(SWELL)
            RING + (RADIUS - RING) * sin(PI.toFloat() / 2f * along)
        }
        else -> {
            val along = (d - BELLY) / CURVE
            RADIUS * sqrt(max(0f, 1f - along * along))
        }
    }
}
