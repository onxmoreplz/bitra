package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.ReminderWheelEditor
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.bitraCard
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.JarSize

private val NameRequiredInk = Color(0xFFB5483B)

/** 습관 수정: 이름, 병 크기(키우기만 가능)·하루 한도 상자, 알림(만들기 화면과 같은 시각 휠). */
@Composable
internal fun EditHabitDialog(
    form: HabitEditForm,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 이름이 빈 채로 저장을 누르면 이름 칸 아래에 짧게 알린다. 글자를 쓰기 시작하면 사라진다
    var nameMissing by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { onIntent(HabitDetailIntent.CancelEditHabit) }) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.habit_detail_edit_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                BitraTextField(
                    value = form.title,
                    onValueChange = { onIntent(HabitDetailIntent.EditHabitTitle(it)) },
                    label = stringResource(R.string.habit_detail_edit_name),
                    placeholder = stringResource(R.string.habit_detail_edit_name_placeholder),
                    imeAction = ImeAction.Done,
                    maxLength = HabitEditForm.TITLE_MAX_LENGTH,
                )
                AnimatedVisibility(visible = nameMissing && !form.canSave) {
                    Text(
                        text = stringResource(R.string.habit_detail_edit_name_required),
                        style = MaterialTheme.typography.labelMedium,
                        color = NameRequiredInk,
                        modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                LimitsCard(form = form, onIntent = onIntent, modifier = Modifier.padding(top = 20.dp))
                ReminderWheelEditor(
                    settings = form.reminder,
                    onEnabledChange = { onIntent(HabitDetailIntent.TurnEditReminder(it)) },
                    onTimeChange = { onIntent(HabitDetailIntent.ChooseEditReminderTime(it)) },
                    onDayToggle = { onIntent(HabitDetailIntent.ToggleEditReminderDay(it)) },
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .bitraCard()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                EditButtons(
                    onCancel = { onIntent(HabitDetailIntent.CancelEditHabit) },
                    onSave = { if (form.canSave) onIntent(HabitDetailIntent.SaveEditHabit) else nameMissing = true },
                )
            }
        }
    }
}

/** 아래 버튼: 취소(왼쪽)·저장(오른쪽)을 같은 너비로 가로로 둔다. */
@Composable
private fun EditButtons(onCancel: () -> Unit, onSave: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth().padding(top = 24.dp),
    ) {
        BitraSecondaryButton(
            text = stringResource(R.string.habit_detail_edit_cancel),
            onClick = onCancel,
            modifier = Modifier.weight(1f),
        )
        BitraButton(
            text = stringResource(R.string.habit_detail_edit_save),
            onClick = onSave,
            modifier = Modifier.weight(1f),
        )
    }
}

/** 병 크기·하루 한도를 한 상자에 묶는다: 왼쪽 이름표, 오른쪽 알약 선택지, 줄 사이에 가는 선 (2026-12-15). */
@Composable
private fun LimitsCard(
    form: HabitEditForm,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().bitraCard()) {
        if (form.originalJarSize != JarSize.entries.last()) {
            ChoiceRow(
                label = stringResource(R.string.habit_detail_edit_size),
                hint = stringResource(R.string.habit_detail_edit_size_hint),
            ) {
                JarSize.entries.filter { it.beads >= form.originalJarSize.beads }.forEach { size ->
                    BitraChip(
                        text = stringResource(R.string.habit_detail_edit_size_beads, size.beads),
                        selected = form.jarSize == size,
                        onClick = { onIntent(HabitDetailIntent.ChooseEditJarSize(size)) },
                        horizontalPadding = CHIP_SIDE,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(RowLine))
        }
        ChoiceRow(label = stringResource(R.string.habit_detail_edit_daily_limit)) {
            DailyLimits.OPTIONS.forEach { limit ->
                BitraChip(
                    text = limit.toString(),
                    selected = form.dailyLimit == limit,
                    onClick = { onIntent(HabitDetailIntent.ChooseEditDailyLimit(limit)) },
                    horizontalPadding = CHIP_SIDE,
                )
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    chips: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.selectableGroup(),
            content = chips,
        )
    }
}

private val RowLine = Color(0xFFE6DCCB)
private val CHIP_SIDE = 10.dp
