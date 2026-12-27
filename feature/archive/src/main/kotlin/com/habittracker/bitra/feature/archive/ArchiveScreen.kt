package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader

@Composable
internal fun ArchiveRoute(
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onOpenDiary: (year: Int) -> Unit,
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
    ArchiveScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/**
 * 보관함 (2026-12-27): 맨 위 돌에는 지난해 다이어리가 늘 꽂혀 있고, 그 아래 흰 바닥에 봉인한 병이 나란히 선다.
 * 병이 많아지면 작게 촘촘히 놓고 습관별로 골라 볼 수 있다. 병을 누르면 [JarPageOverlay] 가 그 병과 메모를 보인다.
 */
@Composable
internal fun ArchiveScreen(
    state: ArchiveState,
    onIntent: (ArchiveIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PlasterWall(modifier = Modifier.matchParentSize())
        val images = rememberStoneImages()
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
        ) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.archive_back),
                onBack = onBack,
                title = stringResource(R.string.archive_title),
            )
            BoxWithConstraints(modifier = Modifier.weight(1f).clipToBounds()) {
                val width = maxWidth
                if (!state.isLoading) {
                    Collection(state = state, images = images, screenWidth = width, onIntent = onIntent)
                }
                UnderHeader()
            }
        }
        JarPageOverlay(state = state, images = images, onIntent = onIntent)
    }
}

@Composable
private fun Collection(
    state: ArchiveState,
    images: StoneImages,
    screenWidth: Dp,
    onIntent: (ArchiveIntent) -> Unit,
) {
    val diaries = remember(state.diaries) { DiaryRow(state.diaries.sortedBy { it.year }) }
    // 습관을 골라도 병의 크기는 그대로다: 칸 수는 모든 병의 수로 정한다
    val columns = jarColumns(state.jars.size, screenWidth)
    val shown = state.shownJars
    val lines = remember(shown, columns, state.zone) { ArchiveReducer.lines(shown, columns, state.zone) }
    val jarHeight = ((screenWidth - GridSide * 2) / columns * JAR_TO_CELL).coerceAtMost(TallestJar)
    val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        contentPadding = PaddingValues(top = LIST_TOP, bottom = LIST_BOTTOM_PADDING + bottomBar),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "diaries") {
            // 병 묶음의 제목은 돌 그림자 옆 빈 벽에 올려 적는다. 책이 많아 돌이 길면 그림자 아래로 내린다
            val longStone = diaryStoneLength(diaries.diaries.size, screenWidth) > screenWidth * LONG_STONE
            Box {
                DiaryStone(
                    row = diaries,
                    images = images,
                    screenWidth = screenWidth,
                    onOpen = { onIntent(ArchiveIntent.OpenDiary(it)) },
                )
                GroupHeading(
                    title = stringResource(R.string.archive_jars),
                    detail = jarDetail(state),
                    modifier = Modifier.padding(
                        top = BookRoom + if (longStone) BelowBooks else BESIDE_SHADOW,
                        bottom = HEADING_BOTTOM,
                    ),
                )
            }
        }
        if (state.canChooseHabit) {
            item(key = "habits") { HabitChoices(state = state, onChoose = { onIntent(ArchiveIntent.ShowHabit(it)) }) }
        }
        if (state.jars.isEmpty()) item(key = "no-jars") { WaitingBead() }
        items(lines, key = { it.jars.first().key }) { line ->
            JarRow(
                line = line,
                columns = columns,
                jarHeight = jarHeight,
                images = images,
                zone = state.zone,
                numbered = shown.size < state.jars.size,
                onOpen = { onIntent(ArchiveIntent.OpenJar(it)) },
            )
        }
    }
}

/** "4개 · 메모 16개". 메모를 남기지 않았으면 병의 수만, 병이 없으면 언제 놓이는지 알린다. */
@Composable
private fun jarDetail(state: ArchiveState): String {
    if (state.jars.isEmpty()) return stringResource(R.string.archive_empty_hint)
    val count = stringResource(R.string.archive_jar_count, state.jars.size)
    val notes = state.noteCount
    return if (notes == 0) count else count + " · " + pluralStringResource(R.plurals.archive_jar_notes, notes, notes)
}

/** 봉인한 병이 아직 없을 때 바닥에 놓인 구슬 한 알. */
@Composable
private fun WaitingBead() {
    Image(
        painter = painterResource(R.drawable.archive_bead),
        contentDescription = null,
        modifier = Modifier.padding(start = SIDE_PADDING).size(BEAD_WIDTH, BEAD_HEIGHT),
    )
}

/** 머리줄 아래로 지나가는 병과 글이 뚝 잘려 보이지 않게, 벽의 흰색으로 스며들게 덮는다. */
@Composable
internal fun BoxScope.UnderHeader() {
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(MIST)
            .background(Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0f)))),
    )
}

private val MIST = 20.dp
internal val SIDE_PADDING = 24.dp

/** 병 높이 ÷ 칸 너비. 넓은 칸에서는 [TallestJar] 에서 멈춘다. */
private const val JAR_TO_CELL = 1.05f
private val TallestJar = 128.dp

/** 돌이 화면 폭의 이만큼보다 길면 병 묶음의 제목이 돌 그림자와 겹친다. */
private const val LONG_STONE = 0.55f
private val BESIDE_SHADOW = 58.dp

private val LIST_TOP = 8.dp
private val HEADING_BOTTOM = 8.dp
private val LIST_BOTTOM_PADDING = 40.dp

private val BEAD_WIDTH = 100.dp
private val BEAD_HEIGHT = 58.dp
