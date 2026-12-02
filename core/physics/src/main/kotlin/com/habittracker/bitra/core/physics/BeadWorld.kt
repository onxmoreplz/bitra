package com.habittracker.bitra.core.physics

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 병 하나 안의 구슬 시뮬레이션.
 *
 * - 위치 기반 Verlet 적분: 속도를 따로 저장하지 않고 (현재 위치 - 이전 위치)로 얻는다.
 *   충돌 해소가 위치를 직접 옮기기만 하면 되어 구현이 단순하고, 구슬이 쌓인 무더기에서 안정적이다.
 * - [step]은 고정 시간만큼 진행하고, 내부에서 실제 시계를 읽지 않는다. 같은 입력이면 같은 결과 (PHY-02).
 * - 무더기가 멈추면 잠들어 계산을 멈추고, 구슬을 넣거나 빼면 깨어난다 ([SleepDetector]).
 *
 * - 임계값을 넘는 충돌은 [ImpactEvent]로 쌓아 두고 [drainImpacts]로 꺼낸다 (PHY-03).
 *
 * 역할 분담: 상태 [BeadState], 충돌 해소 [ContactSolver], 정지 판단 [SleepDetector].
 * 이 클래스는 적분과 순서 조율만 한다.
 */
class BeadWorld(
    val jar: JarShape,
    val beadRadius: Float,
    val capacity: Int,
    private val config: PhysicsConfig = PhysicsConfig(),
) {
    init {
        require(beadRadius > 0f) { "beadRadius must be positive: $beadRadius" }
        require(capacity > 0) { "capacity must be positive: $capacity" }
    }

    private val state = BeadState(capacity)
    private val contacts = ContactSolver(state, jar, beadRadius, config)
    private val sleep = SleepDetector(state, config)

    val beadCount: Int get() = state.count

    /**
     * 구슬 하나를 [position]에 [velocity]로 추가하고 인덱스를 돌려준다.
     * 저장된 구슬을 복원할 때는 정지 위치와 기본값 속도(0)로 호출한다 (ARCH-05).
     */
    fun addBead(position: Vec3, velocity: Vec3 = Vec3.ZERO): Int = with(state) {
        check(count < capacity) { "jar is full: capacity=$capacity" }
        val i = count++
        val h = config.subStep
        x[i] = position.x
        y[i] = position.y
        z[i] = position.z
        prevX[i] = position.x - velocity.x * h
        prevY[i] = position.y - velocity.y * h
        prevZ[i] = position.z - velocity.z * h
        sleep.wake()
        i
    }

    /** 가장 최근에 추가한 구슬을 제거한다 (되돌리기). */
    fun removeLastBead() {
        check(state.count > 0) { "jar is empty" }
        state.count--
        sleep.wake()
    }

    // 중력 방향 (단위 벡터). 기본은 바로 아래. 기기를 기울이면 [tilt]로 바뀐다
    private var gravityX = 0f
    private var gravityY = -1f
    private var gravityZ = 0f

    /**
     * 기기 기울기를 중력 방향으로 받는다. [direction]은 장면 좌표계에서 본 "아래" 방향이며 길이는 상관없다.
     * 수직에서 [PhysicsConfig.maxTiltDegrees] 이상은 기울지 않는다: 기기를 뒤집어도 구슬은 바닥 쪽으로 쏠릴 뿐
     * 입구로 쏟아지지 않는다. 방향이 [PhysicsConfig.tiltWakeDegrees] 이상 바뀌었을 때만 잠든 무더기를 깨운다.
     */
    fun tilt(direction: Vec3) {
        val (gx, gy, gz) = clampTilt(direction, config.maxTiltDegrees)
        val cosChange = gx * gravityX + gy * gravityY + gz * gravityZ
        if (cosChange > cos(Math.toRadians(config.tiltWakeDegrees.toDouble())).toFloat()) return
        gravityX = gx
        gravityY = gy
        gravityZ = gz
        sleep.wake()
    }

    /** [PhysicsConfig.timeStep] 만큼 시뮬레이션을 진행한다. 잠든 상태면 아무것도 하지 않는다. */
    fun step() {
        if (sleep.asleep) return
        repeat(config.substeps) {
            integrate()
            repeat(config.solverIterations) { iteration -> contacts.solve(recordImpacts = iteration == 0) }
        }
        if (sleep.afterStep()) state.freezeVelocities()
    }

    /**
     * 마지막 호출 이후 일어난 충돌을 꺼낸다 (PHY-03). 렌더 루프에서 매 프레임 호출해 햅틱·사운드에 쓴다.
     * 충돌이 없으면 빈 리스트를 돌려주며 할당하지 않는다.
     */
    fun drainImpacts(): List<ImpactEvent> = contacts.drainImpacts()

    /** 무더기가 멈춰 시뮬레이션이 잠들었으면 true. 이때의 위치를 저장하면 된다 (ARCH-05). */
    fun isSettled(): Boolean = sleep.asleep

    fun positionOf(index: Int): Vec3 = with(state) {
        require(index in 0 until count) { "index out of range: $index" }
        Vec3(x[index], y[index], z[index])
    }

    fun positions(): List<Vec3> = List(state.count) { positionOf(it) }

    /**
     * 모든 구슬 위치를 [out]에 x, y, z 순서로 이어 붙여 복사한다 (out 길이 >= beadCount * 3).
     * 렌더 루프에서 매 프레임 [Vec3] 를 구슬 수만큼 만들지 않기 위한 할당 없는 접근자다.
     */
    fun copyPositionsInto(out: FloatArray) = with(state) {
        require(out.size >= count * AXES) { "out too small: ${out.size} < ${count * AXES}" }
        for (i in 0 until count) {
            out[i * AXES] = x[i]
            out[i * AXES + 1] = y[i]
            out[i * AXES + 2] = z[i]
        }
    }

    /** 구슬 [index]의 현재 속력 (m/s). */
    fun speedOf(index: Int): Float = with(state) {
        require(index in 0 until count) { "index out of range: $index" }
        val vx = x[index] - prevX[index]
        val vy = y[index] - prevY[index]
        val vz = z[index] - prevZ[index]
        sqrt(vx * vx + vy * vy + vz * vz) / config.subStep
    }

    private fun integrate() = with(state) {
        val keep = 1f - config.damping
        val h = config.subStep
        val gravityStep = config.gravity * h * h
        val gx = gravityX * gravityStep
        val gy = gravityY * gravityStep
        val gz = gravityZ * gravityStep
        for (i in 0 until count) {
            val vx = (x[i] - prevX[i]) * keep
            val vy = (y[i] - prevY[i]) * keep
            val vz = (z[i] - prevZ[i]) * keep
            prevX[i] = x[i]
            prevY[i] = y[i]
            prevZ[i] = z[i]
            x[i] += vx + gx
            y[i] += vy + gy
            z[i] += vz + gz
        }
    }

    companion object {
        /** [copyPositionsInto] 에서 구슬 하나가 차지하는 칸 수 (x, y, z). */
        const val AXES = 3

        /** 제품 기본 병: 높이 8.5cm 배럴형 텀블러, 반지름 6.5mm 구슬 100알 (100알이면 약 85~90% 높이까지 찬다). */
        const val TUMBLER_HEIGHT = 0.12f
        const val TUMBLER_BASE_RADIUS = 0.026f
        const val TUMBLER_BEAD_RADIUS = 0.0065f
        const val TUMBLER_CAPACITY = 100

        fun tumbler(config: PhysicsConfig = PhysicsConfig()): BeadWorld = BeadWorld(
            jar = JarShape.barrel(height = TUMBLER_HEIGHT, baseRadius = TUMBLER_BASE_RADIUS),
            beadRadius = TUMBLER_BEAD_RADIUS,
            capacity = TUMBLER_CAPACITY,
            config = config,
        )
    }
}

/**
 * 중력 방향을 정규화하고 수직(아래)에서 [maxDegrees] 이내로 자른다.
 * 거꾸로 뒤집혔거나 수평 성분이 없으면 기울어진 쪽 방향만 남기고 각도는 최대값으로 둔다.
 */
internal fun clampTilt(direction: Vec3, maxDegrees: Float): Triple<Float, Float, Float> {
    val horizontal = sqrt(direction.x * direction.x + direction.z * direction.z)
    val length = sqrt(horizontal * horizontal + direction.y * direction.y)
    if (length < TILT_EPSILON || horizontal < TILT_EPSILON) return Triple(0f, -1f, 0f)
    val down = -direction.y / length
    val maxRadians = Math.toRadians(maxDegrees.toDouble())
    val angle = acos(down.coerceIn(-1f, 1f).toDouble()).coerceAtMost(maxRadians)
    val side = sin(angle).toFloat() / horizontal
    return Triple(direction.x * side, -cos(angle).toFloat(), direction.z * side)
}

private const val TILT_EPSILON = 1e-6f
