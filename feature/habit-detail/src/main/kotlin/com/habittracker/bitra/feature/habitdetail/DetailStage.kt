package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.center
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.lampLit

/**
 * 상세 화면의 무대 (2026-12-28 시안 2 "벽감"): 흰 벽을 파낸 자리에 병 하나와 오늘 담을 구슬만 두고, 그 아래에 이름과 담은 수를 적는다.
 * 벽감은 남는 높이에 맞춰 늘고 준다. 다 들어가지 않는 화면(가로·분할)에서는 스크롤하고, 맨 아래 버튼은 늘 보인다.
 */
@Composable
internal fun DetailStage(
    state: HabitDetailState,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val header = statusBarHeight() + HeaderHeight
    SubcomposeLayout(modifier = modifier.fillMaxSize()) { constraints ->
        val screen = Constraints.fixed(constraints.maxWidth, constraints.maxHeight)
        // 버튼 자리의 높이를 먼저 알아야 벽감과 글이 쓸 높이가 정해진다
        val action = subcompose(StageSlot.ACTION) {
            ActionBar(state = state, light = light, overContent = scroll.overflows, onIntent = onIntent)
        }.first().measure(screen.copy(minHeight = 0))
        val metrics = NicheMetrics(constraints.maxWidth.toDp())
        val wall = subcompose(StageSlot.WALL) {
            NicheStage(
                state = state,
                metrics = metrics,
                light = light,
                header = header,
                footer = action.height.toDp(),
                onIntent = onIntent,
                modifier = Modifier.verticalScroll(scroll),
            )
        }.first().measure(screen)
        layout(constraints.maxWidth, constraints.maxHeight) {
            wall.place(0, 0)
            action.place(0, constraints.maxHeight - action.height)
        }
    }
}

private enum class StageSlot { ACTION, WALL }

/** 내용이 화면보다 길어 버튼 뒤로 지나가는가. 재기 전의 값은 끝없이 큰 수다. */
private val ScrollState.overflows: Boolean get() = maxValue in 1 until Int.MAX_VALUE

@Composable
private fun NicheStage(
    state: HabitDetailState,
    metrics: NicheMetrics,
    light: RoomLight,
    header: Dp,
    footer: Dp,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scenery = rememberNicheScenery(metrics.kind, light)
    StageLayout(
        metrics = metrics,
        header = header,
        footer = footer,
        walls = { NicheSlice.entries.forEach { WallSlice(scenery, it, state, metrics, light) } },
        stone = { OnStone(state = state, metrics = metrics, light = light, onIntent = onIntent) },
        caption = { JarCaption(state = state, metrics = metrics, light = light, onIntent = onIntent) },
        modifier = modifier,
    )
}

/**
 * 벽 세 조각([walls])과 돌 위의 물건([stone]), 그 아래의 글([caption])을 놓는다.
 * 최소 높이(화면 높이)에서 [header] 와 [footer] 를 뺀 자리를 나눠 쓰고, 벽은 버튼 뒤까지 이어진다.
 */
@Composable
private fun StageLayout(
    metrics: NicheMetrics,
    header: Dp,
    footer: Dp,
    walls: @Composable () -> Unit,
    stone: @Composable () -> Unit,
    caption: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(walls, stone, caption), modifier = modifier) { (slices, stones, captions), constraints ->
        val width = constraints.maxWidth
        val text = captions.first().measure(Constraints.fixedWidth(width))
        val face = metrics.at(NicheArt.STONE_FACE)
        val taken = (header + face + footer).roundToPx() + text.height
        val fit = metrics.fit(room = (constraints.minHeight - taken).toDp())
        val top = (header + fit.gap).roundToPx()
        val edge = top + fit.niche.roundToPx()
        val textTop = edge + (face + fit.captionGap).roundToPx()
        val height = maxOf(constraints.minHeight, textTop + text.height + footer.roundToPx())
        // 벽을 나누는 줄: 둥근 두 귀 아래와, 병이 선 자리 위
        val cuts = listOf(
            0,
            top + metrics.at(NicheArt.CROWN).roundToPx(),
            edge - metrics.at(NicheArt.FOOT).roundToPx(),
            height,
        )
        val backs = slices.mapIndexed { i, slice -> slice.measure(Constraints.fixed(width, cuts[i + 1] - cuts[i])) }
        val things = stones.first().measure(Constraints.fixed(width, edge))
        layout(width, height) {
            // 맨 위 조각에 건 종이는 아래 조각 위로 늘어진다
            backs.forEachIndexed { i, slice -> slice.place(0, cuts[i], zIndex = -i.toFloat()) }
            things.place(0, 0)
            text.place(0, textTop)
        }
    }
}

/** 벽 한 조각. 맨 위 조각에는 시작한 날을 적은 종이가 벽감 옆에 걸린다. */
@Composable
private fun WallSlice(
    scenery: NicheScenery,
    slice: NicheSlice,
    state: HabitDetailState,
    metrics: NicheMetrics,
    light: RoomLight,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().nicheWall(scenery, slice, light)) {
        val start = state.startDate
        if (slice == NicheSlice.CROWN && start != null && !state.isLoading && !state.isMissing) {
            StartTag(
                startDate = start,
                metrics = metrics,
                modifier = Modifier
                    // 종이는 이 조각의 아래 끝을 넘어 걸리므로, 크기를 다 받게 위에서부터 내려 놓는다
                    .align(Alignment.BottomStart)
                    .offset(
                        x = metrics.at(metrics.kind.spots.tagX - StartTagArt.WIDTH / 2),
                        y = metrics.at(StartTagArt.HEIGHT - StartTagArt.NAIL_Y - NAIL_ABOVE_NICHE - NicheArt.CROWN),
                    )
                    .lampLit(light) { Lamp(center = size.center, radius = size.maxDimension * TAG_LAMP_REACH) },
            )
        }
    }
}

@Composable
private fun statusBarHeight(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/** 상태 바 아래 머리줄(뒤로·날짜·메뉴)의 높이. */
private val HeaderHeight = 56.dp

/** 시작한 날을 건 핀은 벽감 윗선보다 이만큼 위에 있다 (그림 dp). */
private const val NAIL_ABOVE_NICHE = 18f

/** 벽에 건 종이는 밤에도 글자가 읽히게 온통 등 아래에 둔다. */
private const val TAG_LAMP_REACH = 3f
