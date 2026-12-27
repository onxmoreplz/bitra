package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.beadOrdinalText
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.restAtNight
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarSceneState
import com.habittracker.bitra.core.model.JarSize
import kotlin.math.roundToInt

/**
 * 상세 화면의 무대 (2026-12-23 시안 A "콘솔"): 아침 햇살이 드는 벽 앞의 오크 콘솔 한 채.
 * 콘솔은 화면 아래에 붙고 남는 높이는 벽이 가진다. 다 들어가지 않는 화면(가로·분할·큰 글자)에서는 스크롤하고,
 * 맨 아래 "구슬 담기" 는 늘 보인다.
 */
@Composable
internal fun DetailStage(
    state: HabitDetailState,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 봉인한 병이 내려앉을 칸 자리 (화면 좌표). 칸이 그려질 때 재고, 연출이 그리기 단계에서만 읽는다
    var shelfSlot by remember { mutableStateOf<Offset?>(null) }
    Column(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val metrics = ConsoleMetrics(maxWidth)
            val wall = ImageBitmap.imageResource(metrics.kind.wall)
            val tableFloor = metrics.at(ConsoleArt.TABLE_FLOOR)
            StageLayout(
                minHeight = maxHeight,
                // 위쪽 줄과 병이 겹치지 않을 만큼은 벽을 남긴다
                minWall = statusBarHeight() + TopBarRoom + metrics.jarHeight(state.jarSize) - tableFloor,
                tableFloor = tableFloor,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                wall = {
                    Box(
                        modifier = Modifier
                            .restAtNight(light)
                            .lampLit(light) { jarLamp(metrics, state.jarSize, tableTop = size.height) }
                            .consoleWall(wall, metrics.kind),
                    )
                },
                console = {
                    HabitSheet(state = state, light = light, onIntent = onIntent, onShelfSlotPlace = { shelfSlot = it })
                },
                onTable = {
                    TableTop(
                        state = state,
                        metrics = metrics,
                        light = light,
                        shelfSlot = { shelfSlot },
                        onIntent = onIntent,
                    )
                },
            )
        }
        ConsolePlinth(state = state, light = light, onIntent = onIntent)
    }
}

/**
 * 위에서 아래로 벽과 콘솔을 놓고, 그 위에 [onTable] 을 겹친다. [onTable] 의 아래 끝은 상판에서 병이 닿는 줄이다.
 * 전체가 [minHeight] 보다 낮으면 벽을 늘려 채운다.
 */
@Composable
private fun StageLayout(
    minHeight: Dp,
    minWall: Dp,
    tableFloor: Dp,
    wall: @Composable () -> Unit,
    console: @Composable () -> Unit,
    onTable: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(wall, console, onTable), modifier = modifier) { (walls, consoles, tables), constraints ->
        val width = constraints.maxWidth
        val front = consoles.first().measure(Constraints.fixedWidth(width))
        val wallHeight = maxOf(minWall.roundToPx(), minHeight.roundToPx() - front.height)
        val back = walls.first().measure(Constraints.fixed(width, wallHeight))
        val table = tables.first().measure(Constraints.fixed(width, wallHeight + tableFloor.roundToPx()))
        layout(width, wallHeight + front.height) {
            back.place(0, 0)
            front.place(0, wallHeight)
            table.place(0, 0)
        }
    }
}

/** 상판 위의 병과 그 그림자, 오늘 몫의 접시, 그리고 벽에 걸고 적은 것들. 아래 끝이 병 바닥줄이다. */
@Composable
private fun TableTop(
    state: HabitDetailState,
    metrics: ConsoleMetrics,
    light: RoomLight,
    shelfSlot: () -> Offset?,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val jarHeight = metrics.jarHeight(state.jarSize)
    val beadDiameter = jarHeight * remember(state.jarSize) { JarSceneLayout.beadToJarHeight(state.jarSize.beads) }
    // 장면이 첫 프레임을 그렸는지. 그 전까지 장면은 투명하고 로딩 병이 자리를 지킨다. 그림자도 병과 함께 나타난다
    var sceneReady by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier = modifier) {
        val ready = !state.isLoading && !state.isMissing
        if (ready) {
            JarShadow(jarSize = state.jarSize, kind = metrics.kind, visible = sceneReady && !state.isSealing)
            // 구독이 끝나 잠긴 습관은 담을 구슬이 없으므로 접시도 치운다
            if (!state.isLocked) {
                val dish = DishSize(beadDiameter, state.dailyLimit)
                TodayDish(
                    state = state,
                    beadDiameter = beadDiameter,
                    light = light,
                    onDrop = { onIntent(HabitDetailIntent.DropBead) },
                    modifier = Modifier.standOnFloor(
                        centerX = min(
                            metrics.at(metrics.kind.spots.dishX),
                            maxWidth - ScreenEdge - dish.touch.width / 2,
                        ),
                        size = dish.touch,
                        below = dish.belowCenter,
                    ),
                )
            }
            OnWall(state = state, metrics = metrics, light = light, floor = maxHeight)
        }
        JarOnTable(
            state = state,
            light = light,
            sceneReady = sceneReady,
            onReady = { sceneReady = true },
            jarHeight = jarHeight,
            endScale = metrics.shelvedJarHeight(state.jarSize) / jarHeight,
            shelfSlot = shelfSlot,
            onIntent = onIntent,
            modifier = Modifier.standOnFloor(
                centerX = metrics.at(metrics.kind.spots.jarX),
                // 병 오른쪽 지시선이 화면 끝까지 쓸 수 있게, 병을 가운데 둔 채 장면을 화면보다 넓게 잡는다
                size = DpSize(
                    width = (maxWidth - metrics.at(metrics.kind.spots.jarX)) * 2,
                    height = jarHeight / JarSceneLayout.VISIBLE_JAR_FRACTION,
                ),
                floorFraction = JarSceneLayout.FLOOR_FRACTION,
            ),
            clearance = metrics.at(CALLOUT_CLEARANCE) / jarHeight,
        )
    }
}

/** 벽 왼쪽 위에 건 시작한 날과 오른쪽 위에 적힌 담은 수. [floor] 는 병 바닥줄의 높이다. */
@Composable
private fun OnWall(
    state: HabitDetailState,
    metrics: ConsoleMetrics,
    light: RoomLight,
    floor: Dp,
    modifier: Modifier = Modifier,
) {
    // 담기 안내(스낵바)가 내려와도 가리지 않는 높이에 둔다. 벽이 낮은 화면에서는 접시·지시선 위까지만 올린다
    val clearance = metrics.at(CALLOUT_CLEARANCE) + metrics.at(COUNT_SIZE) + CountGap
    val countTop = min(statusBarHeight() + CountTop, floor - clearance)
        .coerceAtLeast(statusBarHeight() + TopBarRoom)
    Box(modifier = modifier.fillMaxSize()) {
        state.startDate?.let { start ->
            StartTag(
                startDate = start,
                metrics = metrics,
                modifier = Modifier.offset(
                    x = metrics.at(metrics.kind.spots.tagX - StartTagArt.WIDTH / 2),
                    y = countTop + metrics.at(NAIL_BELOW_COUNT - StartTagArt.NAIL_Y),
                ).lampLit(light) { Lamp(center = size.center, radius = size.maxDimension * TAG_LAMP_REACH) },
            )
        }
        BeadCount(
            state = state,
            metrics = metrics,
            light = light,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = countTop, end = metrics.at(metrics.kind.countEnd)),
        )
    }
}

/** 병 그림자. 병과 함께 나타나고, 봉인한 병이 칸으로 내려가는 동안 걷힌다. */
@Composable
private fun JarShadow(jarSize: JarSize, kind: ConsoleKind, visible: Boolean, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(kind.jarShadow(jarSize))
    val shown by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(SHADOW_FADE_MILLIS),
        label = "jarShadow",
    )
    Box(modifier = modifier.fillMaxSize().graphicsLayer { alpha = shown }.jarShadow(image, kind))
}

/**
 * 병 장면과 그 자리의 로딩 병. 데이터를 불러오는 동안과 장면이 첫 프레임을 그리기 전까지
 * 같은 로딩 병 하나를 이어서 보여주고, 장면이 나타나면 둘을 겹쳐 바꾼다.
 */
@Composable
private fun JarOnTable(
    state: HabitDetailState,
    light: RoomLight,
    sceneReady: Boolean,
    onReady: () -> Unit,
    jarHeight: Dp,
    endScale: Float,
    clearance: Float,
    shelfSlot: () -> Offset?,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sceneAlpha by animateFloatAsState(
        targetValue = if (sceneReady) 1f else 0f,
        animationSpec = tween(SCENE_FADE_MILLIS),
        label = "sceneFadeIn",
    )
    Box(modifier = modifier) {
        // 처음 그릴 때의 구슬 수로 미리 쌓으므로, 데이터가 오기 전에는 장면을 만들지 않는다
        if (!state.isLoading && !state.isMissing) {
            SealingBox(
                isSealing = state.isSealing,
                shelfSlot = shelfSlot,
                endScale = endScale,
                onFinish = { onIntent(HabitDetailIntent.SealingFinished) },
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = sceneAlpha },
            ) {
                JarScene(
                    state = sceneStateOf(state, clearance),
                    calloutStyle = MaterialTheme.typography.bodySmall.copy(
                        fontSize = CalloutTextSize,
                        // 장면과 함께 빛을 받아 크림색으로 가라앉는다
                        color = if (light.look.ink == null) Color.Unspecified else Color.White,
                    ),
                    onPileSettle = { onIntent(HabitDetailIntent.PileSettled(it)) },
                    onFirstFrame = onReady,
                    modifier = Modifier.fillMaxSize().litBy(light, near = true),
                )
            }
        }
        // 장면이 나타나면 로딩 병은 그만큼 천천히 사라져 둘이 겹쳐 바뀐다
        AnimatedVisibility(
            visible = !state.isMissing && !sceneReady,
            enter = EnterTransition.None,
            exit = fadeOut(tween(SCENE_FADE_MILLIS)),
        ) {
            BitraLoadingIndicator(
                contentDescription = stringResource(R.string.habit_detail_loading),
                size = LoadingJarWidth,
                // 병이 설 자리의 한가운데
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = jarHeight * LOADING_TOP)
                    .height(jarHeight),
            )
        }
    }
}

/** 화면 상태에서 병 장면이 받을 입력을 만든다 (ARCH-03). */
@Composable
private fun sceneStateOf(state: HabitDetailState, clearance: Float): JarSceneState {
    val beads = state.beadsInJar
    val callout = beadOrdinalText(beads)
    return JarSceneState(
        beadCount = beads,
        beadColors = state.jarBeadColors,
        beadCapacity = state.jarSize.beads,
        sealed = state.isSealing,
        restingPositions = state.jarDrops.map { it.restingPosition },
        soundsEnabled = state.feedback.soundsEnabled,
        hapticsEnabled = state.feedback.hapticsEnabled,
        // 병 오른쪽 지시선 옆 글줄과 방금 담은 구슬의 빛 (2026-12-18 시안). 봉인하는 동안은 뺀다
        calloutLabel = callout.takeIf { beads > 0 && !state.isSealing },
        calloutClearance = clearance,
        highlightLatest = true,
        // 창 햇살에 맞춘 그림자를 콘솔 그림에서 따로 깐다 (JarShadow)
        footShadow = false,
    )
}

/**
 * 부모의 아래 끝(상판에서 병이 닿는 줄)에 [size] 상자를 세운다. 상자의 가로 가운데가 [centerX] 에 오고,
 * 상자 위에서 [floorFraction] 인 줄이 바닥줄보다 [below] 만큼 아래에 온다.
 */
private fun Modifier.standOnFloor(
    centerX: Dp,
    size: DpSize,
    floorFraction: Float = 1f,
    below: Dp = 0.dp,
): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(size.width.roundToPx(), size.height.roundToPx()))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(
            x = centerX.roundToPx() - placeable.width / 2,
            y = (constraints.maxHeight + below.roundToPx() - placeable.height * floorFraction).roundToInt(),
        )
    }
}

@Composable
private fun statusBarHeight(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/** 상태 바 아래 위쪽 줄(뒤로·날짜·메뉴)이 쓰는 높이. */
private val TopBarRoom = 64.dp

/** 숫자는 담기 안내(상태 바 아래 60dp, 높이 약 48dp)보다 아래에 둔다. */
private val CountTop = 116.dp
private val CountGap = 16.dp

/** 시작한 날을 건 핀은 숫자의 맨 위보다 이만큼 아래에 있다 (콘솔 그림 dp). */
private const val NAIL_BELOW_COUNT = 2f

/** 지시선 글줄이 병 바닥줄에서 떨어지는 최소 높이: 접시와 그 위 글줄을 비켜 간다 (콘솔 그림 dp). */
private const val CALLOUT_CLEARANCE = 104f
private val CalloutTextSize = 11.textDp
private val ScreenEdge = 10.dp
private val LoadingJarWidth = 72.dp

/** 장면 상자 맨 위에서 병 입구까지, 보이는 병 높이의 배수. */
private const val LOADING_TOP = 0.365f
private const val SCENE_FADE_MILLIS = 300
private const val SHADOW_FADE_MILLIS = 300

/** 벽에 건 천은 글자가 읽히게 온통 등 아래에 둔다. */
private const val TAG_LAMP_REACH = 3f
