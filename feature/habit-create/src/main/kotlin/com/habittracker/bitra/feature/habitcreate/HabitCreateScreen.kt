package com.habittracker.bitra.feature.habitcreate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraNotice
import com.habittracker.bitra.core.designsystem.component.DailyLimitPicker
import com.habittracker.bitra.core.designsystem.component.JarFormLabel
import com.habittracker.bitra.core.designsystem.component.JarFormScaffold
import com.habittracker.bitra.core.designsystem.component.JarNameField
import com.habittracker.bitra.core.designsystem.component.JarReminderSection
import com.habittracker.bitra.core.designsystem.component.JarSizePicker
import com.habittracker.bitra.core.designsystem.component.NotificationPermissionGate
import com.habittracker.bitra.core.designsystem.component.needsNotificationPermission
import com.habittracker.bitra.core.model.BeadStyle
import kotlin.math.roundToInt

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
    JarFormScaffold(
        title = stringResource(R.string.habit_create_title),
        backDescription = stringResource(R.string.habit_create_back_description),
        onBack = onBack,
        submitText = stringResource(R.string.habit_create_submit),
        onSubmit = { onIntent(HabitCreateIntent.Submit) },
        submitEnabled = state.canSubmit,
        loading = state.isSaving,
        modifier = modifier,
    ) {
        // 병 수정 화면과 같은 순서: 이름 → 병 크기 → 하루 최대 구슬 → 알림. 새 병에만 있는 항목은 이름 다음에 둔다
        JarNameField(
            title = state.title,
            onTitleChange = { onIntent(HabitCreateIntent.EditTitle(it)) },
            maxLength = HabitCreateState.TITLE_MAX_LENGTH,
        )
        FillTogetherRow(
            on = state.fillTogether,
            onToggle = { onIntent(HabitCreateIntent.TurnFillTogether(it)) },
        )
        BeadStyleSelector(
            selected = state.beadStyle,
            fillTogether = state.fillTogether,
            onSelect = { onIntent(HabitCreateIntent.ChooseBeadStyle(it)) },
        )
        JarSizePicker(
            selected = state.jarSize,
            // 함께 채우는 병에는 두 사람의 구슬 색이 섞여 담긴다
            beadStyle = if (state.fillTogether) BeadStyle.ALTERNATING else state.beadStyle,
            onSelect = { onIntent(HabitCreateIntent.ChooseJarSize(it)) },
        )
        DailyLimitPicker(
            selected = state.dailyLimit,
            perPerson = state.fillTogether,
            onSelect = { onIntent(HabitCreateIntent.ChooseDailyLimit(it)) },
        )
        JarReminderSection(
            settings = state.reminder,
            onEnabledChange = { onIntent(HabitCreateIntent.TurnReminder(it)) },
            onTimeChange = { onIntent(HabitCreateIntent.ChooseReminderTime(it)) },
            onDayToggle = { onIntent(HabitCreateIntent.ToggleReminderDay(it)) },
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
    Column(modifier = modifier) {
        JarFormLabel(
            stringResource(
                if (fillTogether) R.string.habit_create_my_bead_color else R.string.habit_create_bead_color,
            ),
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
