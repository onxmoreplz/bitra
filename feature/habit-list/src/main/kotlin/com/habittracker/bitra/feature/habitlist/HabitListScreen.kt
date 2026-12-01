package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarProgress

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
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.habit_list_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 24.dp, bottom = 20.dp),
            )
            when {
                state.isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.habits.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.habit_list_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(state.habits, key = { it.id }) { habit ->
                        HabitCard(
                            habit = habit,
                            onClick = { onIntent(HabitListIntent.OpenHabit(habit.id)) },
                        )
                    }
                }
            }
            Button(
                onClick = { onIntent(HabitListIntent.CreateHabit) },
                shape = RoundedCornerShape(27.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 16.dp)
                    .height(54.dp),
            ) {
                val label = if (state.habits.isEmpty()) R.string.habit_list_create_first else R.string.habit_list_create
                Text(text = stringResource(label), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun HabitCard(
    habit: HabitCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = habit.title, style = MaterialTheme.typography.titleMedium)
                habit.subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (habit.completedJars > 0) {
                    Text(
                        text = stringResource(R.string.habit_list_completed_jars, habit.completedJars),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.habit_list_progress, habit.beadsInCurrentJar, JarProgress.BEADS_PER_JAR),
                style = MaterialTheme.typography.titleMedium,
            )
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
                habits = listOf(
                    HabitCardUi("1", "아침 스트레칭", "굳은 몸을 깨우는 10분", BeadStyle.ALTERNATING, 34, 1),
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
