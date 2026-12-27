package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.beadOrdinalText
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarSceneState
import com.habittracker.bitra.core.model.JarSize
import kotlin.math.roundToInt

/** 돌 위의 병과 그 그림자, 오늘 담을 구슬. 이 상자의 아래 끝이 돌 앞 모서리다. */
@Composable
internal fun OnStone(
    state: HabitDetailState,
    metrics: NicheMetrics,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sealing = rememberSealing(state.isSealing) { onIntent(HabitDetailIntent.SealingFinished) }
    // 장면이 첫 프레임을 그렸는지. 그 전까지 장면은 투명하고 로딩 병이 자리를 지킨다. 그림자도 병과 함께 나타난다
    var sceneReady by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(if (sceneReady) 1f else 0f, tween(SCENE_FADE_MILLIS), label = "sceneFadeIn")
    val spots = metrics.kind.spots
    Box(modifier = modifier) {
        if (!state.isLoading && !state.isMissing) {
            JarShadow(jarSize = state.jarSize, kind = metrics.kind, light = light, shown = { shown * sealing.jarAlpha })
            // 구독이 끝나 잠긴 습관은 담을 구슬이 없다. 돌에 파인 빈자리만 남는다
            if (!state.isLocked) {
                val bead = metrics.beadDiameter(state.jarSize)
                SeatBeads(
                    state = state,
                    beadDiameter = bead,
                    light = light,
                    onDrop = { onIntent(HabitDetailIntent.DropBead) },
                    modifier = Modifier.standOnStone(
                        centerX = metrics.at(spots.seatX),
                        size = seatSize(bead),
                        above = metrics.at(NicheArt.SEAT_FLOOR),
                        floorFraction = SEAT_FLOOR_FRACTION,
                    ),
                )
            }
        }
        val jarHeight = metrics.jarHeight(state.jarSize)
        JarOnStone(
            state = state,
            light = light,
            sealing = sealing,
            sceneAlpha = { shown },
            sceneReady = sceneReady,
            onReady = { sceneReady = true },
            jarHeight = jarHeight,
            clearance = calloutClearance(state.dailyLimit, metrics.beadDiameter(state.jarSize)) / jarHeight,
            onIntent = onIntent,
            modifier = Modifier.standOnStone(
                centerX = metrics.at(spots.jarX),
                // 방금 담은 구슬의 글줄이 벽감 안쪽 벽까지 쓸 수 있게, 병을 가운데 둔 채 장면을 넓게 잡는다
                size = DpSize(
                    width = metrics.at((spots.innerRight - spots.jarX) * 2),
                    height = jarHeight / JarSceneLayout.VISIBLE_JAR_FRACTION,
                ),
                above = metrics.at(NicheArt.JAR_FLOOR),
                floorFraction = JarSceneLayout.FLOOR_FRACTION,
            ),
        )
    }
}

/** 병 그림자. 병과 함께 나타나고 봉인한 병과 함께 걷힌다. 밤에는 해가 졌으므로 옅은 그늘만 남는다. */
@Composable
private fun JarShadow(
    jarSize: JarSize,
    kind: NicheKind,
    light: RoomLight,
    shown: () -> Float,
    modifier: Modifier = Modifier,
) {
    val image = ImageBitmap.imageResource(kind.jarShadow(jarSize))
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = shown() * (1f - light.darkness * NIGHT_SHADOW_LOSS) }
            .nicheJarShadow(image, kind),
    )
}

/**
 * 병 장면과 그 자리의 로딩 병. 데이터를 불러오는 동안과 장면이 첫 프레임을 그리기 전까지
 * 같은 로딩 병 하나를 이어서 보여주고, 장면이 나타나면 둘을 겹쳐 바꾼다.
 */
@Composable
private fun JarOnStone(
    state: HabitDetailState,
    light: RoomLight,
    sealing: Sealing,
    sceneAlpha: () -> Float,
    sceneReady: Boolean,
    onReady: () -> Unit,
    jarHeight: Dp,
    clearance: Float,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // 처음 그릴 때의 구슬 수로 미리 쌓으므로, 데이터가 오기 전에는 장면을 만들지 않는다
        if (!state.isLoading && !state.isMissing) {
            JarScene(
                state = sceneStateOf(state, clearance),
                calloutStyle = MaterialTheme.typography.bodySmall.copy(
                    fontSize = CalloutTextSize,
                    // 장면과 함께 빛을 받아 크림색으로 가라앉는다
                    color = if (light.look.ink == null) Color.Unspecified else Color.White,
                ),
                onPileSettle = { onIntent(HabitDetailIntent.PileSettled(it)) },
                onFirstFrame = onReady,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = sceneAlpha() * sealing.jarAlpha
                        translationY = -sealing.lift * SealLift.toPx()
                    }
                    .litBy(light, near = true),
            )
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
        // 방금 담은 구슬에서 뻗는 지시선 옆 글줄. 봉인하는 동안은 뺀다
        calloutLabel = callout.takeIf { beads > 0 && !state.isSealing },
        calloutClearance = clearance,
        highlightLatest = true,
        // 벽감의 빛에 맞춘 그림자를 따로 깐다 (nicheJarShadow)
        footShadow = false,
    )
}

/**
 * 부모의 아래 끝(돌 앞 모서리)에 [size] 상자를 세운다. 상자의 가로 가운데가 [centerX] 에 오고,
 * 상자 위에서 [floorFraction] 인 줄이 모서리보다 [above] 만큼 위에 온다.
 */
private fun Modifier.standOnStone(centerX: Dp, size: DpSize, above: Dp, floorFraction: Float): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(Constraints.fixed(size.width.roundToPx(), size.height.roundToPx()))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(
                x = centerX.roundToPx() - placeable.width / 2,
                y = (constraints.maxHeight - above.toPx() - placeable.height * floorFraction).roundToInt(),
            )
        }
    }

private val CalloutTextSize = 11.textDp
private val LoadingJarWidth = 72.dp

/** 봉인한 병이 들려 나가는 높이. */
private val SealLift = 18.dp

/** 장면 상자 맨 위에서 병 입구까지, 보이는 병 높이의 배수. */
private const val LOADING_TOP = 0.365f
private const val SCENE_FADE_MILLIS = 300
private const val NIGHT_SHADOW_LOSS = 0.55f
