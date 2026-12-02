package com.habittracker.bitra.core.jarscene

// 햅틱·소리는 새 구슬이 떨어진 직후에만 낸다. 위치 보정 방식이라 쌓인 무더기도 정지할 때까지 충돌 이벤트를
// 계속 만들고(50알 기준 구슬 한 알에 약 6만 건, 세기도 낙하 충격과 겹친다), 세기만으로는 걸러지지 않는다.
private const val DROP_WINDOW_STEPS = 30 // 0.5초
private const val MAX_PER_DROP = 2 // 첫 충돌 + 한 번 튀김

// 기울여서 무더기가 깨어나면 1초 동안 최대 4번, 최소 0.1초 간격으로만 낸다 (굴러가는 느낌만 주고 폭주하지 않게)
private const val TILT_WINDOW_STEPS = 60
private const val MAX_PER_TILT = 4
private const val TILT_GAP_STEPS = 6

/** 어떤 충돌에 햅틱·소리를 낼지 정한다. 물리 스텝 수로 시간을 잰다 (60스텝 = 1초). */
internal class ImpactFeedbackGate {
    private var stepsSinceDrop = DROP_WINDOW_STEPS + 1
    private var dropCount = 0
    private var stepsSinceTilt = TILT_WINDOW_STEPS + 1
    private var tiltCount = 0
    private var lastTiltStep = 0

    fun onDrop() {
        stepsSinceDrop = 0
        dropCount = 0
    }

    fun onTiltWake() {
        stepsSinceTilt = 0
        tiltCount = 0
    }

    fun onStep() {
        if (stepsSinceDrop <= DROP_WINDOW_STEPS) stepsSinceDrop++
        if (stepsSinceTilt <= TILT_WINDOW_STEPS) stepsSinceTilt++
    }

    /** 이번 프레임의 가장 센 충돌을 내보내도 되면 true (그리고 횟수를 센다). */
    fun allows(): Boolean = allowsAfterDrop() || allowsAfterTilt()

    private fun allowsAfterDrop(): Boolean {
        val allowed = stepsSinceDrop <= DROP_WINDOW_STEPS && dropCount < MAX_PER_DROP
        if (allowed) dropCount++
        return allowed
    }

    private fun allowsAfterTilt(): Boolean {
        val inWindow = stepsSinceTilt <= TILT_WINDOW_STEPS && tiltCount < MAX_PER_TILT
        val spaced = tiltCount == 0 || stepsSinceTilt - lastTiltStep >= TILT_GAP_STEPS
        val allowed = inWindow && spaced
        if (allowed) {
            tiltCount++
            lastTiltStep = stepsSinceTilt
        }
        return allowed
    }
}
