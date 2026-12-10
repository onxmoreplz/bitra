package com.habittracker.bitra.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import com.habittracker.bitra.core.designsystem.component.OLIVE_POT_DEPTH
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.PlankHeight
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.drawOliveContactShadow
import com.habittracker.bitra.core.designsystem.component.drawOlivePlant
import com.habittracker.bitra.core.designsystem.component.rememberOlivePlant
import com.habittracker.bitra.core.designsystem.theme.Fraunces
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarSceneState
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private const val CAPACITY = 100
private const val START_COUNT = 97
private const val FIRST_PAGE_STILL_BEADS = 12
private const val FIRST_PAGE_MAX_BEADS = 14
private const val FIRST_PAGE_DROP_MILLIS = 1_300L
private const val FIRST_PAGE_HOLD_MILLIS = 2_200L
private const val FIRST_PAGE_FADE_MILLIS = 220
private const val FIRST_PAGE_RESET_MILLIS = 120L
private const val SECOND_PAGE_DROP_MILLIS = 1_200L
private const val SECOND_PAGE_SEAL_MILLIS = 1_000L
private const val SECOND_PAGE_HOLD_MILLIS = 2_600L
private const val FLIGHT_MILLIS = 800
private const val FADE_IN_MILLIS = 300
private const val SHELF_JARS = 1
private const val PLANT_SCALE = 0.85f
private const val CENTER_X = 0.5f

/** 선반 병 그림 상자의 높이/너비 (`JarStill` 의 가로세로 비율). 병 그림은 이 상자 안 가운데 아래쪽에 선다. */
private const val STILL_ASPECT = 300f / 220f
private val ShelfJarWidth = 130.dp
private val ShelfJarHeight = ShelfJarWidth * STILL_ASPECT

/** 상자 위쪽의 빈 부분. 병이 선반 칸 맨 위에서 시작하도록 이만큼 올린다. */
private val ShelfJarTopGap = ShelfJarHeight * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)
private val SlotHeight = ShelfJarHeight * JarSceneLayout.JAR_HEIGHT_FRACTION + 4.dp
private val ShelfBlockHeight = SlotHeight + 44.dp + PlankHeight
private val CountBlockHeight = 44.dp
private val SceneShadowMargin = 12.dp
private val SceneVisibleMin = 190.dp
private val SceneVisibleMax = 262.dp
private val SectionGap = 20.dp
private val FlightLift = 28.dp
/** 칸 바닥은 판자 윗면 앞쪽 가까이 있어, 화분 바닥(윗면 가운데쯤)과의 차이를 이만큼 보정한다. */
private val PlantSink = 2.dp

/** 병 안 구슬 색: 나무색과 흰색을 번갈아. 상세 화면과 같은 장면을 쓴다. */
private fun alternating(count: Int): List<BeadColor> =
    List(count) { if (it % 2 == 0) BeadColor.WOOD else BeadColor.WHITE }

/**
 * 2장이 쓸 가득 찬 병의 구슬 위치를 앱을 켜자마자 백그라운드에서 계산해 둔다.
 * 2장에서 병 넷(큰 병 하나, 선반 병 셋)이 구슬을 쌓느라 한동안 비어 있다 한꺼번에 나타나던 것을 막는다.
 * 계산이 끝나기 전에는 null 이다.
 */
@Composable
internal fun rememberJarPile(): SettledPile? {
    val pile by produceState<SettledPile?>(initialValue = null) { value = settledPile(CAPACITY) }
    return pile
}

/**
 * 1장: 빈 병에 구슬이 한 알씩 떨어져 쌓인다. 애니메이션을 끈 사람에게는 쌓인 병 한 장을 보여 준다.
 * 구슬이 떨어지고 부딪히는 연출은 장면(`JarScene`)이 만들고, 여기서는 수만 알려 준다 (MVI-05).
 * 처음으로 돌아갈 때는 병이 잠깐 흐려졌다 돌아와 구슬이 한꺼번에 사라지는 끊김을 가린다.
 */
@Composable
internal fun BeadDropScene(animationsOff: Boolean, modifier: Modifier = Modifier) {
    var count by remember { mutableIntStateOf(if (animationsOff) FIRST_PAGE_STILL_BEADS else 0) }
    val fade = remember { Animatable(1f) }
    if (!animationsOff) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(FIRST_PAGE_DROP_MILLIS)
                if (count >= FIRST_PAGE_MAX_BEADS) {
                    delay(FIRST_PAGE_HOLD_MILLIS)
                    fade.animateTo(0f, tween(FIRST_PAGE_FADE_MILLIS))
                    count = 0
                    delay(FIRST_PAGE_RESET_MILLIS)
                    fade.animateTo(1f, tween(FIRST_PAGE_FADE_MILLIS))
                } else {
                    count += 1
                }
            }
        }
    }
    JarScene(
        state = quietState(count),
        modifier = modifier.fillMaxSize().graphicsLayer { alpha = fade.value },
    )
}

/**
 * 2장: 97알 병에 세 알이 더 담기고, 100알이 되면 뚜껑을 닫아 선반의 셋째 자리로 옮겨 간다.
 * 애니메이션을 끈 사람에게는 선반에 세 병이 놓인 끝 장면 한 장을 보여 준다.
 * [pile] 은 미리 계산한 구슬 위치다. 오기 전에는 병을 그리지 않는다 (비어 있다 한꺼번에 생기는 것보다 낫다).
 */
@Composable
internal fun JarToShelfScene(animationsOff: Boolean, pile: SettledPile?, modifier: Modifier = Modifier) {
    val demo = remember { ShelfDemo(animationsOff) }
    if (!animationsOff) {
        // 병 위치가 준비된 뒤에 시작해야 선반 자리가 잡혀 있어 날아갈 곳을 안다
        LaunchedEffect(pile != null) { if (pile != null) demo.play() }
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val sceneVisible = (maxHeight - CountBlockHeight - ShelfBlockHeight - SectionGap)
            .coerceIn(SceneVisibleMin, SceneVisibleMax)
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            BigJar(demo = demo, pile = pile, visibleHeight = sceneVisible)
            ShelfOfJars(demo = demo, pile = pile, modifier = Modifier.padding(top = SectionGap))
        }
    }
}

/** 지금 채우는 큰 병과 그 밑의 "97/100". 병 그림 아래의 빈 장면은 잘라 숫자를 병 가까이 붙인다. */
@Composable
private fun BigJar(demo: ShelfDemo, pile: SettledPile?, visibleHeight: Dp) {
    val sceneHeight = (visibleHeight - SceneShadowMargin) / JarSceneLayout.FLOOR_FRACTION
    val visible = demo.shown && !demo.gone
    val shownAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (demo.gone) snap() else tween(FADE_IN_MILLIS),
        label = "bigJarAlpha",
    )
    // zIndex: 날아가는 병이 아래 선반보다 앞에 그려져야 선반 뒤로 가려지지 않는다
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.zIndex(1f)) {
        Box(modifier = Modifier.fillMaxWidth().height(visibleHeight)) {
            if (pile != null) {
                key(demo.cycle) {
                    JarScene(
                        state = quietState(demo.count, sealed = demo.sealed, resting = pile.positions),
                        onFirstFrame = { demo.shown = true },
                        modifier = Modifier
                            .wrapContentHeight(Alignment.Top, unbounded = true)
                            .fillMaxWidth()
                            .height(sceneHeight)
                            .onGloballyPositioned { demo.scene = Rect(it.positionInRoot(), it.size.toSize()) }
                            .graphicsLayer { applyFlight(demo, shownAlpha) },
                    )
                }
            }
        }
        // 병이 날아가기 시작하는 순간부터 숫자가 옅어진다
        JarCount(
            count = demo.count,
            modifier = Modifier.graphicsLayer { alpha = shownAlpha * (1f - demo.flight.value) },
        )
    }
}

/** 날아가는 동안 병을 선반 셋째 자리의 크기와 위치로 옮긴다. 아래 병 바닥(선)을 기준으로 줄어들며 살짝 떴다 내려앉는다. */
private fun GraphicsLayerScope.applyFlight(demo: ShelfDemo, shownAlpha: Float) {
    alpha = shownAlpha
    val progress = demo.flight.value
    val from = demo.scene
    val to = demo.slot
    if (progress == 0f || from.height <= 0f || to.height <= 0f) return
    transformOrigin = TransformOrigin(CENTER_X, JarSceneLayout.FLOOR_FRACTION)
    val scale = 1f + (to.height / from.height - 1f) * progress
    scaleX = scale
    scaleY = scale
    translationX = (to.center.x - from.center.x) * progress
    val fromFloor = from.top + from.height * JarSceneLayout.FLOOR_FRACTION
    val toFloor = to.top + to.height * JarSceneLayout.FLOOR_FRACTION
    translationY = (toFloor - fromFloor) * progress - sin(PI.toFloat() * progress) * FlightLift.toPx()
}

/** 병 아래의 "97/100 → 100/100". */
@Composable
private fun JarCount(count: Int, modifier: Modifier = Modifier) {
    Text(
        text = buildAnnotatedString {
            append(count.toString())
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append("/$CAPACITY") }
        },
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Fraunces),
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

/**
 * 선반: 이미 가득 채운 병 하나와 화분이 놓여 있고, 방금 닫은 병이 그 옆 자리에 놓인다.
 * 메인 화면과 같은 벽 선반이라 옆·위를 막지 않고 판자만 떠 있다 (2026-12-10).
 */
@Composable
private fun ShelfOfJars(demo: ShelfDemo, pile: SettledPile?, modifier: Modifier = Modifier) {
    WallShelf(modifier = modifier) {
        repeat(SHELF_JARS + 1) { index ->
            val last = index == SHELF_JARS
            Box(modifier = Modifier.weight(1f).height(SlotHeight)) {
                if (pile != null) {
                    ShelvedJar(
                        pile = pile,
                        visible = !last || demo.onShelf,
                        onPlaced = { if (last) demo.slot = it },
                    )
                }
            }
        }
        ShelfPlant(modifier = Modifier.weight(1f).height(SlotHeight))
    }
}

/** 선반 오른쪽 끝의 올리브 화분. 바닥이 판자 윗면 위에 오도록 칸 바닥에서 살짝 띄운다. */
@Composable
private fun ShelfPlant(modifier: Modifier = Modifier) {
    val plant = rememberOlivePlant()
    Canvas(modifier = modifier) {
        val lift = PlankFace.toPx() * OLIVE_POT_DEPTH - PlantSink.toPx()
        drawOliveContactShadow(Offset(size.width / 2f, size.height - lift), PLANT_SCALE)
        drawOlivePlant(plant, Offset(size.width / 2f, size.height - lift), PLANT_SCALE, shadow = false)
    }
}

/** 선반 칸 하나의 병. 병 그림 상자는 칸보다 크므로 칸 위에 걸쳐 두고, 병이 칸 맨 위에서 시작하게 올린다. */
@Composable
private fun ShelvedJar(
    pile: SettledPile,
    visible: Boolean,
    onPlaced: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    JarStill(
        beadCount = CAPACITY,
        beadStyle = BeadStyle.ALTERNATING,
        capacity = CAPACITY,
        sealed = true,
        pile = pile,
        modifier = modifier
            .wrapContentSize(Alignment.TopCenter, unbounded = true)
            .width(ShelfJarWidth)
            .offset(y = -ShelfJarTopGap)
            .onGloballyPositioned { onPlaced(Rect(it.positionInRoot(), it.size.toSize())) }
            .alpha(if (visible) 1f else 0f),
    )
}

/** 2장 연출의 진행 상태. 구슬이 쌓이고, 뚜껑이 닫히고, 선반으로 날아가고, 처음부터 다시 시작한다. */
private class ShelfDemo(animationsOff: Boolean) {
    var count by mutableIntStateOf(if (animationsOff) CAPACITY else START_COUNT)
    var sealed by mutableStateOf(animationsOff)
    var onShelf by mutableStateOf(animationsOff)

    /** 큰 병이 첫 프레임을 그렸다 (그 전에는 숨겨 둔다). */
    var shown by mutableStateOf(false)

    /** 큰 병이 선반으로 옮겨 가 사라졌다. */
    var gone by mutableStateOf(false)

    /** 큰 병 장면을 새로 만들 때마다 오른다. */
    var cycle by mutableIntStateOf(0)
    val flight = Animatable(0f)

    /** 화면 좌표(루트 기준)로 잰 큰 병 장면과 선반 셋째 자리 병 상자. 날아갈 거리를 구하는 데 쓴다. */
    var scene: Rect = Rect.Zero
    var slot: Rect = Rect.Zero

    suspend fun play() {
        while (true) {
            repeat(CAPACITY - START_COUNT) {
                delay(SECOND_PAGE_DROP_MILLIS)
                count += 1
            }
            delay(SECOND_PAGE_SEAL_MILLIS)
            sealed = true
            delay(SECOND_PAGE_SEAL_MILLIS)
            flight.snapTo(0f)
            flight.animateTo(1f, tween(FLIGHT_MILLIS, easing = FastOutSlowInEasing))
            onShelf = true
            gone = true
            delay(SECOND_PAGE_HOLD_MILLIS)
            restart()
        }
    }

    private suspend fun restart() {
        onShelf = false
        sealed = false
        count = START_COUNT
        shown = false
        gone = false
        flight.snapTo(0f)
        cycle += 1
    }
}

/** 안내 화면의 병은 소리·진동 없이 조용히 쌓인다. */
private fun quietState(count: Int, sealed: Boolean = false, resting: List<BeadPosition?> = emptyList()) =
    JarSceneState(
        beadCount = count,
        beadColors = alternating(CAPACITY),
        beadCapacity = CAPACITY,
        sealed = sealed,
        restingPositions = resting,
        soundsEnabled = false,
        hapticsEnabled = false,
    )
