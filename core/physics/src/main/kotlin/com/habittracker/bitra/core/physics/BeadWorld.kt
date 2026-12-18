package com.habittracker.bitra.core.physics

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

    /**
     * 구슬들이 이미 멈춰 있던 자리라고 알고 있을 때(저장·계산해 둔 정지 위치를 복원한 뒤) 바로 재운다 (PHY-04).
     * 멈출 때까지 다시 스텝을 돌리는 비용을 아낀다. 구슬을 넣거나 빼면 다시 깨어난다.
     */
    fun restAtCurrentPositions() {
        state.freezeVelocities()
        sleep.restNow()
    }

    /** 가장 최근에 추가한 구슬을 제거한다 (되돌리기). */
    fun removeLastBead() {
        check(state.count > 0) { "jar is empty" }
        state.count--
        sleep.wake()
    }

    /**
     * 기기 기울기에 따른 중력 방향. `world.gravity.tilt(direction)` 으로 바꾼다 (PHY-05).
     * 방향이 충분히 바뀌면 잠든 무더기를 깨운다.
     */
    val gravity = GravityDirection(config) { sleep.wake() }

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
        val gx = gravity.x * gravityStep
        val gy = gravity.y * gravityStep
        val gz = gravity.z * gravityStep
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

        /**
         * 제품 기본 병: 우유병형 병 ([JarShape.vase], 2026-12-16 시안 "The Habit Jar"), 반지름 6.5mm 구슬 100알.
         * 높이:몸통 반지름은 병 그림과 같은 3.63:1 이고, 부피는 이전 물방울형 병(높이 10.85cm, 반지름 3.07cm)과 같게 해
         * 100알이 이전처럼 85% 높이쯤 찬다. 이전 병에 저장된 구슬 위치가 새 벽에 조금 걸치면 다시 열 때 물리가 안으로 밀어 넣는다.
         */
        const val TUMBLER_HEIGHT = 0.1059f
        const val TUMBLER_MAX_RADIUS = 0.0292f
        const val TUMBLER_BEAD_RADIUS = 0.0065f
        const val TUMBLER_CAPACITY = 100

        /** 구슬 30알용 작은 병. 구슬 크기는 같고 병만 낮고 좁다 (30알이면 큰 병의 100알처럼 85~90% 높이까지 찬다). */
        const val SMALL_TUMBLER_HEIGHT = 0.0722f
        const val SMALL_TUMBLER_MAX_RADIUS = 0.0199f
        const val SMALL_TUMBLER_CAPACITY = 30

        /**
         * 구슬 14알용 아주 작은 병 (2026-12-09). 30알 병을 모양 그대로 줄였다(부피 비율 14/30 의 세제곱근).
         * 구슬 크기는 같아서 가장 넓은 곳에 구슬이 2.5알쯤 들어간다. 가득 찬 높이는 TinyJarTest 가 지킨다.
         */
        const val TINY_TUMBLER_HEIGHT = 0.0578f
        const val TINY_TUMBLER_MAX_RADIUS = 0.0159f
        const val TINY_TUMBLER_CAPACITY = 14

        /**
         * [capacity] 가 [TINY_TUMBLER_CAPACITY] 이하면 아주 작은 병, [SMALL_TUMBLER_CAPACITY] 이하면 작은 병,
         * 아니면 기본 병 ([TUMBLER_CAPACITY]알).
         */
        fun tumbler(config: PhysicsConfig = PhysicsConfig(), capacity: Int = TUMBLER_CAPACITY): BeadWorld {
            val (height, maxRadius, beads) = when {
                capacity <= TINY_TUMBLER_CAPACITY ->
                    Triple(TINY_TUMBLER_HEIGHT, TINY_TUMBLER_MAX_RADIUS, TINY_TUMBLER_CAPACITY)
                capacity <= SMALL_TUMBLER_CAPACITY ->
                    Triple(SMALL_TUMBLER_HEIGHT, SMALL_TUMBLER_MAX_RADIUS, SMALL_TUMBLER_CAPACITY)
                else -> Triple(TUMBLER_HEIGHT, TUMBLER_MAX_RADIUS, TUMBLER_CAPACITY)
            }
            return BeadWorld(
                jar = JarShape.vase(height = height, maxRadius = maxRadius),
                beadRadius = TUMBLER_BEAD_RADIUS,
                capacity = beads,
                config = config,
            )
        }
    }
}
