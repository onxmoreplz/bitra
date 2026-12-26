package com.habittracker.bitra.feature.hourglass

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** 유리의 모양 (cm). 그림을 만든 `scripts/main/render_hourglass.py` 와 같은 치수라야 모래가 유리에 맞는다. */
internal object GlassShape {
    const val HEIGHT = 25f
    const val MIDDLE = HEIGHT / 2f

    /** 유리 두께. 아래 모래는 돌에서 이만큼 위에 놓인다. */
    const val WALL = 0.24f
    const val RADIUS = 5.3f

    /** 유리 안쪽 끝까지, 목에서 잰 거리. */
    const val REACH = MIDDLE - WALL
    private const val NECK = 0.62f
    private const val FLARE = 5.2f
    private const val CORNER = 1.5f
    private const val FLARE_CURVE = 1.35f
    private const val NARROWEST = 0.16f

    /** 모래와 유리 사이의 틈. */
    private const val GAP = 0.04f

    /** 목에서 [d] 떨어진 곳의 안쪽 반지름. */
    fun inside(d: Float): Float {
        val outer = when {
            d < FLARE -> NECK + (RADIUS - NECK) * sin(PI.toFloat() / 2f * d / FLARE).pow(FLARE_CURVE)
            MIDDLE - d < CORNER -> {
                val turn = CORNER - (MIDDLE - d)
                RADIUS - CORNER + sqrt(max(0f, CORNER * CORNER - turn * turn))
            }
            else -> RADIUS
        }
        return max(NARROWEST, outer - WALL)
    }

    /** 그곳에서 모래가 닿는 반지름. */
    fun reach(d: Float): Float = max(0f, inside(d) - GAP)

    /** 그곳의 바깥 반지름. */
    fun outside(d: Float): Float = inside(d) + WALL
}
