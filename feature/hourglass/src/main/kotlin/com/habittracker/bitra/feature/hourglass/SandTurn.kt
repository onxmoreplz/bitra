package com.habittracker.bitra.feature.hourglass

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** 옆에서 본 자리 (cm). 원점은 목이고 [z] 는 위로 잰다. */
internal data class SandPoint(val x: Float, val z: Float)

/** 모래 한 덩이의 옆모습. [top] 은 윗면을 왼쪽에서 오른쪽으로 잇고, [depth] 는 윗면이 앞뒤로 뻗은 반길이다. */
internal class SandBody(val outline: List<SandPoint>, val top: List<SandPoint>, val depth: Float)

/**
 * [share] 만큼의 모래가 뒤집히는 동안의 옆모습. 쌓인 더미에서 위 칸에 담긴 모양까지 하나의 윗면이 끊김 없이 변하고,
 * 매 순간 부피가 같도록 윗면의 높이를 정한다. 기우는 각도는 [SandSlide] 가 준다.
 */
internal class SandTurn(share: Float) {
    /** 목에서 더미 꼭대기까지. 윗면은 이 자리에서 꺾인다. */
    private val ridge = GlassShape.MIDDLE - SandShape.peak(share)
    private val before = SandCells(SandTop(SandSlide.Resting, ridge)).filled(restingOffset(share))
    private val after = SandCells(SandTop(SandSlide.Held, ridge)).filled(SandShape.upperLevel(share))

    fun at(moment: SlideMoment): SandBody? {
        val top = SandTop(moment, ridge)
        // 옆모습으로 어림한 부피라 처음과 끝이 1~3% 다르다. 그만큼은 도는 동안 고르게 나눈다
        val size = before + (after - before) * moment.turned / HALF_TURN
        return cut(top, SandCells(top).offset(size))
    }

    companion object {
        /** 아래에 쌓여 있을 때. */
        fun resting(share: Float): SandBody? =
            cut(SandTop(SandSlide.Resting, GlassShape.MIDDLE - SandShape.peak(share)), restingOffset(share))

        /** 뒤집어 위 칸에 담겼을 때. */
        fun held(share: Float): SandBody? = cut(SandTop(SandSlide.Held, ridge = 0f), SandShape.upperLevel(share))

        private fun restingOffset(share: Float) =
            SandShape.peak(share) - GlassShape.MIDDLE + SandShape.HEAP * sqrt(SandShape.PEAK_ROUND)
    }
}

/** 목에서 잰 윗면의 모양. 높이는 따로 더한다. 더미의 두 비탈이 꺾인 자리는 흘러내리면서 저절로 펴진다. */
private class SandTop(val moment: SlideMoment, ridge: Float) {
    private val turn = moment.turned.radians()
    private val cos = cos(turn)
    private val sin = sin(turn)
    private val fold = -ridge * sin
    private val bend = (tan(moment.right.radians()) - tan(moment.left.radians())) / 2f
    private val lean = (tan(moment.right.radians()) + tan(moment.left.radians())) / 2f

    fun shape(x: Float): Float {
        val u = x - fold
        val wave = sin(PI.toFloat() * (u / WAVE).coerceIn(-1f, 1f)) + RIPPLE * sin(u * RIPPLES + turn * RIPPLE_RUNS)
        return -bend * sqrt(u * u + SandShape.PEAK_ROUND) - lean * u - moment.flow * STEEPER * wave
    }

    /** 아래 칸에 붙은 자리를 유리와 함께 돌린다. */
    fun turned(x: Float, z: Float) = SandPoint(x * cos + z * sin, z * cos - x * sin)

    /** 화면의 자리를 유리에 붙은 자리로 되돌린다. */
    fun unturned(x: Float, z: Float) = SandPoint(x * cos - z * sin, x * sin + z * cos)

    /** 유리 바닥의 앞쪽 테두리는 바로 서 있을 때만 아래로 불러 보인다. */
    val upright: Float = max(0f, cos)

    private companion object {
        /** 흐르는 윗면은 위쪽이 가파르고 아래쪽이 완만하며, 잔물결이 흘러내린다. */
        const val STEEPER = 0.5f
        const val WAVE = 5f
        const val RIPPLE = 0.12f
        const val RIPPLES = 3.4f
        const val RIPPLE_RUNS = 9f
    }
}

/** 칸을 잘게 나눠 윗면 아래에 든 부피를 잰다. 유리는 둥글어서 가운데 칸일수록 앞뒤로 길다. */
private class SandCells(top: SandTop) {
    private val heights = FloatArray(weights.size) { i ->
        val at = top.turned(xs[i], zs[i])
        at.z - top.shape(at.x)
    }

    fun filled(offset: Float): Float {
        var sum = 0f
        for (i in heights.indices) sum += weights[i] * ((offset - heights[i]) / SOFT + HALF).coerceIn(0f, 1f)
        return sum
    }

    fun offset(size: Float): Float {
        var low = heights.min() - SOFT
        var high = heights.max() + SOFT
        repeat(ROUNDS) {
            val middle = (low + high) / 2f
            if (filled(middle) < size) low = middle else high = middle
        }
        return high
    }

    private companion object {
        const val DOWN = 56
        const val ACROSS = 36
        const val ROUNDS = 18
        const val SOFT = 0.22f
        const val HALF = 0.5f

        val zs = FloatArray(DOWN * ACROSS) { -GlassShape.REACH * (it / ACROSS + HALF) / DOWN }
        val sides = FloatArray(ACROSS) { (it + HALF) * 2f / ACROSS - 1f }
        val xs = FloatArray(DOWN * ACROSS) { GlassShape.reach(-zs[it]) * sides[it % ACROSS] }
        val weights = FloatArray(DOWN * ACROSS) {
            val radius = GlassShape.reach(-zs[it])
            val side = sides[it % ACROSS]
            radius * radius * sqrt(1f - side * side)
        }
    }
}

/**
 * 아래 칸에 닿은 모래의 윤곽: 오른쪽 벽을 내려가 바닥을 지나 왼쪽 벽을 올라온다. 휘는 끝쪽을 더 촘촘히 나눈다.
 * 바로 서 있을 때는 살짝 내려다보이므로, 바닥 쪽은 앞으로 불룩한 만큼 둥글게 내려온다.
 */
private object Bulb {
    private const val SIDES = 44
    private const val FLOORS = 8
    private const val DEEP = GlassShape.REACH - SandShape.FLOOR
    private const val NEAR = 0.01f

    /** 바닥 높이에 놓인 원이 납작해 보이는 비율 ([StillScene.flatness]). */
    private const val FLAT = 0.18f

    private val depths = FloatArray(SIDES + 1) { DEEP * sin(PI.toFloat() / 2f * it / SIDES) }
    private val radii = FloatArray(SIDES + 1) { GlassShape.reach(depths[it]) }

    /** 위로 1cm 올라갈 때 벽이 벌어지는 정도. */
    private val opens = FloatArray(SIDES + 1) {
        (GlassShape.reach(max(0f, depths[it] - NEAR)) - radii[it]) / NEAR
    }

    fun turned(top: SandTop): List<SandPoint> {
        val right = edge(FLAT * top.upright)
        return right.map { top.turned(it.x, it.z) } + right.reversed().map { top.turned(-it.x, it.z) }
    }

    /** 높이마다 놓인 원들을 [flat] 만큼 눌러 겹쳤을 때의 바깥선. 벽이 많이 벌어진 데일수록 원의 앞쪽이 윤곽이 된다. */
    private fun edge(flat: Float): List<SandPoint> = buildList {
        for (i in 0..SIDES) {
            val front = (flat * opens[i]).coerceIn(0f, 1f)
            add(ring(i, front, flat))
            if (front >= 1f) return@buildList
        }
        val last = flat * opens[SIDES]
        for (step in 1..FLOORS) add(ring(SIDES, last + (1f - last) * step / FLOORS, flat))
    }

    /** [i] 높이의 원에서 옆(0)과 앞(1) 사이의 자리. */
    private fun ring(i: Int, front: Float, flat: Float) =
        SandPoint(radii[i] * sqrt(max(0f, 1f - front * front)), -depths[i] - radii[i] * flat * front)
}

private const val TOP_STEPS = 28
private const val CROSSING_ROUNDS = 12

/** 유리 속에서 윗면 아래에 남는 부분. 모래가 없으면 null. */
private fun cut(top: SandTop, offset: Float): SandBody? {
    val glass = Bulb.turned(top)
    val under = { at: SandPoint -> at.z <= offset + top.shape(at.x) }
    val inside = glass.map(under)
    val start = afterLongestGap(inside) ?: return null
    val wall = buildList {
        glass.indices.forEach { step ->
            val i = (start + step) % glass.size
            val before = (i + glass.size - 1) % glass.size
            if (inside[i] != inside[before]) add(crossing(glass[before], glass[i], under))
            if (inside[i]) add(glass[i])
        }
    }
    val from = wall.last()
    val to = wall.first()
    val between = (1 until TOP_STEPS).map { from.x + (to.x - from.x) * it / TOP_STEPS }
        .map { SandPoint(it, offset + top.shape(it)) }
    val whole = listOf(from) + between + to
    return SandBody(wall + between, if (from.x <= to.x) whole else whole.reversed(), depth(top, from, to))
}

/** 유리 밖으로 나가 있는 가장 긴 구간이 모래의 윗면이다. 그 바로 뒤의 자리. */
private fun afterLongestGap(inside: List<Boolean>): Int? {
    val entries = inside.indices.filter { inside[it] && !inside[(it + inside.size - 1) % inside.size] }
    return entries.maxByOrNull { entry ->
        (1..inside.size).first { inside[(entry + inside.size - it) % inside.size] }
    }
}

private fun crossing(a: SandPoint, b: SandPoint, under: (SandPoint) -> Boolean): SandPoint {
    val first = under(a)
    var low = 0f
    var high = 1f
    var at = a
    repeat(CROSSING_ROUNDS) {
        val middle = (low + high) / 2f
        at = SandPoint(a.x + (b.x - a.x) * middle, a.z + (b.z - a.z) * middle)
        if (under(at) == first) low = middle else high = middle
    }
    return at
}

/** 윗면 가운데에서 유리 앞벽까지. */
private fun depth(top: SandTop, a: SandPoint, b: SandPoint): Float {
    val middle = top.unturned((a.x + b.x) / 2f, (a.z + b.z) / 2f)
    val radius = GlassShape.reach(abs(middle.z).coerceAtMost(GlassShape.REACH))
    val inGlass = sqrt(max(0f, radius * radius - middle.x * middle.x))
    return min(inGlass, hypot(b.x - a.x, b.z - a.z) / 2f)
}

private fun Float.radians(): Float = this * PI.toFloat() / HALF_TURN
