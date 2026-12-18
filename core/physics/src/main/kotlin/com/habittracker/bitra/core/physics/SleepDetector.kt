package com.habittracker.bitra.core.physics

/**
 * 무더기가 멈췄는지 판단해 시뮬레이션을 재운다.
 *
 * 위치 보정 방식의 특성상 쉬고 있는 무더기도 아주 천천히(초당 0.1mm 수준) 밀린다.
 * 재우지 않으면 화면을 오래 켜둘수록 구슬이 움직이고, 계속 계산하느라 배터리도 쓴다.
 *
 * 순간 속력이 아니라 [PhysicsConfig.sleepWindowSteps] 동안의 이동 거리로 판단한다.
 * 쉬고 있는 구슬도 중력과 접촉 보정이 서브스텝마다 맞서면서 겉보기 속력(수 cm/s)이 남기 때문이다.
 * 그래도 멈추지 않는 배치를 위해 [PhysicsConfig.maxAwakeSteps]가 지나면 강제로 재운다.
 */
internal class SleepDetector(
    private val state: BeadState,
    private val config: PhysicsConfig,
) {
    private val anchorX = FloatArray(state.capacity)
    private val anchorY = FloatArray(state.capacity)
    private val anchorZ = FloatArray(state.capacity)
    private var stepsSinceAnchor = 0
    private var stepsAwake = 0

    var asleep: Boolean = false
        private set

    fun wake() {
        asleep = false
        stepsSinceAnchor = 0
        stepsAwake = 0
        captureAnchor()
    }

    /** 이미 멈춰 있던 더미를 복원했을 때, 다시 계산하지 않고 바로 재운다. */
    fun restNow() {
        captureAnchor()
        stepsSinceAnchor = 0
        asleep = true
    }

    /** 한 스텝이 끝날 때마다 호출한다. 이번 호출로 잠들었으면 true. */
    fun afterStep(): Boolean {
        stepsAwake++
        stepsSinceAnchor++
        val shouldSleep = stepsAwake >= config.maxAwakeSteps ||
            (stepsSinceAnchor >= config.sleepWindowSteps && movedLessThanSleepDistance())
        if (stepsSinceAnchor >= config.sleepWindowSteps) {
            stepsSinceAnchor = 0
            captureAnchor()
        }
        asleep = shouldSleep
        return shouldSleep
    }

    private fun movedLessThanSleepDistance(): Boolean = with(state) {
        val limitSq = config.sleepDistance * config.sleepDistance
        (0 until count).all { i ->
            val dx = x[i] - anchorX[i]
            val dy = y[i] - anchorY[i]
            val dz = z[i] - anchorZ[i]
            dx * dx + dy * dy + dz * dz <= limitSq
        }
    }

    private fun captureAnchor() = with(state) {
        x.copyInto(anchorX, endIndex = count)
        y.copyInto(anchorY, endIndex = count)
        z.copyInto(anchorZ, endIndex = count)
    }
}
