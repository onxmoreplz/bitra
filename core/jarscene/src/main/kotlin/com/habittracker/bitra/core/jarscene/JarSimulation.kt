package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.habittracker.bitra.core.physics.BeadWorld
import com.habittracker.bitra.core.physics.ImpactEvent
import com.habittracker.bitra.core.physics.PhysicsConfig
import com.habittracker.bitra.core.physics.Vec3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val NANOS_PER_SECOND = 1_000_000_000f
private const val NANOS_PER_MILLI = 1_000_000f
private const val MAX_FRAME_GAP_SECONDS = 0.1f
private const val STATS_EVERY_FRAMES = 30
private const val STEPS_BETWEEN_QUEUED_DROPS = 6
private const val SPAWN_HEIGHT_ABOVE_RIM = 0.03f
private const val SPAWN_SPREAD = 0.4f
private const val DROP_SPEED = -0.2f
private const val RANDOM_SEED = 7

// 햅틱은 새 구슬이 떨어진 직후에만 낸다. 위치 보정 방식이라 쌓인 무더기도 정지할 때까지 충돌 이벤트를
// 계속 만들고(50알 기준 구슬 한 알에 약 6만 건, 세기도 낙하 충격과 겹친다), 세기만으로는 걸러지지 않는다.
private const val DROP_HAPTIC_WINDOW_STEPS = 30 // 0.5초
private const val MAX_HAPTICS_PER_DROP = 2 // 첫 충돌 + 한 번 튀김

// 기울여서 무더기가 깨어나면 1초 동안 최대 4번, 최소 0.1초 간격으로만 소리·진동을 낸다 (굴러가는 느낌만 주고 폭주하지 않게)
private const val TILT_FEEDBACK_WINDOW_STEPS = 60
private const val MAX_FEEDBACK_PER_TILT = 4
private const val TILT_FEEDBACK_GAP_STEPS = 6

/**
 * [BeadWorld] 를 Compose 프레임 루프에 연결하는 상태 홀더.
 *
 * - 보여야 할 구슬 수([target])만 받고, 늘면 한 알씩 떨어뜨리고, 줄면 마지막 구슬부터 빼고, 0이면 병을 비운다.
 * - 고정 타임스텝 누적: 프레임 간격은 기기마다 다르므로(60/90/120Hz) 경과 시간을 모아
 *   [PhysicsConfig.timeStep] 단위로 [BeadWorld.step] 을 호출한다 (PHY-02).
 * - [frame] 은 렌더러가 프레임마다 읽는다. Composition에서 읽지 않는다 (CMP-03).
 * - 무더기가 잠들면(PHY-04) 프레임 요청 자체를 멈추고, 수가 바뀔 때까지 기다린다.
 */
@Stable
internal class JarSimulation(
    initialBeadCount: Int,
    private val initialPositions: List<Vec3?> = emptyList(),
    private val config: PhysicsConfig = PhysicsConfig(),
) {

    /** 렌더러는 이 참조를 매 프레임 다시 읽는다. 미리 쌓기는 다른 스레드에서 새 world를 만든 뒤 통째로 바꾼다. */
    var world: BeadWorld = BeadWorld.tumbler(config)
        private set

    /** 렌더러가 매 프레임 재사용하는 위치 버퍼 (x, y, z 반복). */
    val positions = FloatArray(world.capacity * BeadWorld.AXES)

    var frame by mutableLongStateOf(0L)
        private set
    var beadCount by mutableIntStateOf(0)
        private set
    var settled by mutableStateOf(true)
        private set

    /** 최근 [STATS_EVERY_FRAMES] 프레임 동안 물리 계산에 쓴 평균 시간 (ms). Bead Lab에서 본다. */
    var averageStepMillis by mutableFloatStateOf(0f)
        private set

    private var target = initialBeadCount.coerceIn(0, world.capacity)
    private val random = Random(RANDOM_SEED)
    private val wakeSignal = Channel<Unit>(Channel.CONFLATED)
    private var stepsUntilNextDrop = 0

    /** 트레이에 채워진 슬롯(완성한 병) 수. 렌더러가 프레임마다 읽는다. */
    var filledSlots: Int = 0
        private set

    /** 완성한 병 수를 바꾼다. 바뀌면 다음 프레임에 다시 그리게 한다. */
    fun showFilledSlots(count: Int) {
        if (count == filledSlots) return
        filledSlots = count
        frame++
    }

    /** 지금 보이려는 구슬 수. 떨어지는 중인 구슬까지 포함한다. */
    val targetBeadCount: Int get() = target

    private val pendingDrops: Int get() = (target - world.beadCount).coerceAtLeast(0)

    /** 병에 [count]알이 보이게 한다. */
    fun showBeads(count: Int) {
        target = count.coerceIn(0, world.capacity)
        wakeSignal.trySend(Unit)
    }

    // prefill()이 백그라운드 스레드에서 world를 쓰는 동안에는 기울기를 받지 않는다 (같은 배열을 두 스레드가 만지지 않게)
    private var acceptsTilt = false

    /** 기기 기울기 ([TiltSensor], 메인 스레드). 방향이 충분히 바뀌어 무더기가 깨어났을 때만 루프를 깨운다. */
    fun tilt(down: Vec3) {
        if (!acceptsTilt) return
        val wasAsleep = world.isSettled()
        world.tilt(down)
        if (wasAsleep && !world.isSettled()) {
            stepsSinceTilt = 0
            tiltFeedback = 0
            wakeSignal.trySend(Unit)
        }
    }

    /**
     * 화면이 떠 있는 동안 실행되는 루프. [onImpact] 는 프레임당 가장 센 충돌 하나로,
     * [onSettle] 은 무더기가 멈출 때마다 모든 구슬 위치(담은 순서)로 호출된다.
     */
    suspend fun run(onImpact: (ImpactEvent) -> Unit, onSettle: (List<Vec3>) -> Unit) {
        prefill()
        acceptsTilt = true
        if (world.beadCount > 0) onSettle(world.positions())
        while (true) {
            removeExtraBeads()
            if (world.isSettled() && pendingDrops == 0) {
                wakeSignal.receive()
            } else {
                runUntilAsleep(onImpact)
                if (world.isSettled() && pendingDrops == 0) onSettle(world.positions())
            }
        }
    }

    /**
     * 처음 보일 구슬을 화면 밖(백그라운드 스레드)에서 쌓아 둔다.
     * 저장된 위치가 있는 구슬은 그 자리에 놓고, 없는 구슬만 떨어뜨린다 (ARCH-05).
     */
    private suspend fun prefill() {
        val count = target
        if (count == 0) return
        val filled = withContext(Dispatchers.Default) {
            BeadWorld.tumbler(config).also { fresh ->
                repeat(count) { index ->
                    val saved = initialPositions.getOrNull(index)
                    if (saved != null) {
                        fresh.addBead(saved)
                    } else {
                        fresh.addBead(spawnPoint(fresh), Vec3(0f, DROP_SPEED, 0f))
                        repeat(STEPS_BETWEEN_QUEUED_DROPS) { fresh.step() }
                    }
                }
                // 엔진이 일정 스텝 뒤 강제로 재우므로(PHY-04) 이 반복은 반드시 끝난다
                while (!fresh.isSettled()) fresh.step()
                fresh.drainImpacts()
            }
        }
        world = filled
        refreshCounters()
        frame++
    }

    /** 되돌리기면 마지막 구슬부터 빼고, 새 병이면(목표 0) 병을 비운다. */
    private fun removeExtraBeads() {
        if (world.beadCount <= target) return
        if (target == 0) {
            world = BeadWorld.tumbler(config)
        } else {
            while (world.beadCount > target) world.removeLastBead()
        }
        refreshCounters()
        frame++
    }

    private var stepsSinceDrop = DROP_HAPTIC_WINDOW_STEPS + 1
    private var dropHaptics = 0
    private var stepsSinceTilt = TILT_FEEDBACK_WINDOW_STEPS + 1
    private var tiltFeedback = 0
    private var lastTiltFeedbackStep = 0

    private suspend fun runUntilAsleep(onImpact: (ImpactEvent) -> Unit) {
        var lastFrameNanos = -1L
        var accumulatedSeconds = 0f
        var statsNanos = 0L
        var statsFrames = 0
        while ((!world.isSettled() || pendingDrops > 0) && world.beadCount <= target) {
            withFrameNanos { now ->
                if (lastFrameNanos >= 0) {
                    val elapsedSeconds = (now - lastFrameNanos) / NANOS_PER_SECOND
                    accumulatedSeconds += elapsedSeconds.coerceAtMost(MAX_FRAME_GAP_SECONDS)
                }
                lastFrameNanos = now
                val started = System.nanoTime()
                while (accumulatedSeconds >= config.timeStep) {
                    dropQueuedBead()
                    world.step()
                    if (stepsSinceDrop <= DROP_HAPTIC_WINDOW_STEPS) stepsSinceDrop++
                    if (stepsSinceTilt <= TILT_FEEDBACK_WINDOW_STEPS) stepsSinceTilt++
                    accumulatedSeconds -= config.timeStep
                }
                statsNanos += System.nanoTime() - started
                statsFrames++
                val strongest = world.drainImpacts().maxByOrNull { it.speed }
                if (strongest != null) forwardImpact(strongest, onImpact)
                if (statsFrames == STATS_EVERY_FRAMES) {
                    averageStepMillis = statsNanos / NANOS_PER_MILLI / statsFrames
                    statsNanos = 0L
                    statsFrames = 0
                }
                refreshCounters()
                frame++
            }
        }
    }

    /** 떨어진 직후(최대 2번) 또는 기울인 직후(최대 4번, 0.1초 간격)의 충돌만 햅틱·소리로 넘긴다. */
    private fun forwardImpact(impact: ImpactEvent, onImpact: (ImpactEvent) -> Unit) {
        if (stepsSinceDrop <= DROP_HAPTIC_WINDOW_STEPS && dropHaptics < MAX_HAPTICS_PER_DROP) {
            dropHaptics++
            onImpact(impact)
            return
        }
        val inTiltWindow = stepsSinceTilt <= TILT_FEEDBACK_WINDOW_STEPS && tiltFeedback < MAX_FEEDBACK_PER_TILT
        val spaced = tiltFeedback == 0 || stepsSinceTilt - lastTiltFeedbackStep >= TILT_FEEDBACK_GAP_STEPS
        if (inTiltWindow && spaced) {
            tiltFeedback++
            lastTiltFeedbackStep = stepsSinceTilt
            onImpact(impact)
        }
    }

    private fun dropQueuedBead() {
        if (pendingDrops == 0) return
        if (stepsUntilNextDrop > 0) {
            stepsUntilNextDrop--
            return
        }
        world.addBead(spawnPoint(world), Vec3(0f, DROP_SPEED, 0f))
        stepsSinceDrop = 0
        dropHaptics = 0
        stepsUntilNextDrop = STEPS_BETWEEN_QUEUED_DROPS
    }

    private fun spawnPoint(into: BeadWorld): Vec3 {
        val jar = into.jar
        val angle = random.nextFloat() * 2f * Math.PI.toFloat()
        val radius = random.nextFloat() * jar.innerRadiusAt(jar.height) * SPAWN_SPREAD
        return Vec3(radius * cos(angle), jar.height + SPAWN_HEIGHT_ABOVE_RIM, radius * sin(angle))
    }

    private fun refreshCounters() {
        beadCount = world.beadCount
        settled = world.isSettled() && pendingDrops == 0
    }
}

@Composable
internal fun rememberJarSimulation(
    initialBeadCount: Int,
    onImpact: (ImpactEvent) -> Unit,
    // 처음 한 번만 읽으므로 목록 대신 만드는 함수를 받는다 (Compose 안정성 규칙)
    initialPositions: () -> List<Vec3?> = { emptyList() },
    onSettle: (List<Vec3>) -> Unit = {},
): JarSimulation {
    val simulation = remember { JarSimulation(initialBeadCount, initialPositions()) }
    val currentOnImpact by rememberUpdatedState(onImpact)
    val currentOnSettle by rememberUpdatedState(onSettle)
    LaunchedEffect(simulation) {
        simulation.run(onImpact = { currentOnImpact(it) }, onSettle = { currentOnSettle(it) })
    }
    return simulation
}
