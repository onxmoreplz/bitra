package com.habittracker.bitra.core.jarscene

// 햅틱·소리는 새 구슬이 떨어진 직후에만 낸다. 위치 보정 방식이라 쌓인 무더기도 정지할 때까지 충돌 이벤트를
// 계속 만들고(50알 기준 구슬 한 알에 약 6만 건, 세기도 낙하 충격과 겹친다), 세기만으로는 걸러지지 않는다.
private const val DROP_WINDOW_STEPS = 30 // 0.5초
private const val MAX_PER_DROP = 2 // 첫 충돌 + 한 번 튀김

/** 어떤 충돌에 햅틱·소리를 낼지 정한다. 물리 스텝 수로 시간을 잰다 (60스텝 = 1초). */
internal class ImpactFeedbackGate {
    private var stepsSinceDrop = DROP_WINDOW_STEPS + 1
    private var dropCount = 0

    fun onDrop() {
        stepsSinceDrop = 0
        dropCount = 0
    }

    fun onStep() {
        if (stepsSinceDrop <= DROP_WINDOW_STEPS) stepsSinceDrop++
    }

    /** 이번 프레임의 가장 센 충돌을 내보내도 되면 true (그리고 횟수를 센다). */
    fun allows(): Boolean {
        val allowed = stepsSinceDrop <= DROP_WINDOW_STEPS && dropCount < MAX_PER_DROP
        if (allowed) dropCount++
        return allowed
    }
}
