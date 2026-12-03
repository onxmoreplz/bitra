package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.habittracker.bitra.core.designsystem.component.BitraLoadingIndicator
import com.habittracker.bitra.core.designsystem.component.BitraTextLink
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneState
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun HabitDetailRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // 되돌리기 안내는 잠시 보였다가 사라진다. 시간 흐름은 UI가 소유한다 (MVI-05)
    LaunchedEffect(state.showUndo, state.totalBeads) {
        if (state.showUndo) {
            delay(UNDO_VISIBLE_MILLIS)
            viewModel.onIntent(HabitDetailIntent.DismissUndo)
        }
    }

    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                HabitDetailSideEffect.HabitDeleted -> currentOnBack()
            }
        }
    }

    HabitDetailScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack, modifier = modifier)
}

@Composable
internal fun HabitDetailScreen(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 3D 장면은 투명하게 지워지므로 그 뒤를 화면 바탕색으로 칠한다 (안 칠하면 창 기본 배경 #FAFAFA 가 비친다)
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SceneWithLoading(
            state = state,
            onIntent = onIntent,
            // 봉인하며 선반(시트) 쪽으로 내려가는 동안은 시트 위에 그린다 (zIndex는 형제끼리만 통한다)
            modifier = Modifier.zIndex(if (state.isSealing) 1f else 0f),
        )
        BackButton(onBack = onBack)
        if (!state.isLoading && !state.isMissing) {
            HabitMenu(
                onIntent = onIntent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 20.dp, top = 8.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 8.dp,
            // 시트가 장면 아래쪽을 살짝 덮고 화면 끝까지 차도록 위쪽 여백으로 위치를 잡는다
            modifier = Modifier
                .fillMaxSize()
                .padding(top = SCENE_HEIGHT - SHEET_OVERLAP),
        ) {
            when {
                // 불러오는 동안은 위쪽 병 자리에 로딩 병을 띄우고 시트는 비워 둔다
                state.isLoading -> Unit
                state.isMissing -> Text(
                    text = stringResource(R.string.habit_detail_missing),
                    modifier = Modifier.padding(24.dp),
                )
                else -> HabitSheet(state = state, onIntent = onIntent)
            }
        }
        state.edit?.let { form -> EditHabitDialog(form = form, onIntent = onIntent) }
        if (state.confirmingDelete) {
            DeleteHabitDialog(title = state.title, onIntent = onIntent)
        }
        if (state.boardYear != null) {
            YearBoardDialog(
                state = state,
                beadDays = remember(state.beadsByDay) { BeadDays(state.beadsByDay.keys) },
                onIntent = onIntent,
            )
        }
    }
}

/**
 * 3D 병 장면과 그 자리의 로딩 병. 데이터를 불러오는 동안과 장면이 첫 프레임을 그리기 전까지
 * 같은 로딩 병 하나를 이어서 보여주고, 장면이 나타나면 둘을 겹쳐 바꾼다.
 */
@Composable
private fun SceneWithLoading(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 3D 장면이 첫 프레임을 그렸는지. 그 전까지 장면은 투명하고 로딩 병이 자리를 지킨다
    var sceneReady by remember { mutableStateOf(false) }
    val sceneAlpha by animateFloatAsState(
        targetValue = if (sceneReady) 1f else 0f,
        animationSpec = tween(SCENE_FADE_MILLIS),
        label = "sceneFadeIn",
    )
    Box(modifier = modifier.fillMaxWidth()) {
        // 처음 그릴 때의 구슬 수로 미리 쌓으므로, 데이터가 오기 전에는 장면을 만들지 않는다
        if (!state.isLoading && !state.isMissing) {
            JarSceneArea(
                state = state,
                onIntent = onIntent,
                onFirstFrame = { sceneReady = true },
                modifier = Modifier.graphicsLayer { alpha = sceneAlpha },
            )
        }
        // 데이터를 불러오는 동안과 3D 장면이 준비되는 동안을 한 로딩 병으로 이어서 보여준다 (중간에 다시 그려지지 않음).
        // 장면이 나타나면 로딩 병은 그만큼 천천히 사라져 둘이 겹쳐 바뀐다
        AnimatedVisibility(
            visible = !state.isMissing && !sceneReady,
            enter = EnterTransition.None,
            exit = fadeOut(tween(SCENE_FADE_MILLIS)),
        ) {
            BitraLoadingIndicator(
                contentDescription = stringResource(R.string.habit_detail_loading),
                size = LOADING_JAR_WIDTH,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SCENE_HEIGHT - SHEET_OVERLAP),
            )
        }
    }
}

@Composable
private fun JarSceneArea(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    onFirstFrame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SealingBox(
        isSealing = state.isSealing,
        onFinish = { onIntent(HabitDetailIntent.SealingFinished) },
        modifier = modifier
            .fillMaxWidth()
            .height(SCENE_HEIGHT),
    ) {
        JarScene(
            state = JarSceneState(
                beadCount = state.beadsInJar,
                beadStyle = state.beadStyle,
                beadCapacity = state.jarSize.beads,
                sealed = state.isSealing,
                restingPositions = state.jarDrops.map { it.restingPosition },
                soundsEnabled = state.feedback.soundsEnabled,
                hapticsEnabled = state.feedback.hapticsEnabled,
            ),
            onPileSettle = { onIntent(HabitDetailIntent.PileSettled(it)) },
            onFirstFrame = onFirstFrame,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun BackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BitraRoundButton(
        symbol = stringResource(R.string.habit_detail_back),
        contentDescription = stringResource(R.string.habit_detail_back_description),
        onClick = onBack,
        contentAlignment = Alignment.CenterStart,
        // 장면은 상태 바 뒤까지 꽉 채우고, 버튼만 상태 바 아래로 내린다
        modifier = modifier
            .statusBarsPadding()
            .padding(start = 20.dp, top = 8.dp),
    )
}

@Composable
private fun HabitSheet(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 16.dp),
    ) {
        // 글자를 크게 키워도 버튼이 잘리지 않도록 위쪽(이름·수·선반)만 스크롤하고 버튼은 아래에 고정한다
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            SheetHeader(state = state)
            ShelfRow(
                jars = state.shelfJars,
                capacity = state.jarSize.beads,
                beadStyle = state.beadStyle,
                modifier = Modifier.padding(top = 20.dp),
            )
        }
        SheetActions(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

@Composable
private fun SheetHeader(
    state: HabitDetailState,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = state.title, style = MaterialTheme.typography.titleLarge)
                state.subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val countDescription = pluralStringResource(
                R.plurals.habit_detail_count_description,
                state.beadsInJar,
                state.beadsInJar,
                state.jarSize.beads,
            )
            Text(
                text = stringResource(R.string.habit_detail_count, state.beadsInJar, state.jarSize.beads),
                style = MaterialTheme.typography.displaySmall,
                // "86/100" 대신 문장으로 읽고, 구슬을 담을 때마다 바뀐 수를 알린다
                modifier = Modifier.semantics {
                    contentDescription = countDescription
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }
        Text(
            text = stringResource(
                R.string.habit_detail_meta,
                state.startDate?.format(DATE_FORMAT).orEmpty(),
                state.todayBeads,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        if (state.isJarFullPending) {
            Text(
                text = stringResource(R.string.habit_detail_jar_full),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = stringResource(R.string.habit_detail_jar_full_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SheetActions(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        if (state.showUndo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(text = stringResource(R.string.habit_detail_dropped), style = MaterialTheme.typography.bodyMedium)
                BitraTextLink(
                    text = stringResource(R.string.habit_detail_undo),
                    onClick = { onIntent(HabitDetailIntent.UndoLastBead) },
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
        if (state.isDailyLimitReached && !state.isJarFullPending) {
            Text(
                text = (state.dailyLimit ?: 0).let {
                    pluralStringResource(R.plurals.habit_detail_daily_limit_reached, it, it)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        if (!state.isJarFullPending) {
            BitraSecondaryButton(
                text = stringResource(R.string.habit_detail_open_board),
                onClick = { onIntent(HabitDetailIntent.OpenYearBoard) },
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        val label = if (state.isJarFullPending) R.string.habit_detail_seal else R.string.habit_detail_drop
        BitraButton(
            text = stringResource(label),
            onClick = {
                onIntent(if (state.isJarFullPending) HabitDetailIntent.SealJar else HabitDetailIntent.DropBead)
            },
            enabled = state.canDropBead || (state.isJarFullPending && !state.isSealing),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val UNDO_VISIBLE_MILLIS = 4_000L
// 선반을 시트에 넣으려고 560 → 500 (2026-12-03)
private val SCENE_HEIGHT = 500.dp
private val SHEET_OVERLAP = 32.dp
private val LOADING_JAR_WIDTH = 72.dp
private const val SCENE_FADE_MILLIS = 300
// 기기 언어에 맞는 날짜 표기 (영어 "Dec 2, 2026", 한국어 "2026. 12. 2.")
private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

@Preview
@Composable
private fun HabitDetailScreenPreview() {
    HabitTrackerTheme {
        HabitDetailScreen(
            state = HabitDetailState(
                isLoading = false,
                title = "Morning stretch",
                subtitle = "Ten minutes to wake up",
                startDate = LocalDate.of(2026, 10, 20),
                today = LocalDate.of(2026, 12, 1),
                totalBeads = 135,
                todayBeads = 3,
                showUndo = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
