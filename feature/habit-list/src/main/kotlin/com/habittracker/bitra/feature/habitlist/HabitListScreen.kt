package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarProgress
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HEADER_DATE = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)
private val DoneToday = Color(0xFF46563A)
private val ShelfTop = Color(0xFFDCC6A3)
private val ShelfEdge = Color(0xFFC7AC84)

@Composable
internal fun HabitListRoute(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val currentOnOpenHabit by rememberUpdatedState(onOpenHabit)
    val currentOnCreateHabit by rememberUpdatedState(onCreateHabit)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitListSideEffect.NavigateToDetail -> currentOnOpenHabit(effect.habitId)
                HabitListSideEffect.NavigateToCreate -> currentOnCreateHabit()
                HabitListSideEffect.ShowSignInRequired ->
                    snackbarHostState.showSnackbar(context.getString(R.string.habit_list_sign_in_required))
                HabitListSideEffect.ShowUpgradeRequired ->
                    snackbarHostState.showSnackbar(context.getString(R.string.habit_list_upgrade_required))
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HabitListScreen(state = state, onIntent = viewModel::onIntent)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 80.dp),
        )
    }
}

@Composable
internal fun HabitListScreen(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // 엣지투엣지: 상태 바·내비게이션 바만큼 안쪽으로 들인다
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            ListHeader(state = state, onIntent = onIntent)
            when {
                state.isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.habits.isEmpty() -> EmptyShelf(
                    onCreate = { onIntent(HabitListIntent.CreateHabit) },
                    modifier = Modifier.weight(1f),
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                ) {
                    items(state.habits, key = { it.id }) { habit ->
                        ShelfJar(habit = habit, onClick = { onIntent(HabitListIntent.OpenHabit(habit.id)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ListHeader(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                state.today?.let {
                    Text(
                        text = it.format(HEADER_DATE),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.habit_list_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (state.habits.isNotEmpty()) {
                val createLabel = stringResource(R.string.habit_list_create)
                OutlinedIconButton(
                    onClick = { onIntent(HabitListIntent.CreateHabit) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.semantics { contentDescription = createLabel },
                ) {
                    Text(text = "+", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        if (state.habits.isNotEmpty()) {
            Text(
                text = stringResource(R.string.habit_list_today_summary, state.habits.size, state.habitsDoneToday),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** 선반 위의 병 하나: 병 → 선반 → 이름 → 담은 수 → 오늘 여부. */
@Composable
private fun ShelfJar(
    habit: HabitCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        JarThumbnail(
            beadsInJar = habit.beadsInCurrentJar,
            beadStyle = habit.beadStyle,
            modifier = Modifier.width(112.dp),
        )
        Shelf(modifier = Modifier.fillMaxWidth().offset(y = (-4).dp))
        Text(
            text = habit.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp),
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = habit.beadsInCurrentJar.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.habit_list_of_jar, JarProgress.BEADS_PER_JAR),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, bottom = 3.dp),
            )
        }
        Text(
            text = if (habit.todayBeads > 0) {
                stringResource(R.string.habit_list_today_beads, habit.todayBeads)
            } else {
                stringResource(R.string.habit_list_today_none)
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (habit.todayBeads > 0) DoneToday else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
}

@Composable
private fun Shelf(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(9.dp)
            .background(ShelfEdge, RoundedCornerShape(2.dp))
            .padding(bottom = 2.dp)
            .background(ShelfTop, RoundedCornerShape(2.dp)),
    )
}

@Composable
private fun EmptyShelf(
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
    ) {
        JarThumbnail(beadsInJar = 0, beadStyle = BeadStyle.ALTERNATING, modifier = Modifier.width(120.dp))
        Shelf(modifier = Modifier.width(180.dp).offset(y = (-4).dp))
        Text(
            text = stringResource(R.string.habit_list_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 20.dp),
        )
        Button(
            onClick = onCreate,
            shape = RoundedCornerShape(27.dp),
            modifier = Modifier.padding(top = 24.dp).height(54.dp),
        ) {
            Text(text = stringResource(R.string.habit_list_create_first), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview
@Composable
private fun HabitListScreenPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.of(2026, 12, 2),
                habits = listOf(
                    HabitCardUi("1", "아침 스트레칭", "굳은 몸을 깨우는 10분", BeadStyle.ALTERNATING, 34, 1, todayBeads = 1),
                    HabitCardUi("2", "독서", null, BeadStyle.WHITE, 7, 0),
                ),
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun HabitListScreenEmptyPreview() {
    HabitTrackerTheme {
        HabitListScreen(state = HabitListState(isLoading = false), onIntent = {})
    }
}
