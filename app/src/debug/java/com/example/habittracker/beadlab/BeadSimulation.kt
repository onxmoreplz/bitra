package com.example.habittracker.beadlab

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
import com.example.habittracker.core.physics.BeadWorld
import com.example.habittracker.core.physics.ImpactEvent
import com.example.habittracker.core.physics.PhysicsConfig
import com.example.habittracker.core.physics.Vec3
import kotlinx.coroutines.channels.Channel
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
private const val DARK_BEAD_RATIO = 72
private const val PERCENT = 100
private const val HASH_MULTIPLIER = -0x61c88647

/**
 * Bead Lab용 시뮬레이션 상태 홀더. [BeadWorld] 를 Compose 프레임 루프에 연결한다.
 *
 * - 고정 타임스텝 누적: 프레임 간격은 기기마다 다르므로(60/90/120Hz) 경과 시간을 모아
 *   [PhysicsConfig.timeStep] 단위로 [BeadWorld.step] 을 호출한다 (PHY-02).
 * - [frame] 은 Draw 단계에서만 읽는다 (CMP-03). 값이 바뀌면 리컴포지션 없이 다시 그리기만 일어난다.
 * - 무더기가 잠들면(PHY-04) 프레임 요청 자체를 멈추고, 구슬을 넣을 때까지 기다린다.
 *   잠든 동안에는 화면을 다시 그리지 않으므로 배터리를 쓰지 않는다.
 */
@Stable
internal class BeadSimulation(private val config: PhysicsConfig = PhysicsConfig()) {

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

    /** 최근 [STATS_EVERY_FRAMES] 프레임 동안 물리 계산에 쓴 평균 시간 (ms). */
    var averageStepMillis by mutableFloatStateOf(0f)
        private set

    private val random = Random(RANDOM_SEED)
    private val wakeSignal = Channel<Unit>(Channel.CONFLATED)
    private var queuedDrops = 0
    private var stepsUntilNextDrop = 0

    fun drop(count: Int = 1) {
        queuedDrops += count
        wakeSignal.trySend(Unit)
    }

    fun undo() {
        if (world.beadCount == 0) return
        world.removeLastBead()
        refreshCounters()
        wakeSignal.trySend(Unit)
    }

    fun reset() {
        world = BeadWorld.tumbler(config)
        queuedDrops = 0
        refreshCounters()
        frame++
    }

    /** 화면이 떠 있는 동안 실행되는 프레임 루프. [onImpact] 는 프레임당 가장 센 충돌 하나로 호출된다. */
    suspend fun run(onImpact: (ImpactEvent) -> Unit) {
        while (true) {
            if (world.isSettled() && queuedDrops == 0) wakeSignal.receive()
            runUntilAsleep(onImpact)
        }
    }

    private suspend fun runUntilAsleep(onImpact: (ImpactEvent) -> Unit) {
        var lastFrameNanos = -1L
        var accumulatedSeconds = 0f
        var statsNanos = 0L
        var statsFrames = 0
        while (!world.isSettled() || queuedDrops > 0) {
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
                    accumulatedSeconds -= config.timeStep
                }
                statsNanos += System.nanoTime() - started
                statsFrames++
                world.drainImpacts().maxByOrNull { it.speed }?.let(onImpact)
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

    private fun dropQueuedBead() {
        if (queuedDrops == 0) return
        if (stepsUntilNextDrop > 0) {
            stepsUntilNextDrop--
            return
        }
        if (world.beadCount < world.capacity) world.addBead(spawnPoint(), Vec3(0f, DROP_SPEED, 0f))
        queuedDrops--
        stepsUntilNextDrop = STEPS_BETWEEN_QUEUED_DROPS
    }

    private fun spawnPoint(): Vec3 {
        val jar = world.jar
        val angle = random.nextFloat() * 2f * Math.PI.toFloat()
        val radius = random.nextFloat() * jar.innerRadiusAt(jar.height) * SPAWN_SPREAD
        return Vec3(radius * cos(angle), jar.height + SPAWN_HEIGHT_ABOVE_RIM, radius * sin(angle))
    }

    private fun refreshCounters() {
        beadCount = world.beadCount
        settled = world.isSettled() && queuedDrops == 0
    }
}

@Composable
internal fun rememberBeadSimulation(onImpact: (ImpactEvent) -> Unit): BeadSimulation {
    val simulation = remember { BeadSimulation() }
    val currentOnImpact by rememberUpdatedState(onImpact)
    LaunchedEffect(simulation) {
        simulation.run { currentOnImpact(it) }
    }
    return simulation
}

/** 구슬마다 고정된 색 (인덱스 해시로 약 72%는 검정, 나머지는 흰색). 영상 속 구슬 비율. */
internal fun isDarkBead(index: Int): Boolean = ((index * HASH_MULTIPLIER) ushr 1) % PERCENT < DARK_BEAD_RATIO
