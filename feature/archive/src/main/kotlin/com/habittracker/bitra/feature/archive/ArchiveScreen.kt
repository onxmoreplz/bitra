package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryHalf

@Composable
internal fun ArchiveRoute(
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onOpenDiary: (book: DiaryHalf) -> Unit,
    dayPart: DayPart?,
    viewModel: ArchiveViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenHabit by rememberUpdatedState(onOpenHabit)
    val currentOnOpenDiary by rememberUpdatedState(onOpenDiary)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is ArchiveSideEffect.NavigateToHabit -> currentOnOpenHabit(effect.habitId)
                is ArchiveSideEffect.NavigateToDiary -> currentOnOpenDiary(effect.book)
            }
        }
    }
    ArchiveScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
        light = rememberCloseUpLight(dayPart),
    )
    NightSystemBars(night = dayPart == DayPart.NIGHT)
}

/**
 * 보관함 (2027-01-02 사용자 시안): 회벽 맨 위에 구슬 장식장이 매립되어 있고([BeadsWall]), 그 아래 다이어리를 꽂은
 * 오크 선반([DiaryWallSection])과 봉인한 병을 둔 오크 장([JarRow])이 걸린다. 병이 많아지면 층이 늘고, 습관별로 골라 볼 수 있다.
 * 병을 누르면 [JarPageOverlay] 가 그 병과 메모를 보인다.
 */
@Composable
internal fun ArchiveScreen(
    state: ArchiveState,
    onIntent: (ArchiveIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
) {
    // 화면 전체가 벽이라 글과 아이콘이 모두 벽의 글자색을 따른다
    RoomInk(light, daySoft = PlasterSoft) {
        ArchiveRoom(state = state, light = light, onIntent = onIntent, onBack = onBack, modifier = modifier)
    }
}

@Composable
private fun ArchiveRoom(
    state: ArchiveState,
    light: RoomLight,
    onIntent: (ArchiveIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PlasterWall(light = light, modifier = Modifier.matchParentSize())
        val images = rememberStoneImages()
        Column(modifier = Modifier.fillMaxSize()) {
            // 벽이 상태 바 뒤까지 이어지고, 머리줄은 그 위에 바탕 없이 얹는다
            BitraScreenHeader(
                backDescription = stringResource(R.string.archive_back),
                onBack = onBack,
                title = stringResource(R.string.archive_title),
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .clipToBounds()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                val width = maxWidth
                if (!state.isLoading) {
                    Collection(state = state, images = images, light = light, screenWidth = width, onIntent = onIntent)
                }
            }
        }
        JarPageOverlay(state = state, images = images, light = light, onIntent = onIntent)
        BeadCabinetOverlay(cabinet = state.cabinet, light = light, onIntent = onIntent)
    }
}

@Composable
private fun Collection(
    state: ArchiveState,
    images: StoneImages,
    light: RoomLight,
    screenWidth: Dp,
    onIntent: (ArchiveIntent) -> Unit,
) {
    val plan = remember(screenWidth) { CasePlan(screenWidth) }
    val shown = state.shownJars
    val lines = remember(shown, state.zone) { ArchiveReducer.lines(shown, CASE_COLUMNS, state.zone) }
    val case = rememberCaseImages()
    val look = remember(case, images, light) { JarShelfLook(case, images.floorShadow, light) }
    val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(verticalArrangement = FloorAtBottom, modifier = Modifier.fillMaxSize().mistyTop()) {
        item(key = "beads") { BeadsWall(state = state, light = light, plan = plan, onIntent = onIntent) }
        item(key = "diaries") { DiaryWallSection(state = state, light = light, plan = plan, onIntent = onIntent) }
        item(key = "jars") { JarsHeading(state = state, start = plan.side) }
        if (state.canChooseHabit) {
            item(key = "habits") {
                HabitChoices(
                    state = state,
                    onChoose = { onIntent(ArchiveIntent.ShowHabit(it)) },
                    modifier = Modifier.padding(bottom = CHOICES_BOTTOM),
                )
            }
        }
        item(key = "top") {
            Spacer(modifier = Modifier.fillMaxWidth().height(plan.topHeight).caseTop(case.top, plan, light))
        }
        itemsIndexed(
            items = lines,
            key = { index, line -> line.jars.firstOrNull()?.jar?.key ?: "empty$index" },
        ) { index, line ->
            if (state.jars.isEmpty() && index == 0) {
                EmptyBay(plan = plan, look = look)
            } else {
                JarRow(
                    line = line,
                    index = index,
                    plan = plan,
                    look = look,
                    zone = state.zone,
                    onOpen = { onIntent(ArchiveIntent.OpenJar(it)) },
                )
            }
        }
        item(key = "foot") { Spacer(modifier = Modifier.fillMaxWidth().caseFoot(case.foot, plan, light)) }
        item(key = "floor") { ArchiveFloor(case.floor, light, bottomBar) }
    }
}

/** "완성한 병 4개". */
@Composable
private fun JarsHeading(state: ArchiveState, start: Dp) = GroupHeading(
    title = stringResource(R.string.archive_jars),
    detail = stringResource(R.string.archive_jar_count, state.jars.size),
    start = start,
    modifier = Modifier.padding(top = HEADING_TOP, bottom = HEADING_BOTTOM),
)

/** 머리줄 아래로 지나가는 병과 글이 뚝 잘려 보이지 않게 위 끝을 벽으로 스며들게 한다. 벽의 밝기가 시간대마다 달라 색으로 덮지 않고 지운다. */
internal fun Modifier.mistyTop(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = MIST.toPx()),
            size = Size(size.width, MIST.toPx()),
            blendMode = BlendMode.DstIn,
        )
    }

private val MIST = 20.dp
internal val SIDE_PADDING = 24.dp

private val HEADING_TOP = 10.dp
private val HEADING_BOTTOM = 8.dp
private val CHOICES_BOTTOM = 4.dp
