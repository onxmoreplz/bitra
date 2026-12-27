package com.habittracker.bitra.feature.hourglass

import androidx.compose.animation.core.CubicBezierEasing
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/**
 * 뒤집는 동안의 한 순간. [turned] 는 유리가 시계 방향으로 돈 각도, [left] 와 [right] 는 윗면 왼쪽·오른쪽 비탈이
 * 오른쪽으로 내려가는 각도다. [flow] 는 윗면이 흘러내리는 세기(0~1), [speed] 는 유리가 도는 빠르기(0~1)다.
 */
internal data class SlideMoment(
    val turned: Float,
    val left: Float,
    val right: Float,
    val flow: Float = 0f,
    val speed: Float = 0f,
)

/**
 * 뒤집는 동안 모래 윗면이 기우는 정도를 시간에 따라 푼 것 (2026-12-27, 모양 두 개를 겹쳐 바꾸던 것을 바꿈).
 * 모래는 유리에 실려 함께 기울다가, 스스로 버티는 각도([REPOSE])를 넘으면 넘은 만큼 빠르게 흘러내린다.
 * 그래서 도는 동안에는 윗면이 유리보다 늦게 따라오고, 유리가 멈춘 뒤에도 잠깐 더 흘러 평평해진다.
 */
internal object SandSlide {
    /** 유리가 돌기 시작해서 모래가 다 가라앉을 때까지. */
    const val MILLIS = 1_960

    val Resting = SlideMoment(turned = 0f, left = -SandShape.HEAP_DEGREES, right = SandShape.HEAP_DEGREES)
    val Held = SlideMoment(turned = HALF_TURN, left = 0f, right = 0f)

    private const val TURN_MILLIS = 1_500f
    private const val STEPS = 196
    private const val STEP_SECONDS = MILLIS / 1_000f / STEPS
    private const val ROUNDS = 4

    /** 모래가 버티는 각도와, 넘은 각도가 1초에 줄어드는 빠르기. */
    private const val REPOSE = 37f
    private const val SLIDES = 17f
    private const val SOFT = 2f

    /** 유리가 거의 멈출 무렵부터 윗면이 평평해지는 동안 (초). */
    private const val LEVELS_FROM = 1.08f
    private const val LEVELS_FOR = 0.76f
    private const val LEVELS_AT_LAST = 0.15f
    private const val FULL_FLOW = 14f
    private const val FASTEST = 2.6f

    private val easing = CubicBezierEasing(0.45f, 0f, 0.35f, 1f)
    private val moments = solve()

    /** [progress] 는 [MILLIS] 동안 고르게 0 에서 1 이 된다. */
    fun at(progress: Float): SlideMoment {
        val at = progress.coerceIn(0f, 1f) * STEPS
        val i = min(at.toInt(), STEPS - 1)
        val a = moments[i]
        val b = moments[i + 1]
        val part = at - i
        return SlideMoment(
            turned = mix(a.turned, b.turned, part),
            left = mix(a.left, b.left, part),
            right = mix(a.right, b.right, part),
            flow = mix(a.flow, b.flow, part),
            speed = mix(a.speed, b.speed, part),
        )
    }

    private fun solve(): List<SlideMoment> = buildList {
        add(Resting)
        for (i in 1 until STEPS) {
            val before = last()
            val turned = HALF_TURN * easing.transform(min(1f, i * MILLIS / TURN_MILLIS / STEPS))
            val levelling = ((i * STEP_SECONDS - LEVELS_FROM) / LEVELS_FOR).coerceIn(0f, 1f)
            val holds = REPOSE * (1f - smooth(levelling))
            val rest = 1f - LEVELS_AT_LAST * levelling * levelling * levelling
            val carried = turned - before.turned
            val left = slide(before.left, carried, holds) * rest
            val right = slide(before.right, carried, holds) * rest
            add(
                SlideMoment(
                    turned = turned,
                    left = left,
                    right = right,
                    flow = (max(0f, (left + right) / 2f - holds) / FULL_FLOW).coerceAtMost(1f),
                    speed = (carried / FASTEST).coerceAtMost(1f),
                ),
            )
        }
        add(Held)
    }

    /** 유리에 실려 [carried] 만큼 기운 비탈에서, 버티는 각도 [holds] 를 넘은 만큼 흘러내린다. */
    private fun slide(angle: Float, carried: Float, holds: Float): Float {
        var now = angle
        repeat(ROUNDS) {
            val over = SOFT * ln(1f + exp((now - holds) / SOFT))
            // 평평해지면 더 흐를 데가 없다
            val room = (now / SOFT).coerceIn(0f, 1f)
            now += (carried - SLIDES * over * room * STEP_SECONDS) / ROUNDS
        }
        return now
    }

    private fun smooth(x: Float): Float = x * x * (SMOOTH_TOP - 2f * x)

    private fun mix(a: Float, b: Float, part: Float): Float = a + (b - a) * part

    private const val SMOOTH_TOP = 3f
}

internal const val HALF_TURN = 180f
