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
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.physics.BeadWorld
import com.habittracker.bitra.core.physics.PhysicsConfig
import com.habittracker.bitra.core.physics.Vec3
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val NANOS_PER_SECOND = 1_000_000_000f
private const val NANOS_PER_MILLI = 1_000_000f
private const val MAX_FRAME_GAP_SECONDS = 0.1f

/**
 * 물리 시간을 실제 시간보다 느리게 흘린다 (2026-12-09, 차분한 느낌). 1보다 작을수록 구슬이 천천히 떨어진다.
 * 물리 엔진(고정 타임스텝)은 건드리지 않고 한 프레임에 몇 스텝을 돌릴지만 줄인다 (PHY-02).
 */
private const val TIME_SCALE = 0.6f
private const val STATS_EVERY_FRAMES = 30
private const val STEPS_BETWEEN_QUEUED_DROPS = 6
private const val SPAWN_HEIGHT_ABOVE_RIM = 0.03f

/** 눈앞에서 떨어뜨리는 구슬이 입구 위에서 나타나는 높이 (병 높이에 대한 비율). 작은 병에서도 장면 위로 넘치지 않는다. */
internal const val WATCHED_SPAWN_RISE = 0.28f
private const val SPAWN_SPREAD = 0.4f
private const val DROP_SPEED = -0.2f
private const val RANDOM_SEED = 7
private const val LID_CLOSE_MILLIS = 520f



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
    private val config: PhysicsConfig = PhysicsConfig.Watched,
    private val capacity: Int = BeadWorld.TUMBLER_CAPACITY,
) {

    /** 렌더러는 이 참조를 매 프레임 다시 읽는다. 미리 쌓기는 다른 스레드에서 새 world를 만든 뒤 통째로 바꾼다. */
    var world: BeadWorld = BeadWorld.tumbler(config, capacity)
        private set

    /** 렌더러가 매 프레임 재사용하는 위치 버퍼 (x, y, z 반복). */
    val positions = FloatArray(world.capacity * BeadWorld.AXES)

    /**
     * 마지막 물리 스텝 직전의 위치. 화면은 이 위치와 현재 위치 사이를 [renderAlpha] 로 섞어 그린다 (2026-12-10).
     * 물리는 고정 타임스텝이고 느리게 흘리므로(TIME_SCALE) 프레임마다 스텝 수가 0·1로 들쭉날쭉해 구슬이 뚝뚝 끊겨 보였다.
     */
    val previousPositions = FloatArray(world.capacity * BeadWorld.AXES)

    /** 0~1. 1이면 현재 위치 그대로. 렌더러가 그리기 단계에서 읽는다 (CMP-03). */
    var renderAlpha: Float = 1f
        private set

    var frame by mutableLongStateOf(0L)
        private set
    var beadCount by mutableIntStateOf(0)
        private set
    var settled by mutableStateOf(true)
        private set

    /** 최근 [STATS_EVERY_FRAMES] 프레임 동안 물리 계산에 쓴 평균 시간 (ms).. */
    var averageStepMillis by mutableFloatStateOf(0f)
        private set

    private var target = initialBeadCount.coerceIn(0, world.capacity)
    private val random = Random(RANDOM_SEED)
    private val wakeSignal = Channel<Unit>(Channel.CONFLATED)
    private var stepsUntilNextDrop = 0

    /** 마개가 닫힌 정도: 0 은 열림, 1 은 완전히 닫힘. 렌더러가 그리기 단계에서 읽는다. */
    var lidProgress by mutableFloatStateOf(0f)
        private set

    /** 병에 마개가 조금이라도 보인다. */
    val lidShown: Boolean get() = lidProgress > 0f

    /** 마개를 애니메이션 없이 바로 얹거나 뗀다. 바뀌면 다음 프레임에 다시 그리게 한다. */
    fun showLid(shown: Boolean) {
        val target = if (shown) 1f else 0f
        if (target == lidProgress) return
        lidProgress = target
        frame++
    }

    /** 마개를 위에서 내려 닫는다 (2026-12-13, 뚝 나타나던 것을 부드럽게). 프레임 시계를 따라 [LID_CLOSE_MILLIS] 동안 진행한다. */
    suspend fun closeLid() {
        if (lidProgress >= 1f) return
        var start = -1L
        while (lidProgress < 1f) {
            val now = withFrameNanos { it }
            if (start < 0L) start = now
            lidProgress = ((now - start) / NANOS_PER_MILLI / LID_CLOSE_MILLIS).coerceIn(0f, 1f)
        }
        frame++
    }

    /**
     * 이 화면에서 방금 담은(위에서 떨어뜨린) 구슬의 번호. 없으면 -1. 처음 쌓아 둔 구슬은 해당하지 않는다.
     * 렌더러가 그리기 단계에서 읽고, 바뀔 때는 프레임이 함께 오른다.
     */
    var latestDropped: Int = -1
        private set

    /** 지금 보이려는 구슬 수. 떨어지는 중인 구슬까지 포함한다. */
    val targetBeadCount: Int get() = target

    private val pendingDrops: Int get() = (target - world.beadCount).coerceAtLeast(0)

    /** 병에 [count]알이 보이게 한다. */
    fun showBeads(count: Int) {
        target = count.coerceIn(0, world.capacity)
        wakeSignal.trySend(Unit)
    }

    /**
     * 화면이 떠 있는 동안 실행되는 루프. [onImpact] 는 방금 떨어뜨린 구슬이 부딪힐 때마다,
     * [onSettle] 은 무더기가 멈출 때마다 모든 구슬 위치(담은 순서)로 호출된다.
     */
    suspend fun run(onImpact: (BeadHit) -> Unit, onSettle: (List<Vec3>) -> Unit) {
        prefill()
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
        // 같은 더미를 이미 한 번 계산했으면 물리를 다시 돌리지 않고 바로 놓는다 (2026-12-18)
        // 더미는 기본 물리로 쌓고, 화면에서 떨어뜨리는 구슬만 [PhysicsConfig.Watched] 로 튕긴다 (2026-12-28)
        val pile = PhysicsConfig()
        val resting = SettledWorlds.positions(pile, capacity, count, initialPositions)
            ?: withContext(Dispatchers.Default) {
                SettledWorlds.compute(pile, capacity, count, initialPositions, random).positions()
            }
        world = asleepWorld(config, capacity, resting)
        refreshCounters()
        frame++
    }

    /** 되돌리기면 마지막 구슬부터 빼고, 새 병이면(목표 0) 병을 비운다. */
    private fun removeExtraBeads() {
        if (world.beadCount <= target) return
        if (target == 0) {
            world = BeadWorld.tumbler(config, capacity)
        } else {
            while (world.beadCount > target) world.removeLastBead()
        }
        if (latestDropped >= world.beadCount) latestDropped = -1
        refreshCounters()
        frame++
    }

    private val feedback = ImpactFeedbackGate(world.capacity)

    private suspend fun runUntilAsleep(onImpact: (BeadHit) -> Unit) {
        var lastFrameNanos = -1L
        var accumulatedSeconds = 0f
        world.copyPositionsInto(previousPositions)
        var statsNanos = 0L
        var statsFrames = 0
        while ((!world.isSettled() || pendingDrops > 0) && world.beadCount <= target) {
            withFrameNanos { now ->
                if (lastFrameNanos >= 0) {
                    val elapsedSeconds = (now - lastFrameNanos) / NANOS_PER_SECOND
                    accumulatedSeconds += elapsedSeconds.coerceAtMost(MAX_FRAME_GAP_SECONDS) * TIME_SCALE
                }
                lastFrameNanos = now
                val started = System.nanoTime()
                while (accumulatedSeconds >= config.timeStep) {
                    dropQueuedBead()
                    world.copyPositionsInto(previousPositions)
                    world.step()
                    feedback.onStep()
                    accumulatedSeconds -= config.timeStep
                }
                statsNanos += System.nanoTime() - started
                statsFrames++
                feedback.pick(world.drainImpacts())?.let { onImpact(hitOf(it)) }
                if (statsFrames == STATS_EVERY_FRAMES) {
                    averageStepMillis = statsNanos / NANOS_PER_MILLI / statsFrames
                    statsNanos = 0L
                    statsFrames = 0
                }
                renderAlpha = (accumulatedSeconds / config.timeStep).coerceIn(0f, 1f)
                refreshCounters()
                frame++
            }
        }
        // 멈췄으면 보간 없이 마지막 위치 그대로 그린다
        renderAlpha = 1f
        frame++
    }

    private fun dropQueuedBead() {
        if (pendingDrops == 0) return
        if (stepsUntilNextDrop > 0) {
            stepsUntilNextDrop--
            return
        }
        val spawn = spawnPointIn(world, random, rise = world.jar.height * WATCHED_SPAWN_RISE)
        world.addBead(spawn, Vec3(0f, DROP_SPEED, 0f))
        latestDropped = world.beadCount - 1
        feedback.onDrop(latestDropped)
        stepsUntilNextDrop = STEPS_BETWEEN_QUEUED_DROPS
    }

    private fun hitOf(impact: FallingImpact) = BeadHit(
        speed = impact.speed,
        surface = impact.surface,
        isFirst = impact.isFirst,
        side = (world.positionOf(impact.bead).x / world.jar.widestRadius()).coerceIn(-1f, 1f),
        fill = world.beadCount.toFloat() / world.capacity,
    )

    private fun refreshCounters() {
        beadCount = world.beadCount
        settled = world.isSettled() && pendingDrops == 0
    }
}

/**
 * 구슬 [count]알이 쌓여 멈춘 병을 만든다 (화면 밖 스레드용). 저장된 위치가 있는 구슬은 그 자리에 놓고,
 * 없는 구슬만 위에서 떨어뜨린다 (ARCH-05). 안내 화면은 [settledPile] 로 미리 계산해 둔 위치를 쓴다.
 */
private fun settledWorld(
    config: PhysicsConfig,
    capacity: Int,
    count: Int,
    saved: List<Vec3?>,
    random: Random,
): BeadWorld = BeadWorld.tumbler(config, capacity).also { fresh ->
    repeat(count) { index ->
        val position = saved.getOrNull(index)
        if (position != null) {
            fresh.addBead(position)
        } else {
            fresh.addBead(spawnPointIn(fresh, random), Vec3(0f, DROP_SPEED, 0f))
            repeat(STEPS_BETWEEN_QUEUED_DROPS) { fresh.step() }
        }
    }
    // 엔진이 일정 스텝 뒤 강제로 재우므로(PHY-04) 이 반복은 반드시 끝난다
    while (!fresh.isSettled()) fresh.step()
    fresh.drainImpacts()
}

/** 구슬 [count]알이 쌓여 멈춘 병 ([settledWorld] 를 기본 설정과 고정 시드로 부른다). 위젯 비트맵이 쓴다. */
internal fun settledWorldFor(capacity: Int, count: Int, saved: List<Vec3?>): BeadWorld =
    settledWorld(PhysicsConfig(), capacity, count, saved, Random(RANDOM_SEED))

private fun spawnPointIn(into: BeadWorld, random: Random, rise: Float = SPAWN_HEIGHT_ABOVE_RIM): Vec3 {
    val jar = into.jar
    val angle = random.nextFloat() * 2f * Math.PI.toFloat()
    val radius = random.nextFloat() * jar.innerRadiusAt(jar.height) * SPAWN_SPREAD
    return Vec3(radius * cos(angle), jar.height + rise, radius * sin(angle))
}

/**
 * 구슬 [beadCount]알이 쌓여 멈춘 위치를 담은 순서대로 미리 계산한다 (백그라운드 스레드에서 돌고 끝나면 돌아온다).
 * 같은 더미를 여러 번 보여 주는 안내 화면이 [JarSceneState.restingPositions] 로 넘겨, 병마다 쌓는 시간을 없앤다.
 * 앞쪽 N알은 아래에 깔린 구슬이라 N알짜리 병에도 그대로 쓸 수 있다.
 */
suspend fun settledPile(beadCount: Int, capacity: Int = BeadWorld.TUMBLER_CAPACITY): SettledPile =
    cachedSettledPile(beadCount, capacity)
        ?: withContext(Dispatchers.Default) {
            val world = SettledWorlds.compute(PhysicsConfig(), capacity, beadCount, emptyList(), Random(RANDOM_SEED))
            SettledPile(world.positions().map { BeadPosition(it.x, it.y, it.z) })
        }

/**
 * 이미 계산해 둔 더미가 있으면 바로 돌려준다 (없으면 null). 화면이 다시 만들어질 때(2단계 화면에서 돌아오기 등)
 * 처음 값으로 써서, 구슬이 준비될 때까지의 로딩을 없앤다 (2026-12-18).
 */
fun cachedSettledPile(beadCount: Int, capacity: Int = BeadWorld.TUMBLER_CAPACITY): SettledPile? =
    SettledWorlds.positions(PhysicsConfig(), capacity, beadCount, emptyList())
        ?.let { found -> SettledPile(found.map { BeadPosition(it.x, it.y, it.z) }) }

/** 이미 멈춘 더미를 다시 계산하지 않고 잠든 병으로 놓는다. */
private fun asleepWorld(config: PhysicsConfig, capacity: Int, resting: List<Vec3>): BeadWorld =
    BeadWorld.tumbler(config, capacity).also { world ->
        resting.forEach { world.addBead(it) }
        world.restAtCurrentPositions()
    }

/**
 * 쌓여 멈춘 더미의 위치를 (병 크기, 구슬 수, 저장된 위치)별로 기억한다. 계산은 고정 시드라 같은 입력이면 늘 같은 결과이고,
 * 병마다 물리를 멈출 때까지 돌리던 일(목록을 스크롤할 때마다 새 병이 나타나며 CPU 를 쓰던 것)을 한 번으로 줄인다.
 */
private object SettledWorlds {
    private const val MAX_ENTRIES = 48
    private val cache = ConcurrentHashMap<Key, List<Vec3>>()

    private data class Key(val config: PhysicsConfig, val capacity: Int, val count: Int, val saved: List<Vec3?>)

    fun positions(config: PhysicsConfig, capacity: Int, count: Int, saved: List<Vec3?>): List<Vec3>? =
        cache[Key(config, capacity, count, saved)]

    fun compute(config: PhysicsConfig, capacity: Int, count: Int, saved: List<Vec3?>, random: Random): BeadWorld {
        val world = settledWorld(config, capacity, count, saved, random)
        val settled = world.positions()
        if (cache.size >= MAX_ENTRIES) cache.clear()
        cache[Key(config, capacity, count, saved)] = settled
        // 이 더미를 받아 그대로 놓는 병([SettledPile])이 물리를 한 번 더 돌리지 않게 한다 (2026-12-25)
        cache[Key(config, capacity, count, settled)] = settled
        return world
    }
}

@Composable
internal fun rememberJarSimulation(
    initialBeadCount: Int,
    capacity: Int,
    onImpact: (BeadHit) -> Unit,
    // 처음 한 번만 읽으므로 목록 대신 만드는 함수를 받는다 (Compose 안정성 규칙)
    initialPositions: () -> List<Vec3?> = { emptyList() },
    onSettle: (List<Vec3>) -> Unit = {},
): JarSimulation {
    val simulation = remember { JarSimulation(initialBeadCount, initialPositions(), capacity = capacity) }
    val currentOnImpact by rememberUpdatedState(onImpact)
    val currentOnSettle by rememberUpdatedState(onSettle)
    LaunchedEffect(simulation) {
        simulation.run(onImpact = { currentOnImpact(it) }, onSettle = { currentOnSettle(it) })
    }
    return simulation
}
