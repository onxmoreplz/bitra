package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraNotice
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.ReminderEditor
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ime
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalDensity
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
import java.time.LocalDate

@Composable
internal fun HabitCreateRoute(
    onBack: () -> Unit,
    onOpenCreatedHabit: (habitId: String, openInvite: Boolean) -> Unit,
    onRequireSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitCreateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val currentOnOpenCreatedHabit by rememberUpdatedState(onOpenCreatedHabit)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitCreateSideEffect.NavigateToDetail ->
                    currentOnOpenCreatedHabit(effect.habitId, effect.openInvite)
                // 두 번째 병은 로그인이 필요하다: 로그인 시트를 연다
                HabitCreateSideEffect.ShowSignInRequired -> currentOnRequireSignIn()
                HabitCreateSideEffect.ShowUpgradeRequired ->
                    snackbarHostState.showSnackbar(context.getString(R.string.habit_create_upgrade_required))
                HabitCreateSideEffect.ShowCreateFailed ->
                    snackbarHostState.showSnackbar(context.getString(R.string.habit_create_shared_failed))
            }
        }
    }

    // 알림을 켤 때 권한이 없으면 안내 → 권한 창을 거친 뒤에만 켠다
    var askingNotifications by remember { mutableStateOf(false) }
    val onIntent: (HabitCreateIntent) -> Unit = { intent ->
        val needsPermission = intent is HabitCreateIntent.TurnReminder && intent.on &&
            context.needsNotificationPermission()
        if (needsPermission) askingNotifications = true else viewModel.onIntent(intent)
    }
    Box(modifier = modifier.fillMaxSize()) {
        HabitCreateScreen(state = state, onIntent = onIntent, onBack = onBack)
        NotificationPermissionGate(
            asking = askingNotifications,
            onResult = { granted ->
                askingNotifications = false
                if (granted) viewModel.onIntent(HabitCreateIntent.TurnReminder(true))
            },
        )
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
            // 키보드가 올라와 남은 높이가 줄면, 항목을 눌러 담지 않고 이 영역을 스크롤한다 (줄이면 칩이 찌그러졌다)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                CreateHeader(onBack = onBack)
                FillTogetherCard(
                    on = state.fillTogether,
                    onToggle = { onIntent(HabitCreateIntent.TurnFillTogether(it)) },
                )
                BeadStyleSelector(
                    selected = state.beadStyle,
                    fillTogether = state.fillTogether,
                    onSelect = { onIntent(HabitCreateIntent.ChooseBeadStyle(it)) },
                )
                JarSizeSelector(
                    selected = state.jarSize,
                    onSelect = { onIntent(HabitCreateIntent.ChooseJarSize(it)) },
                )
                DailyLimitSelector(
                    selected = state.dailyLimit,
                    perPerson = state.fillTogether,
                    onSelect = { onIntent(HabitCreateIntent.ChooseDailyLimit(it)) },
                )
                ReminderEditor(
                    settings = state.reminder,
                    onEnabledChange = { onIntent(HabitCreateIntent.TurnReminder(it)) },
                    onTimeChange = { onIntent(HabitCreateIntent.ChooseReminderTime(it)) },
                    onDayToggle = { onIntent(HabitCreateIntent.ToggleReminderDay(it)) },
                    modifier = Modifier.padding(bottom = 24.dp),
                )
                HabitFields(state = state, onIntent = onIntent)
            }
            // 만들기 버튼은 스크롤 밖에 두어 키보드 바로 위에 늘 보이게 한다
            BitraButton(
                text = stringResource(R.string.habit_create_submit),
                onClick = { onIntent(HabitCreateIntent.Submit) },
                enabled = state.canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 16.dp),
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
        BitraScreenHeader(
            backDescription = stringResource(R.string.habit_create_back_description),
            onBack = onBack,
        )
        Text(
            text = stringResource(R.string.habit_create_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** 구슬 색 고르기. 함께 채우는 병이면 내 구슬 색(원목색·흰색)만 고르고, 상대는 남은 색을 받는다고 알린다. */
@Composable
private fun BeadStyleSelector(
    selected: BeadStyle,
    fillTogether: Boolean,
    onSelect: (BeadStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = if (fillTogether) listOf(BeadStyle.WOOD, BeadStyle.WHITE) else BeadStyle.entries
    Column(modifier = modifier.padding(bottom = 24.dp)) {
        Text(
            text = stringResource(
                if (fillTogether) R.string.habit_create_my_bead_color else R.string.habit_create_bead_color,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(top = 12.dp)
                .selectableGroup(),
        ) {
            options.forEach { style ->
                BeadStyleChip(
                    style = style,
                    selected = selected == style,
                    onSelect = { onSelect(style) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (fillTogether) {
            Text(
                text = stringResource(R.string.habit_create_other_color_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitFields(
    state: HabitCreateState,
    onIntent: (HabitCreateIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 입력 칸을 누르면 키보드가 올라오는 동안 계속 칸을 보이는 곳으로 끌어올린다.
    // 키보드 높이는 매 프레임 바뀌므로 화면을 다시 그리지 않고 snapshotFlow 로만 읽는다
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    LaunchedEffect(focused) {
        if (focused) snapshotFlow { ime.getBottom(density) }.collect { requester.bringIntoView() }
    }
    Column(modifier = modifier.padding(bottom = 8.dp)) {
        BitraTextField(
            value = state.title,
            onValueChange = { onIntent(HabitCreateIntent.EditTitle(it)) },
            label = stringResource(R.string.habit_create_name_label),
            placeholder = stringResource(R.string.habit_create_name_placeholder),
            imeAction = ImeAction.Done,
            modifier = Modifier
                .bringIntoViewRequester(requester)
                .onFocusEvent { focused = it.hasFocus },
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
    BeadStyle.WOOD -> R.string.habit_create_bead_wood
    BeadStyle.ALTERNATING -> R.string.habit_create_bead_alternating
}

private fun swatch(style: BeadStyle): Brush = when (style) {
    BeadStyle.WHITE -> Brush.linearGradient(listOf(BEAD_WHITE, BEAD_WHITE))
    BeadStyle.WOOD -> Brush.linearGradient(listOf(BEAD_WOOD, BEAD_WOOD))
    // 왼쪽 절반 원목색, 오른쪽 절반 흰색으로 딱 나눈다
    BeadStyle.ALTERNATING -> Brush.horizontalGradient(
        HALF to BEAD_WOOD,
        HALF to BEAD_WHITE,
    )
}

private const val HALF = 0.5f
private val BEAD_WHITE = Color(0xFFF2F1EE)
private val BEAD_WOOD = Color(0xFFF0DDCC)

@Preview
@Composable
internal fun HabitCreateScreenPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(title = "Morning stretch", startDate = LocalDate.of(2026, 12, 1)),
            onIntent = {},
            onBack = {},
        )
    }
}

/** "Fill together" 를 켠 모습 (시안 25): 내 구슬 색은 원목색·흰색 중 하나, 하루 한도는 사람마다. */
@Preview
@Composable
internal fun HabitCreateFillTogetherPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(
                title = "Run 3 times a week",
                beadStyle = BeadStyle.WOOD,
                startDate = LocalDate.of(2026, 12, 7),
                fillTogether = true,
                signedIn = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
