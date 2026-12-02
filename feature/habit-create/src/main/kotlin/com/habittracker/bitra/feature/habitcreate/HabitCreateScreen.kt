package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.BitraNotice
import com.habittracker.bitra.core.designsystem.component.BitraButton
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import java.time.LocalDate

@Composable
internal fun HabitCreateRoute(
    onBack: () -> Unit,
    onOpenCreatedHabit: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitCreateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val currentOnOpenCreatedHabit by rememberUpdatedState(onOpenCreatedHabit)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitCreateSideEffect.NavigateToDetail -> currentOnOpenCreatedHabit(effect.habitId)
                HabitCreateSideEffect.ShowSignInRequired ->
                    snackbarHostState.showSnackbar(context.getString(R.string.habit_create_sign_in_required))
                HabitCreateSideEffect.ShowUpgradeRequired ->
                    snackbarHostState.showSnackbar(context.getString(R.string.habit_create_upgrade_required))
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HabitCreateScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
        SnackbarHost(
            hostState = snackbarHostState,
            snackbar = { BitraNotice(message = it.visuals.message) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 80.dp),
        )
    }
}

@Composable
internal fun HabitCreateScreen(
    state: HabitCreateState,
    onIntent: (HabitCreateIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // 엣지투엣지: 상태 바·내비게이션 바·키보드만큼 안쪽으로 들인다 (safeDrawing에 IME 포함)
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp),
        ) {
            CreateHeader(onBack = onBack)
            BeadStyleSelector(
                selected = state.beadStyle,
                onSelect = { onIntent(HabitCreateIntent.ChooseBeadStyle(it)) },
            )
            JarSizeSelector(
                selected = state.jarSize,
                onSelect = { onIntent(HabitCreateIntent.ChooseJarSize(it)) },
            )
            DailyLimitSelector(
                selected = state.dailyLimit,
                onSelect = { onIntent(HabitCreateIntent.ChooseDailyLimit(it)) },
            )
            HabitFields(state = state, onIntent = onIntent)
            Spacer(modifier = Modifier.weight(1f))
            BitraButton(
                text = stringResource(R.string.habit_create_submit),
                onClick = { onIntent(HabitCreateIntent.Submit) },
                enabled = state.canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun CreateHeader(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(top = 8.dp, bottom = 32.dp)) {
        BitraRoundButton(
            symbol = stringResource(R.string.habit_create_back),
            contentDescription = stringResource(R.string.habit_create_back_description),
            onClick = onBack,
            contentAlignment = Alignment.CenterStart,
        )
        Text(
            text = stringResource(R.string.habit_create_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 20.dp),
        )
    }
}

@Composable
private fun BeadStyleSelector(
    selected: BeadStyle,
    onSelect: (BeadStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 24.dp)) {
        Text(
            text = stringResource(R.string.habit_create_bead_color),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(top = 12.dp)
                .selectableGroup(),
        ) {
            BeadStyle.entries.forEach { style ->
                BeadStyleChip(
                    style = style,
                    selected = selected == style,
                    onSelect = { onSelect(style) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun JarSizeSelector(
    selected: JarSize,
    onSelect: (JarSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 24.dp)) {
        Text(
            text = stringResource(R.string.habit_create_jar_size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.selectableGroup()) {
            JarSize.entries.forEach { size ->
                RadioRow(
                    label = stringResource(
                        if (size == JarSize.SMALL) R.string.habit_create_jar_small else R.string.habit_create_jar_large,
                        size.beads,
                    ),
                    selected = selected == size,
                    onClick = { onSelect(size) },
                )
            }
        }
    }
}

@Composable
private fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun DailyLimitSelector(
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 24.dp)) {
        Text(
            text = stringResource(R.string.habit_create_daily_limit),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(top = 8.dp)
                .selectableGroup(),
        ) {
            HabitCreateState.DAILY_LIMIT_OPTIONS.forEach { limit ->
                FilterChip(
                    selected = selected == limit,
                    onClick = { onSelect(limit) },
                    label = {
                        Text(
                            text = limit?.toString() ?: stringResource(R.string.habit_create_daily_limit_none),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun HabitFields(
    state: HabitCreateState,
    onIntent: (HabitCreateIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        BitraTextField(
            value = state.title,
            onValueChange = { onIntent(HabitCreateIntent.EditTitle(it)) },
            label = stringResource(R.string.habit_create_name_label),
            placeholder = stringResource(R.string.habit_create_name_placeholder),
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun BeadStyleChip(
    style: BeadStyle,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 칩 상자 대신 구슬 자체를 고른다. 고른 구슬에만 바깥 고리를 두른다
    val ring = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .border(1.5.dp, ring, CircleShape),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .background(swatch(style), CircleShape),
            )
        }
        Text(
            text = stringResource(style.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun BeadStyle.labelRes(): Int = when (this) {
    BeadStyle.WHITE -> R.string.habit_create_bead_white
    BeadStyle.BLACK -> R.string.habit_create_bead_black
    BeadStyle.ALTERNATING -> R.string.habit_create_bead_alternating
}

private fun swatch(style: BeadStyle): Brush = when (style) {
    BeadStyle.WHITE -> Brush.linearGradient(listOf(BEAD_WHITE, BEAD_WHITE))
    BeadStyle.BLACK -> Brush.linearGradient(listOf(BEAD_BLACK, BEAD_BLACK))
    // 왼쪽 절반 검정, 오른쪽 절반 흰색으로 딱 나눈다
    BeadStyle.ALTERNATING -> Brush.horizontalGradient(
        HALF to BEAD_BLACK,
        HALF to BEAD_WHITE,
    )
}

private const val HALF = 0.5f
private val BEAD_WHITE = Color(0xFFF2F1EE)
private val BEAD_BLACK = Color(0xFF141416)

@Preview
@Composable
private fun HabitCreateScreenPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(title = "Morning stretch", startDate = LocalDate.of(2026, 12, 1)),
            onIntent = {},
            onBack = {},
        )
    }
}
