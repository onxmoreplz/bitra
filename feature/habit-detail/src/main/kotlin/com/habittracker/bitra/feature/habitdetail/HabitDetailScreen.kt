package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.jarscene.JarScene
import com.habittracker.bitra.core.jarscene.JarSceneState
import com.habittracker.bitra.core.model.JarProgress
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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

    HabitDetailScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack, modifier = modifier)
}

@Composable
internal fun HabitDetailScreen(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // 처음 그릴 때의 구슬 수로 미리 쌓으므로, 데이터가 오기 전에는 장면을 만들지 않는다
        if (!state.isLoading && !state.isMissing) {
            JarScene(
                state = JarSceneState(
                    beadCount = state.beadsInJar,
                    beadStyle = state.beadStyle,
                    completedJars = state.progress.completedJars,
                    restingPositions = state.jarDrops.map { it.restingPosition },
                ),
                onPileSettle = { onIntent(HabitDetailIntent.PileSettled(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SCENE_HEIGHT),
            )
        }
        BackButton(onBack = onBack)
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
                state.isLoading -> Box(Modifier.padding(top = 48.dp).fillMaxWidth(), Alignment.TopCenter) {
                    CircularProgressIndicator()
                }
                state.isMissing -> Text(
                    text = stringResource(R.string.habit_detail_missing),
                    modifier = Modifier.padding(24.dp),
                )
                else -> HabitSheet(state = state, onIntent = onIntent)
            }
        }
        state.boardYear?.let { year ->
            YearBoardDialog(
                year = year,
                beadDays = remember(state.beadsByDay) { BeadDays(state.beadsByDay.keys) },
                canShowPrevious = year > (state.firstBoardYear ?: year),
                canShowNext = year < (state.today?.year ?: year),
                onIntent = onIntent,
            )
        }
    }
}

@Composable
private fun BackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backLabel = stringResource(R.string.habit_detail_back_description)
    Surface(
        onClick = onBack,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = modifier
            // 장면은 상태 바 뒤까지 꽉 채우고, 버튼만 상태 바 아래로 내린다
            .statusBarsPadding()
            .padding(start = 12.dp, top = 8.dp)
            .size(44.dp)
            .semantics { contentDescription = backLabel },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = stringResource(R.string.habit_detail_back), style = MaterialTheme.typography.titleMedium)
        }
    }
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
        SheetHeader(state = state)
        TextButton(
            onClick = { onIntent(HabitDetailIntent.OpenYearBoard) },
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(
                text = stringResource(R.string.habit_detail_open_board),
                textDecoration = TextDecoration.Underline,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        SheetActions(
            state = state,
            onIntent = onIntent,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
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
            Text(
                text = stringResource(R.string.habit_detail_count, state.beadsInJar, JarProgress.BEADS_PER_JAR),
                style = MaterialTheme.typography.displaySmall,
            )
        }
        Text(
            text = stringResource(
                R.string.habit_detail_meta,
                state.startDate?.format(DATE_FORMAT).orEmpty(),
                state.dayCount ?: 0L,
                state.todayBeads,
                state.progress.completedJars,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = stringResource(R.string.habit_detail_dropped), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { onIntent(HabitDetailIntent.UndoLastBead) }) {
                    Text(text = stringResource(R.string.habit_detail_undo), textDecoration = TextDecoration.Underline)
                }
            }
        }
        if (state.isJarFullPending) {
            Text(
                text = stringResource(R.string.habit_detail_jar_full),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        Button(
            onClick = {
                onIntent(if (state.isJarFullPending) HabitDetailIntent.StartNewJar else HabitDetailIntent.DropBead)
            },
            enabled = state.canDropBead || state.isJarFullPending,
            shape = RoundedCornerShape(27.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            val label = if (state.isJarFullPending) R.string.habit_detail_new_jar else R.string.habit_detail_drop
            Text(text = stringResource(label), style = MaterialTheme.typography.labelLarge)
        }
    }
}

private const val UNDO_VISIBLE_MILLIS = 4_000L
private val SCENE_HEIGHT = 560.dp
private val SHEET_OVERLAP = 32.dp
private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

@Preview
@Composable
private fun HabitDetailScreenPreview() {
    HabitTrackerTheme {
        HabitDetailScreen(
            state = HabitDetailState(
                isLoading = false,
                title = "아침 스트레칭",
                subtitle = "굳은 몸을 깨우는 10분",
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
