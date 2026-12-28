package com.habittracker.bitra.core.physics

/**
 * 시뮬레이션 파라미터. 단위는 SI (m, s, m/s²).
 *
 * @property timeStep [BeadWorld.step] 한 번이 진행하는 시간. 고정값이다 (PHY-02).
 * @property substeps 한 스텝을 몇 번으로 나눠 적분할지. 클수록 빠른 구슬이 벽을 뚫지 않는다.
 * @property solverIterations 서브스텝마다 충돌 해소를 반복하는 횟수. 클수록 구슬 무더기가 덜 파고든다.
 * @property damping 서브스텝마다 속도에서 빼는 비율 (공기 저항 + 수치 안정화).
 * @property restitution 충돌 시 법선 방향 속도가 튕겨 나가는 비율 (0 = 안 튐, 1 = 완전 탄성).
 * @property beadRestitution 떨어진 구슬이 쌓인 구슬에 부딪혔을 때 튕겨 나가는 비율. 0 이면 닿는 순간 멎는다.
 *   더미는 무거워 밀리지 않는 것으로 보고, 나중에 들어온 구슬만 튕긴다.
 * @property openMouth 위에서 들어오는 구슬을 입구의 보이지 않는 뚜껑이 막지 않는다. 올라가던 구슬은 늘 막는다 (PHY-05).
 * @property friction 벽·바닥 접촉 시 접선 방향 속도를 잃는 비율.
 * @property sleepWindowSteps 이 스텝 수 동안의 이동 거리로 정지 여부를 판단한다.
 * @property sleepDistance 판단 구간 동안 모든 구슬의 이동 거리가 이 값 이하면 시뮬레이션을 재운다.
 * @property impactSpeed 법선 방향 접근 속력이 이 값(m/s)을 넘는 충돌만 [ImpactEvent]로 내보낸다.
 *   쉬고 있는 접촉은 중력 때문에 매 서브스텝 약 0.02m/s로 맞닿으므로 그보다 충분히 커야 한다.
 * @property maxAwakeSteps 마지막으로 깨어난 뒤 이 스텝 수가 지나면 움직임과 상관없이 재운다.
 *   무더기가 아주 느리게 계속 밀리는 배치에서도 반드시 멈추게 하는 안전장치다.
 * @property maxTiltDegrees 중력 방향이 수직에서 기울 수 있는 최대 각도. 기기를 뒤집어도 이 이상 기울지 않는다.
 * @property tiltWakeDegrees 중력 방향이 이 각도 이상 바뀌어야 잠든 무더기를 깨운다 (손 떨림으로 계속 깨지 않게).
 */
/** 이보다 크게 기울이면 입구 쪽 구슬이 뚜껑(보이지 않는 천장)에 닿기 시작한다. */
const val MAX_SAFE_TILT = 45f

data class PhysicsConfig(
    val gravity: Float = 9.81f,
    val timeStep: Float = 1f / FRAMES_PER_SECOND,
    val substeps: Int = 8,
    val solverIterations: Int = 2,
    val damping: Float = 0.004f,
    val restitution: Float = 0.3f,
    val beadRestitution: Float = 0f,
    val openMouth: Boolean = false,
    val friction: Float = 0.2f,
    val sleepWindowSteps: Int = 30,
    val sleepDistance: Float = 0.0003f,
    val maxAwakeSteps: Int = 480,
    val impactSpeed: Float = 0.15f,
    val maxTiltDegrees: Float = 30f,
    val tiltWakeDegrees: Float = 1.5f,
) {
    init {
        require(timeStep > 0f) { "timeStep must be positive: $timeStep" }
        require(substeps > 0) { "substeps must be positive: $substeps" }
        require(solverIterations > 0) { "solverIterations must be positive: $solverIterations" }
        require(sleepWindowSteps > 0) { "sleepWindowSteps must be positive: $sleepWindowSteps" }
        require(maxAwakeSteps >= sleepWindowSteps) { "maxAwakeSteps must be >= sleepWindowSteps" }
        require(maxTiltDegrees in 0f..MAX_SAFE_TILT) { "maxTiltDegrees must be in 0..$MAX_SAFE_TILT: $maxTiltDegrees" }
    }

    internal val subStep: Float get() = timeStep / substeps

    companion object {
        private const val FRAMES_PER_SECOND = 60f

        /**
         * 화면에서 눈으로 보는 낙하 (2026-12-28). 입구 위에서 들어와 유리와 구슬에 두세 번 튕긴 뒤 멎는다.
         * 화면 밖에서 더미를 쌓을 때는 기본값을 써서, 멈춘 병의 모양은 이전과 같다.
         */
        val Watched = PhysicsConfig(restitution = 0.5f, beadRestitution = 0.45f, friction = 0.1f, openMouth = true)
    }
}
