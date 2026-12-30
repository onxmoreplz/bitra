package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.WIDE_SHELF_BREAKPOINT_DP
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.model.DayPart

@Composable
internal fun ArchiveRoute(
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onOpenDiary: (year: Int) -> Unit,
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
                is ArchiveSideEffect.NavigateToDiary -> currentOnOpenDiary(effect.year)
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
 * 보관함 (2026-12-30 사용자 요청 "심플하게, 고급스럽게"): 가구 없이 흰 회벽 하나를 옆으로 길게 판 벽감에 다이어리([DiaryAlcove]),
 * 기념일 구슬([BeadAlcove]), 봉인한 병([JarRow])만 놓는다. 병이 많아지면 벽감이 늘고, 작게 촘촘히 놓으며 습관별로 골라 볼 수 있다.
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
                    .mistyTop()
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
    // 습관을 골라도 병의 크기는 그대로다: 칸 수는 모든 병의 수로 정한다
    val columns = jarColumns(state.jars.size, screenWidth)
    val plan = remember(columns, screenWidth) { JarShelfPlan(columns, screenWidth - SIDE_PADDING * 2) }
    val shown = state.shownJars
    val lines = remember(shown, columns, state.zone) { ArchiveReducer.lines(shown, columns, state.zone) }
    val alcove = rememberAlcove(light)
    val look = remember(alcove, images, light) { JarShelfLook(alcove, images.floorShadow, light) }
    val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        contentPadding = PaddingValues(top = LIST_TOP, bottom = LIST_BOTTOM + bottomBar),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "keepsakes") {
            Keepsakes(
                state = state,
                alcove = alcove,
                light = light,
                sideBySide = screenWidth >= WIDE_SHELF_BREAKPOINT_DP.dp,
                onIntent = onIntent,
            )
        }
        item(key = "jars") {
            GroupHeading(
                title = stringResource(R.string.archive_jars),
                detail = jarDetail(state),
                modifier = Modifier.padding(horizontal = SIDE_PADDING),
            )
        }
        if (state.canChooseHabit) {
            item(key = "habits") {
                HabitChoices(state = state, onChoose = { onIntent(ArchiveIntent.ShowHabit(it)) })
            }
        }
        if (lines.isEmpty()) {
            item(key = "empty") {
                EmptyAlcove(
                    text = stringResource(R.string.archive_empty_hint),
                    pictures = alcove,
                    light = light,
                    height = plan.opening,
                    modifier = Modifier.padding(horizontal = SIDE_PADDING),
                )
            }
        }
        items(lines, key = { it.jars.first().key }) { line ->
            JarRow(
                line = line,
                plan = plan,
                look = look,
                zone = state.zone,
                numbered = shown.size < state.jars.size,
                onOpen = { onIntent(ArchiveIntent.OpenJar(it)) },
                modifier = Modifier.padding(horizontal = SIDE_PADDING),
            )
        }
    }
}

/** 다이어리와 구슬의 벽감. 폰에서는 위아래로, 펼친 화면에서는 같은 높이로 나란히 선다. */
@Composable
private fun Keepsakes(
    state: ArchiveState,
    alcove: AlcovePictures,
    light: RoomLight,
    sideBySide: Boolean,
    onIntent: (ArchiveIntent) -> Unit,
) {
    val diaries = remember(state.diaries) { DiaryRow(state.diaries.sortedBy { it.year }) }
    val openDiary = { year: Int -> onIntent(ArchiveIntent.OpenDiary(year)) }
    val openCabinet = { onIntent(ArchiveIntent.OpenBeadCabinet) }
    val gap = StoneFace + GROUP_GAP
    if (sideBySide) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(SIDE_PADDING * 2),
            modifier = Modifier.padding(horizontal = SIDE_PADDING).padding(bottom = gap),
        ) {
            DiaryAlcove(diaries, alcove, light, openDiary, Modifier.weight(1f))
            state.cabinet?.let { BeadAlcove(it, light, openCabinet, Modifier.weight(1f), height = GroupHeight) }
        }
    } else {
        Column(modifier = Modifier.padding(horizontal = SIDE_PADDING)) {
            DiaryAlcove(diaries, alcove, light, openDiary, Modifier.padding(bottom = gap))
            state.cabinet?.let { BeadAlcove(it, light, openCabinet, Modifier.padding(bottom = gap)) }
        }
    }
}

/** "4개 · 메모 16개". 메모를 남기지 않았으면 병의 수만, 병이 없으면 적지 않는다. */
@Composable
private fun jarDetail(state: ArchiveState): String? {
    if (state.jars.isEmpty()) return null
    val count = stringResource(R.string.archive_jar_count, state.jars.size)
    val notes = state.noteCount
    return if (notes == 0) count else count + " · " + pluralStringResource(R.plurals.archive_jar_notes, notes, notes)
}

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

private val LIST_TOP = 28.dp
private val LIST_BOTTOM = 24.dp

/** 한 벽감의 돌에서 다음 제목까지. */
private val GROUP_GAP = 34.dp
