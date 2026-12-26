package com.habittracker.bitra.feature.hourglass

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** 옆에서 본 자리 (cm). 원점은 목이고 [z] 는 위로 잰다. */
internal data class SandPoint(val x: Float, val z: Float)

/**
 * 뒤집는 동안 모래의 옆모습. 모래는 담겨 있던 칸에서 나가지 않고, 늘 아래로 쏠려 윗면이 수평이다.
 * 옆모습의 넓이를 정해 두고 그만큼만 채우므로 도는 동안 모래가 늘거나 줄어 보이지 않는다.
 */
internal object SandTurn {
    private const val SIDES = 48
    private const val WALL_STEPS = 8
    private const val CUTS = 18

    /** 아래 칸의 안쪽 옆모습. */
    private val bulb: List<SandPoint> = (0..SIDES).map { GlassShape.REACH * it / SIDES }
        .map { SandPoint(GlassShape.reach(it), -it) }
        .let { right -> right + right.reversed().map { SandPoint(-it.x, it.z) } }

    /** 아래에 쌓여 있을 때의 옆모습. 왼쪽 아래에서 시작해 바닥, 오른쪽 벽, 꼭대기, 왼쪽 벽을 돈다. */
    fun resting(share: Float): List<SandPoint> {
        val level = SandShape.lowerLevel(share)
        val walled = max(SandShape.FLOOR, level)
        val wall = (0..WALL_STEPS).map { SandShape.FLOOR + (walled - SandShape.FLOOR) * it / WALL_STEPS }
            .map { SandPoint(SandShape.heapRadius(level, it), it) }
        val rim = wall.last().x
        val slope = (1..SIDES).map { rim * (1f - it.toFloat() / SIDES) }
            .map { SandPoint(it, SandShape.heapHeight(level, it)) }
        val right = (wall + slope).map { SandPoint(it.x, it.z + GlassShape.WALL - GlassShape.MIDDLE) }
        return listOf(SandPoint(-right.first().x, right.first().z)) + right +
            right.reversed().map { SandPoint(-it.x, it.z) }
    }

    /** 뒤집어 위 칸에 담겼을 때의 옆모습. */
    fun held(share: Float): List<SandPoint> {
        val level = SandShape.upperLevel(share)
        val right = (0..SIDES).map { step -> level * step / SIDES }.map { SandPoint(GlassShape.reach(it), it) }
        return right + right.reversed().map { SandPoint(-it.x, it.z) }
    }

    /** 시계 방향으로 [degrees] 만큼 돌았을 때, 옆모습의 넓이가 [size] 인 모래. */
    fun leaning(degrees: Float, size: Float): List<SandPoint> {
        val turn = Math.toRadians(degrees.toDouble())
        val c = cos(turn).toFloat()
        val s = sin(turn).toFloat()
        val turned = bulb.map { SandPoint(it.x * c + it.z * s, it.z * c - it.x * s) }
        var low = turned.minOf { it.z }
        var high = turned.maxOf { it.z }
        repeat(CUTS) {
            val middle = (low + high) / 2f
            if (area(below(turned, middle)) < size) low = middle else high = middle
        }
        return below(turned, high)
    }

    fun area(outline: List<SandPoint>): Float {
        var twice = 0f
        outline.forEachIndexed { i, a ->
            val b = outline[(i + 1) % outline.size]
            twice += a.x * b.z - b.x * a.z
        }
        return abs(twice) / 2f
    }

    /** 높이 [level] 아래에 남는 부분. */
    private fun below(outline: List<SandPoint>, level: Float): List<SandPoint> = buildList {
        outline.forEachIndexed { i, a ->
            val b = outline[(i + 1) % outline.size]
            if (a.z <= level) add(a)
            if (min(a.z, b.z) < level && max(a.z, b.z) > level) {
                add(SandPoint(a.x + (b.x - a.x) * (level - a.z) / (b.z - a.z), level))
            }
        }
    }
}
