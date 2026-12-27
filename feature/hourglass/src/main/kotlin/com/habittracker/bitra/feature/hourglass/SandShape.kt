package com.habittracker.bitra.feature.hourglass

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 유리 안에 든 모래의 모양 (cm, 유리는 [GlassShape]).
 * 높이는 모래의 부피로 정한다: 위에서 줄어든 만큼 아래에 쌓이고, 목이 좁아질수록 빨리 내려간다.
 * 몫(share)은 가득 채운 한 시간어치에 대한 비율 0~1 이다.
 */
internal object SandShape {
    /** 쌓인 모래의 기울기와, 빠지는 모래 윗면이 파이는 기울기. */
    const val HEAP = 0.52f
    const val DIP = 0.42f

    /** 아래 모래의 바닥 (유리 두께 위에서 잰 높이). */
    const val FLOOR = 0.36f

    /** 한 칸의 62% 를 채우면 가득이다. 그 위로는 뒤집을 때 모래가 움직일 자리다. */
    private const val FILL = 0.62f
    private const val SLICES = 240
    private const val STEPS = 120
    private const val ROUNDS = 24

    /** 쌓인 모래의 꼭대기를 둥글리는 정도. */
    private const val PEAK_ROUND = 0.35f
    private const val CONE = 1f / 3f
    private const val CUBE = 3

    private const val SLICE = GlassShape.REACH / SLICES

    private val radii = FloatArray(SLICES + 1) { GlassShape.inside(it * SLICE) }
    private val full = (1..SLICES).sumOf { disc(radii[it]) }.toFloat() * FILL
    private val upper = FloatArray(STEPS + 1) { solveUpper(full * it / STEPS) }
    private val lower = FloatArray(STEPS + 1) { solveLower(full * it / STEPS) }

    /** 위 칸에 [share] 가 남았을 때 모래 가장자리의 높이 (목에서). */
    fun upperLevel(share: Float): Float = between(upper, share)

    /**
     * 아래 칸에 [share] 가 쌓였을 때 비탈의 높이 ([GlassShape.WALL] 위에서).
     * 비탈을 가장 불룩한 반지름까지 이었을 때의 높이라, 모래가 적으면 바닥보다 낮을 수 있다.
     */
    fun lowerLevel(share: Float): Float = between(lower, share)

    /** 가운데에서 [r] 떨어진 곳의 더미 높이 ([GlassShape.WALL] 위에서). 꼭대기는 뾰족하지 않고 살짝 둥글다. */
    fun heapHeight(level: Float, r: Float): Float =
        max(FLOOR, level + HEAP * (GlassShape.RADIUS - GlassShape.WALL - sqrt(r * r + PEAK_ROUND)))

    /** 아래에 쌓인 모래 꼭대기의 높이 (돌 위에서). */
    fun peak(share: Float): Float = GlassShape.WALL + heapHeight(lowerLevel(share), r = 0f)

    /** 높이가 [level] 인 더미에서 [z] 높이의 반지름. 둘 다 [GlassShape.WALL] 위에서 잰다. */
    fun heapRadius(level: Float, z: Float): Float {
        val slope = (level - z) / HEAP + GlassShape.RADIUS - GlassShape.WALL
        return min(GlassShape.reach(GlassShape.REACH - z), max(0f, slope))
    }

    /** 더미가 유리벽에서 떨어져 비탈이 시작되는 높이. 벽에 닿지 않을 만큼 적으면 [FLOOR] 다. */
    fun rim(level: Float): Float {
        val slope = { z: Float -> (level - z) / HEAP + GlassShape.RADIUS - GlassShape.WALL }
        var low = FLOOR
        var high = max(FLOOR, level + HEAP * GlassShape.RADIUS)
        if (slope(low) <= GlassShape.reach(GlassShape.REACH - low)) return FLOOR
        repeat(ROUNDS) {
            val middle = (low + high) / 2f
            if (slope(middle) > GlassShape.reach(GlassShape.REACH - middle)) low = middle else high = middle
        }
        return low
    }

    private fun disc(radius: Float): Double = PI * radius * radius * SLICE

    private fun solveUpper(volume: Float): Float {
        var filled = 0.0
        var before = 0.0
        for (i in 1..SLICES) {
            filled += disc(radii[i])
            // 윗면 가운데가 깔때기처럼 파인 만큼 가장자리는 더 높다
            val held = max(0.0, filled - PI * radii[i].pow(CUBE) * DIP * CONE)
            if (held >= volume && held > before) {
                return (i - 1 + ((volume - before) / (held - before)).toFloat()) * SLICE
            }
            before = held
        }
        return GlassShape.REACH
    }

    private fun solveLower(volume: Float): Float {
        var low = -HEAP * GlassShape.RADIUS
        var high = GlassShape.MIDDLE
        repeat(ROUNDS) {
            val middle = (low + high) / 2f
            val filled = (0..SLICES).sumOf { i ->
                val z = i * SLICE
                if (z < FLOOR) 0.0 else disc(heapRadius(middle, z))
            }
            if (filled >= volume) high = middle else low = middle
        }
        return high
    }

    private fun between(table: FloatArray, share: Float): Float {
        val at = share.coerceIn(0f, 1f) * STEPS
        val i = min(at.toInt(), STEPS - 1)
        return table[i] + (table[i + 1] - table[i]) * (at - i)
    }
}
