package com.habittracker.bitra.feature.hourglass

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * 유리의 모양 (cm). 그림을 만든 `scripts/main/render_hourglass.py` 와 같은 치수라야 모래가 유리에 맞는다.
 * 불어서 만든 유리처럼 꺾인 자리가 없다: 두꺼운 허리에서 물방울처럼 불룩해졌다가 둥근 어깨를 지나 납작한 끝으로 이어진다.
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

    /** 허리: 바깥 반지름, 가장 좁은 구멍, 두꺼운 유리가 얇아지는 거리, 벌어지는 빠르기. */
    private const val WAIST = 0.62f
    private const val BORE = 0.14f
    private const val THICK = 0.55f
    private const val SWELL = 0.8f

    /** 불룩한 곳에서 끝으로 오므라드는 초타원의 반길이와 지수, 끝의 유리 두께. */
    private const val SHOULDER = MIDDLE - BELLY
    private const val SQUARE = 3.3f
    private const val BASE = 0.22f

    /** 모래와 유리 사이의 틈. */
    private const val GAP = 0.04f
    private const val QUARTER_TURN = PI.toFloat() / 2f

    /** 목에서 [d] 떨어진 곳의 안쪽 반지름. */
    fun inside(d: Float): Float = if (d < BELLY) {
        val along = d / THICK
        outside(d) - WALL - (WAIST - WALL - BORE) * exp(-along * along)
    } else {
        (RADIUS - WALL) * shoulder((d - BELLY) / (SHOULDER - BASE))
    }

    /** 그곳에서 모래가 닿는 반지름. */
    fun reach(d: Float): Float = max(0f, inside(d) - GAP)

    /** 그곳의 바깥 반지름. */
    fun outside(d: Float): Float = if (d < BELLY) {
        val swell = sin(QUARTER_TURN * (d / BELLY).pow(SWELL))
        WAIST + (RADIUS - WAIST) * swell * swell
    } else {
        RADIUS * shoulder((d - BELLY) / SHOULDER)
    }

    private fun shoulder(along: Float): Float = max(0f, 1f - along.pow(SQUARE)).pow(1f / SQUARE)
}
