package com.habittracker.bitra.feature.habitdetail

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraNumberCircle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraScreenIvory
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.ReminderWheelEditor
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import kotlinx.coroutines.launch

/**
 * 병 수정 화면 (2026-12-22): 좁은 대화상자 안에서 글이 여러 줄로 꺾이던 것을, 새 병 만들기와 같은 결의 한 화면으로 바꿨다.
 * 한 해 보기처럼 상세 화면 위에 겹쳐 그리고 [HabitDetailState.edit] 로 열고 닫는다. 뒤로 가면 저장하지 않고 닫는다.
 */
@Composable
internal fun EditHabitOverlay(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.edit != null) { onIntent(HabitDetailIntent.CancelEditHabit) }
    AnimatedContent(
        targetState = state.edit,
        // 값을 고치는 동안은 같은 화면이다. 열고 닫을 때만 움직인다
        contentKey = { it != null },
        transitionSpec = {
            (fadeIn(BitraMotion.screenFade()) + slideInVertically(BitraMotion.screen()) { it / SLIDE_FRACTION })
                .togetherWith(
                    fadeOut(BitraMotion.screenFade()) +
                        slideOutVertically(BitraMotion.screen()) { it / SLIDE_FRACTION },
                )
        },
        label = "editHabit",
        modifier = modifier.fillMaxSize(),
    ) { form ->
        if (form != null) {
            EditHabitPage(
                form = form,
                // 함께 채우는 병에는 두 사람의 구슬 색이 섞여 담긴다
                beadStyle = if (state.shared == null) state.beadStyle else BeadStyle.ALTERNATING,
                perPerson = state.shared != null,
                onIntent = onIntent,
                // 아래 상세 화면이 눌리지 않게 빈 곳의 누름을 받아 둔다
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            )
        }
    }
}

/** 위에서부터 이름 → 병 크기 → 하루 최대 구슬 → 알림. 상자 없이 여백으로만 나누고, 저장은 늘 화면 아래에 있다. */
@Composable
internal fun EditHabitPage(
    form: HabitEditForm,
    beadStyle: BeadStyle,
    perPerson: Boolean,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
    /** 이름이 빈 채로 저장을 누른 상태로 시작한다 (프리뷰용). */
    startNameMissing: Boolean = false,
) {
    // 이름이 빈 채로 저장을 누르면 맨 위로 올려 이름 칸 아래에 짧게 알린다. 글자를 쓰기 시작하면 사라진다
    var nameMissing by rememberSaveable { mutableStateOf(startNameMissing) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    Surface(modifier = modifier.fillMaxSize(), color = BitraScreenIvory) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            EditHeader(onBack = { onIntent(HabitDetailIntent.CancelEditHabit) })
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scroll)
                    .padding(horizontal = 24.dp)
                    .padding(top = 24.dp, bottom = 16.dp),
            ) {
                NameField(
                    title = form.title,
                    missing = nameMissing && !form.canSave,
                    onChange = {
                        nameMissing = false
                        onIntent(HabitDetailIntent.EditHabitTitle(it))
                    },
                )
                EditJarSizePicker(
                    form = form,
                    beadStyle = beadStyle,
                    onSelect = { onIntent(HabitDetailIntent.ChooseEditJarSize(it)) },
                    modifier = Modifier.padding(top = SECTION_GAP),
                )
                DailyLimitPicker(
                    selected = form.dailyLimit,
                    perPerson = perPerson,
                    onSelect = { onIntent(HabitDetailIntent.ChooseEditDailyLimit(it)) },
                    modifier = Modifier.padding(top = SECTION_GAP),
                )
                Hairline(modifier = Modifier.padding(top = SECTION_GAP, bottom = 8.dp))
                ReminderWheelEditor(
                    settings = form.reminder,
                    onEnabledChange = { onIntent(HabitDetailIntent.TurnEditReminder(it)) },
                    onTimeChange = { onIntent(HabitDetailIntent.ChooseEditReminderTime(it)) },
                    onDayToggle = { onIntent(HabitDetailIntent.ToggleEditReminderDay(it)) },
                )
            }
            SaveBar(
                onSave = {
                    if (form.canSave) {
                        onIntent(HabitDetailIntent.SaveEditHabit)
                    } else {
                        nameMissing = true
                        scope.launch { scroll.animateScrollTo(0) }
                    }
                },
            )
        }
    }
}

/** 맨 위 줄: 뒤로 아이콘·제목과 화면 폭의 가는 선 (새 병 화면과 같다). */
@Composable
private fun EditHeader(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        BitraScreenHeader(
            backDescription = stringResource(R.string.habit_detail_back_description),
            onBack = onBack,
            title = stringResource(R.string.habit_detail_edit_title),
            modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp),
        )
        Hairline()
    }
}

@Composable
private fun NameField(
    title: String,
    missing: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        EditLabel(stringResource(R.string.habit_detail_edit_name))
        BitraTextField(
            value = title,
            onValueChange = onChange,
            label = null,
            placeholder = stringResource(R.string.habit_detail_edit_name_placeholder),
            imeAction = ImeAction.Done,
            maxLength = HabitEditForm.TITLE_MAX_LENGTH,
        )
        AnimatedVisibility(visible = missing) {
            Text(
                text = stringResource(R.string.habit_detail_edit_name_required),
                style = MaterialTheme.typography.labelMedium,
                color = NameRequiredInk,
                modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun DailyLimitPicker(
    selected: Int,
    perPerson: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // 함께 채우는 병은 한도를 사람마다 따로 센다
        EditLabel(
            stringResource(
                if (perPerson) {
                    R.string.habit_detail_edit_daily_limit_per_person
                } else {
                    R.string.habit_detail_edit_daily_limit
                },
            ),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 12.dp).selectableGroup(),
        ) {
            DailyLimits.OPTIONS.forEach { limit ->
                BitraNumberCircle(value = limit, selected = selected == limit, onClick = { onSelect(limit) })
            }
        }
    }
}

/** 저장 버튼은 스크롤 밖에 두어 키보드 바로 위에 늘 보이게 한다. 위에 화면 폭의 가는 선 (새 병 화면과 같다). */
@Composable
private fun SaveBar(onSave: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Hairline()
        BitraButton(
            text = stringResource(R.string.habit_detail_edit_save),
            onClick = onSave,
            containerColor = BitraWalnut,
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
        )
    }
}

/** 항목 위의 작은 회색 이름. */
@Composable
internal fun EditLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(HairlineColor))
}

private const val SLIDE_FRACTION = 12
private val SECTION_GAP = 32.dp
private val HairlineColor = Color(0xFFEDEBE8)
private val NameRequiredInk = Color(0xFFB5483B)
