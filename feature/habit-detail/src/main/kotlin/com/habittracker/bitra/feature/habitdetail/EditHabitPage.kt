package com.habittracker.bitra.feature.habitdetail

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.component.DailyLimitPicker
import com.habittracker.bitra.core.designsystem.component.JarFormScaffold
import com.habittracker.bitra.core.designsystem.component.JarNameField
import com.habittracker.bitra.core.designsystem.component.JarReminderSection
import com.habittracker.bitra.core.designsystem.component.JarSizePicker
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.model.BeadStyle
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

/** 위에서부터 이름 → 병 크기 → 하루 최대 구슬 → 알림. 틀과 항목은 새 병 화면과 같은 부품이다 ([JarFormScaffold]). */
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
    JarFormScaffold(
        title = stringResource(R.string.habit_detail_edit_title),
        backDescription = stringResource(R.string.habit_detail_back_description),
        onBack = { onIntent(HabitDetailIntent.CancelEditHabit) },
        submitText = stringResource(R.string.habit_detail_edit_save),
        onSubmit = {
            if (form.canSave) {
                onIntent(HabitDetailIntent.SaveEditHabit)
            } else {
                nameMissing = true
                scope.launch { scroll.animateScrollTo(0) }
            }
        },
        scrollState = scroll,
        modifier = modifier,
    ) {
        JarNameField(
            title = form.title,
            onTitleChange = {
                nameMissing = false
                onIntent(HabitDetailIntent.EditHabitTitle(it))
            },
            maxLength = HabitEditForm.TITLE_MAX_LENGTH,
            missing = nameMissing && !form.canSave,
        )
        JarSizePicker(
            selected = form.jarSize,
            beadStyle = beadStyle,
            onSelect = { onIntent(HabitDetailIntent.ChooseEditJarSize(it)) },
            smallest = form.originalJarSize,
        )
        DailyLimitPicker(
            selected = form.dailyLimit,
            perPerson = perPerson,
            onSelect = { onIntent(HabitDetailIntent.ChooseEditDailyLimit(it)) },
        )
        JarReminderSection(
            settings = form.reminder,
            onEnabledChange = { onIntent(HabitDetailIntent.TurnEditReminder(it)) },
            onTimeChange = { onIntent(HabitDetailIntent.ChooseEditReminderTime(it)) },
            onDayToggle = { onIntent(HabitDetailIntent.ToggleEditReminderDay(it)) },
        )
    }
}

private const val SLIDE_FRACTION = 12
