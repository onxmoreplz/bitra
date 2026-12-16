package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraNotice
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraScreenIvory
import com.habittracker.bitra.core.designsystem.component.bitraCard
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.ReminderWheelEditor
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.model.BeadStyle
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas

@Composable
internal fun HabitCreateRoute(
    onBack: () -> Unit,
    onOpenCreatedHabit: (habitId: String, openInvite: Boolean) -> Unit,
    onRequireSignIn: () -> Unit,
    onRequireUpgrade: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitCreateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val currentOnOpenCreatedHabit by rememberUpdatedState(onOpenCreatedHabit)
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)
    val currentOnRequireUpgrade by rememberUpdatedState(onRequireUpgrade)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HabitCreateSideEffect.NavigateToDetail ->
                    currentOnOpenCreatedHabit(effect.habitId, effect.openInvite)
                // 두 번째 병은 로그인이 필요하다: 로그인 시트를 연다
                HabitCreateSideEffect.ShowSignInRequired -> currentOnRequireSignIn()
                // 한도에 닿았다: 결제 시트를 연다
                HabitCreateSideEffect.ShowUpgradeRequired -> currentOnRequireUpgrade()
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
    Surface(modifier = modifier.fillMaxSize(), color = BitraScreenIvory) {
        // 엣지투엣지: 상태 바·내비게이션 바·키보드만큼 안쪽으로 들인다 (safeDrawing에 IME 포함)
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            CreateHeader(onBack = onBack)
            // 키보드가 올라와 남은 높이가 줄면, 항목을 눌러 담지 않고 이 영역을 스크롤한다 (줄이면 칩이 찌그러졌다)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(top = 20.dp),
            ) {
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
                ReminderWheelEditor(
                    settings = state.reminder,
                    onEnabledChange = { onIntent(HabitCreateIntent.TurnReminder(it)) },
                    onTimeChange = { onIntent(HabitCreateIntent.ChooseReminderTime(it)) },
                    onDayToggle = { onIntent(HabitCreateIntent.ToggleReminderDay(it)) },
                    modifier = Modifier
                        .padding(bottom = 24.dp)
                        .bitraCard()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                HabitFields(state = state, onIntent = onIntent)
            }
            // 만들기 버튼은 스크롤 밖에 두어 키보드 바로 위에 늘 보이게 한다. 위에 화면 폭의 가는 선 (2026-12-16 시안)
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HeaderLine))
            BitraButton(
                text = stringResource(R.string.habit_create_submit),
                onClick = { onIntent(HabitCreateIntent.Submit) },
                // 저장 중에는 버튼을 흐리게 하지 않고 스피너를 또렷이 보인다 (눌리지는 않음)
                enabled = state.canSubmit || state.isSaving,
                loading = state.isSaving,
                // 짙은 호두색 바탕에 흰 글자 (2026-12-16 시안, 주색 규칙의 예외)
                containerColor = BitraWalnut,
                contentColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
            )
        }
    }
}

/** 맨 위 줄: 뒤로 아이콘과 제목을 한 줄에 두고, 아래에 화면 폭을 가로지르는 가는 선을 긋는다 (2026-12-10 시안). */
@Composable
private fun CreateHeader(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        BitraScreenHeader(
            backDescription = stringResource(R.string.habit_create_back_description),
            onBack = onBack,
            title = stringResource(R.string.habit_create_title),
            modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp),
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HeaderLine))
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
    Column(modifier = modifier.padding(bottom = 28.dp)) {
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
    // 이름은 다른 항목처럼 상자 밖 위에 둔다 (2026-12-16 시안)
    Column(modifier = modifier.padding(bottom = 16.dp)) {
        SectionLabel(stringResource(R.string.habit_create_name_label))
        BitraTextField(
            value = state.title,
            onValueChange = { onIntent(HabitCreateIntent.EditTitle(it)) },
            label = null,
            placeholder = stringResource(R.string.habit_create_name_placeholder),
            imeAction = ImeAction.Done,
            maxLength = HabitCreateState.TITLE_MAX_LENGTH,
            modifier = Modifier
                .padding(top = 12.dp)
                .bitraCard()
                .padding(horizontal = 16.dp, vertical = 14.dp)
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
    val ring = if (selected) BeadRing else Color.Transparent
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(BEAD_RING_SIZE)
                .border(2.dp, ring, CircleShape),
        ) {
            BeadSwatch(style = style, modifier = Modifier.size(BEAD_SIZE))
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

/**
 * 구슬 견본 (2026-12-14 실사화): 병 안에서 쓰는 구슬 사진을 그대로 쓰고, 아래에 닿는 그림자를 깐다.
 * 두 가지 색 구슬은 왼쪽 절반 원목, 오른쪽 절반 흰색으로 나눈다.
 */
@Composable
private fun BeadSwatch(style: BeadStyle, modifier: Modifier = Modifier) {
    val wood = ImageBitmap.imageResource(R.drawable.bead_pick_wood)
    val white = ImageBitmap.imageResource(R.drawable.bead_pick_white)
    Canvas(modifier = modifier) {
        drawOval(
            color = BeadShadow,
            topLeft = Offset(size.width * SHADOW_INSET, size.height * SHADOW_TOP),
            size = Size(size.width * (1f - 2 * SHADOW_INSET), size.height * SHADOW_HEIGHT),
        )
        val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
        when (style) {
            BeadStyle.WHITE -> drawImage(white, dstSize = target)
            BeadStyle.WOOD -> drawImage(wood, dstSize = target)
            BeadStyle.ALTERNATING -> {
                clipRect(right = size.width / 2f) { drawImage(wood, dstSize = target) }
                clipRect(left = size.width / 2f) { drawImage(white, dstSize = target) }
            }
        }
    }
}

private val BEAD_RING_SIZE = 64.dp
private val BEAD_SIZE = 52.dp
private const val SHADOW_INSET = 0.14f
private const val SHADOW_TOP = 0.86f
private const val SHADOW_HEIGHT = 0.12f
private val BeadShadow = Color(0x40000000)
private val BeadRing = Color(0xFFC9A27A)
private val HeaderLine = Color(0xFFEDEBE8)
