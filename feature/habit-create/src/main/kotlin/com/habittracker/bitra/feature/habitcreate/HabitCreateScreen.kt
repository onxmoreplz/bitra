package com.habittracker.bitra.feature.habitcreate

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
            HabitFields(state = state, onIntent = onIntent)
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = { onIntent(HabitCreateIntent.Submit) },
                enabled = state.canSubmit,
                shape = RoundedCornerShape(27.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .height(54.dp),
            ) {
                Text(text = stringResource(R.string.habit_create_submit), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CreateHeader(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(top = 8.dp, bottom = 16.dp),
    ) {
        val backLabel = stringResource(R.string.habit_create_back_description)
        IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
            Text(text = stringResource(R.string.habit_create_back), style = MaterialTheme.typography.titleMedium)
        }
        Text(text = stringResource(R.string.habit_create_title), style = MaterialTheme.typography.titleMedium)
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
private fun HabitFields(
    state: HabitCreateState,
    onIntent: (HabitCreateIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = state.title,
            onValueChange = { onIntent(HabitCreateIntent.EditTitle(it)) },
            label = { Text(stringResource(R.string.habit_create_name_label)) },
            placeholder = { Text(stringResource(R.string.habit_create_name_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.subtitle,
            onValueChange = { onIntent(HabitCreateIntent.EditSubtitle(it)) },
            label = { Text(stringResource(R.string.habit_create_subtitle_label)) },
            placeholder = { Text(stringResource(R.string.habit_create_subtitle_placeholder)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        )
        state.startDate?.let { date ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            ) {
                Text(
                    text = stringResource(R.string.habit_create_start_date),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = date.format(DATE_FORMAT), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun BeadStyleChip(
    style: BeadStyle,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outline
    val selectedBorder = MaterialTheme.colorScheme.onSurface
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(1.5.dp, selectedBorder) else BorderStroke(1.dp, outline),
        modifier = modifier
            .height(48.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .border(1.dp, outline, CircleShape)
                    .background(swatch(style), CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(style.labelRes()), style = MaterialTheme.typography.bodyMedium)
        }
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
private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

@Preview
@Composable
private fun HabitCreateScreenPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(title = "아침 스트레칭", startDate = LocalDate.of(2026, 12, 1)),
            onIntent = {},
            onBack = {},
        )
    }
}
