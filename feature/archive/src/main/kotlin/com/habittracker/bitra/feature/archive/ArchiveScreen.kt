package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.isWideShelf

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
 * 보관함 (2026-12-27 다시 짬, 메인 화면과 같던 벽 선반을 바꿈): 흰 벽에서 돌이 왼쪽·오른쪽으로 번갈아 나오고,
 * 돌마다 봉인한 병이 하나씩 크게 선다. 병을 누르면 [JarPageOverlay] 가 그 병과 메모를 보인다.
 * 지난해 다이어리는 맨 위의 긴 돌에 세워 꽂는다. 아직 한 권도 없으면 병 아래에 책을 기다리는 돌이 있다.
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
            Box(modifier = Modifier.weight(1f).clipToBounds()) {
                if (!state.isLoading) Stones(state = state, images = images, onIntent = onIntent)
                UnderHeader()
            }
        }
        JarPageOverlay(state = state, images = images, onIntent = onIntent)
    }
}

@Composable
private fun Stones(state: ArchiveState, images: StoneImages, onIntent: (ArchiveIntent) -> Unit) {
    val perStone = booksPerStone(LocalConfiguration.current.screenWidthDp.dp)
    val diaries = remember(state.diaries, perStone) {
        state.diaries.sortedBy { it.year }.chunked(perStone).map(::DiaryRow)
    }
    // 폭이 넓으면 양쪽 벽의 돌이 한 줄에 나란하다. 오른쪽은 조금 낮게 두어 계단처럼 엇갈린다
    val pairs = remember(state.jars) { state.jars.chunked(PAIR).map(::JarPair) }
    val wide = isWideShelf()
    val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        contentPadding = PaddingValues(
            top = ShadowOverflow,
            bottom = LIST_BOTTOM_PADDING + bottomBar,
        ),
        modifier = Modifier.fillMaxSize().reachingAbove(ShadowOverflow),
    ) {
        if (diaries.isNotEmpty()) {
            item(key = "diaries") {
                DiaryHeading(state.diaries.size, state.diaries.sumOf { it.entries }, Modifier.padding(top = FIRST_GAP))
            }
            items(diaries, key = { "diaries-${it.diaries.first().year}" }) { row ->
                DiaryStone(row = row, images = images, onOpen = { onIntent(ArchiveIntent.OpenDiary(it)) })
            }
        }
        val openJar = { key: String -> onIntent(ArchiveIntent.OpenJar(key)) }
        val gap = if (diaries.isEmpty()) FIRST_GAP else GROUP_GAP
        if (wide) wideJars(state, pairs, images, gap, openJar) else phoneJars(state, images, gap, openJar)
        if (diaries.isEmpty()) {
            item(key = "waiting-heading") { DiaryHeading(0, 0, Modifier.padding(top = GROUP_GAP)) }
            item(key = "waiting") { WaitingDiaryStone(images = images) }
        }
    }
}

/** 폰: 한 줄에 병 하나, 오른쪽 벽과 왼쪽 벽을 번갈아. */
private fun LazyListScope.phoneJars(state: ArchiveState, images: StoneImages, gap: Dp, onOpen: (String) -> Unit) {
    if (state.jars.isEmpty()) {
        item(key = "no-jars") { UnderHeading(state, gap) { EmptyStone(images = images) } }
        return
    }
    items(state.jars.size, key = { state.jars[it].key }) { index ->
        val jar = state.jars[index]
        val place = @Composable {
            JarOnStone(
                jar = jar,
                side = if (index % 2 == 0) StoneSide.Right else StoneSide.Left,
                images = images,
                period = rememberPeriod(jar, state.zone, withYear = state.spansYears),
                onOpen = { onOpen(jar.key) },
            )
        }
        if (index == 0) UnderHeading(state, gap) { place() } else place()
    }
}

/** 펼친 폴드·태블릿: 한 줄에 둘. */
private fun LazyListScope.wideJars(
    state: ArchiveState,
    pairs: List<JarPair>,
    images: StoneImages,
    gap: Dp,
    onOpen: (String) -> Unit,
) {
    if (pairs.isEmpty()) {
        item(key = "no-jars") { UnderHeading(state, gap) { EmptyStone(images = images) } }
        return
    }
    item(key = "jars") { JarHeading(state.jars.size, state.noteCount, Modifier.padding(top = gap)) }
    items(pairs, key = { it.jars.first().key }) { pair ->
        Row(modifier = Modifier.fillMaxWidth()) {
            pair.jars.forEachIndexed { index, jar ->
                JarOnStone(
                    jar = jar,
                    side = if (index == 0) StoneSide.Left else StoneSide.Right,
                    images = images,
                    period = rememberPeriod(jar, state.zone, withYear = state.spansYears),
                    onOpen = { onOpen(jar.key) },
                    modifier = Modifier.weight(1f).padding(top = if (index == 0) 0.dp else STAIR),
                )
            }
            if (pair.jars.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
    }
}

/** 첫 돌과 묶음 제목은 한 칸이다: 제목은 왼쪽 벽 위에, 병은 오른쪽에서 제목 옆까지 올라온다. */
@Composable
private fun UnderHeading(state: ArchiveState, gap: Dp, content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(top = gap)) {
        Box(modifier = Modifier.padding(top = HEADING_ROOM)) { content() }
        JarHeading(state.jars.size, state.noteCount)
    }
}

/** 봉인한 병이 아직 없을 때: 빈 돌에 구슬 한 알과 안내. */
@Composable
private fun EmptyStone(images: StoneImages) {
    OnStone(
        side = StoneSide.Right,
        images = images,
        standing = {
            Image(
                painter = painterResource(R.drawable.archive_bead),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = ShadowCentre - BEAD_CENTRE, y = ShadowEdge - BEAD_EDGE)
                    .size(BEAD_WIDTH, BEAD_HEIGHT),
            )
        },
    ) {
        WallNote(text = stringResource(R.string.archive_empty_hint))
    }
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

/**
 * 목록을 화면보다 [extra] 만큼 위까지 늘인다. 돌 그림자는 제 칸 아래로 넘치는데, 칸이 화면 위로 다 나가면 목록이 그 칸을
 * 걷어 남아 있던 그림자가 뚝 사라진다. 칸이 그림자까지 다 나간 뒤에 걷히게 한다.
 */
private fun Modifier.reachingAbove(extra: Dp): Modifier = layout { measurable, constraints ->
    val above = extra.roundToPx()
    val tall = constraints.maxHeight + above
    val placeable = measurable.measure(constraints.copy(minHeight = tall, maxHeight = tall))
    layout(placeable.width, constraints.maxHeight) { placeable.place(0, -above) }
}

private const val PAIR = 2
private val MIST = 20.dp
internal val SIDE_PADDING = 24.dp

/** 머리줄과 첫 묶음 사이, 묶음과 묶음 사이. */
private val FIRST_GAP = 16.dp
private val GROUP_GAP = 64.dp

/** 첫 병이 묶음 제목보다 내려오는 만큼. */
private val HEADING_ROOM = 26.dp
private val STAIR = 72.dp
private val LIST_BOTTOM_PADDING = 104.dp

// 구슬 그림 (100×58dp): 구슬 가운데는 왼쪽에서 30dp, 돌 앞 모서리는 위에서 44dp
private val BEAD_WIDTH = 100.dp
private val BEAD_HEIGHT = 58.dp
private val BEAD_CENTRE = 30.dp
private val BEAD_EDGE = 44.dp
