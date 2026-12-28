package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.physics.ImpactEvent

/** 떨어진 뒤 이 스텝 안의 충돌만 센다 (1초). 그 뒤에 더미가 자리를 잡으며 스치는 것은 조용하다. */
private const val DROP_WINDOW_STEPS = 60

/** 첫 충돌, 튕김 두세 번, 옆 구슬에 기대는 소리까지. */
private const val MAX_HITS_PER_BEAD = 5

/** 화면 시간으로 약 55ms. 한 번 부딪혀 두 면에 거의 함께 닿은 것이 겹쳐 뭉개지지 않게 한다. */
private const val MIN_STEPS_BETWEEN_HITS = 2
private const val MIN_SPEED = 0.2f

/** 떨어지는 구슬이 낸 충돌 하나. [bead] 는 떨어뜨린 구슬이다. */
internal class FallingImpact(val bead: Int, val speed: Float, val surface: ImpactEvent.Surface, val isFirst: Boolean)

/**
 * 어떤 충돌에 햅틱·소리를 낼지 정한다. 물리 스텝 수로 시간을 잰다 (60스텝 = 물리 시간 1초).
 *
 * 방금 떨어뜨린 구슬이 부딪힌 것만 고른다 (2026-12-28). 위치 보정 방식이라 쌓인 더미도 멈출 때까지 충돌 이벤트를
 * 수천 건 만든다. 전에는 그 가운데 가장 센 것을 골라, 구슬이 닿기도 전에 더미가 낸 이벤트로 소리가 날 수 있었다.
 */
internal class ImpactFeedbackGate(capacity: Int) {
    private val sinceDrop = IntArray(capacity) { DROP_WINDOW_STEPS + 1 }
    private val sinceHit = IntArray(capacity)
    private val hits = IntArray(capacity)

    fun onDrop(bead: Int) {
        sinceDrop[bead] = 0
        sinceHit[bead] = MIN_STEPS_BETWEEN_HITS
        hits[bead] = 0
    }

    fun onStep() {
        for (bead in sinceDrop.indices) {
            if (sinceDrop[bead] <= DROP_WINDOW_STEPS) {
                sinceDrop[bead]++
                sinceHit[bead]++
            }
        }
    }

    /** 이번 프레임의 충돌 가운데 떨어지는 구슬이 낸 가장 센 하나. 낼 것이 없으면 null. */
    fun pick(impacts: List<ImpactEvent>): FallingImpact? {
        val strongest = impacts.filter { it.speed >= MIN_SPEED && fallingBeadOf(it) != ImpactEvent.NONE }
            .maxByOrNull { it.speed } ?: return null
        val bead = fallingBeadOf(strongest)
        hits[bead]++
        sinceHit[bead] = 0
        return FallingImpact(bead, strongest.speed, strongest.surface, isFirst = hits[bead] == 1)
    }

    /** 둘 다 떨어지는 중이면 나중에 떨어뜨린 쪽. */
    private fun fallingBeadOf(impact: ImpactEvent): Int =
        maxOf(impact.beadIndex.ifFalling(), impact.otherIndex.ifFalling())

    private fun Int.ifFalling(): Int {
        val falling = this != ImpactEvent.NONE && sinceDrop[this] <= DROP_WINDOW_STEPS &&
            sinceHit[this] >= MIN_STEPS_BETWEEN_HITS && hits[this] < MAX_HITS_PER_BEAD
        return if (falling) this else ImpactEvent.NONE
    }
}
