package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.habittracker.bitra.core.designsystem.component.ReminderEditor
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.BitraRadioRow
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.JarSize

private val NameRequiredInk = Color(0xFFB5483B)

/** 습관 수정: 이름, 병 크기(키우기만 가능), 하루 한도, 알림. */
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
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 16.dp),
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
                if (form.originalJarSize != JarSize.entries.last()) {
                    JarSizeChoice(form = form, onIntent = onIntent)
                }
                DailyLimitChoice(selected = form.dailyLimit, onIntent = onIntent)
                ReminderEditor(
                    settings = form.reminder,
                    onEnabledChange = { onIntent(HabitDetailIntent.TurnEditReminder(it)) },
                    onTimeChange = { onIntent(HabitDetailIntent.ChooseEditReminderTime(it)) },
                    onDayToggle = { onIntent(HabitDetailIntent.ToggleEditReminderDay(it)) },
                    modifier = Modifier.padding(top = 20.dp),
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

@Composable
private fun JarSizeChoice(
    form: HabitEditForm,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(top = 20.dp)) {
        Text(
            text = stringResource(R.string.habit_detail_edit_size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.selectableGroup()) {
            JarSize.entries.filter { it.beads >= form.originalJarSize.beads }.forEach { size ->
                BitraRadioRow(
                    label = stringResource(size.labelRes(), size.beads),
                    selected = form.jarSize == size,
                    onClick = { onIntent(HabitDetailIntent.ChooseEditJarSize(size)) },
                )
            }
        }
        Text(
            text = stringResource(R.string.habit_detail_edit_size_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DailyLimitChoice(
    selected: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(top = 20.dp)) {
        Text(
            text = stringResource(R.string.habit_detail_edit_daily_limit),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(top = 8.dp)
                .selectableGroup(),
        ) {
            DailyLimits.OPTIONS.forEach { limit ->
                BitraChip(
                    text = limit.toString(),
                    selected = selected == limit,
                    onClick = { onIntent(HabitDetailIntent.ChooseEditDailyLimit(limit)) },
                )
            }
        }
    }
}

private fun JarSize.labelRes(): Int = when (this) {
    JarSize.TINY -> R.string.habit_detail_size_tiny
    JarSize.SMALL -> R.string.habit_detail_size_small
    JarSize.LARGE -> R.string.habit_detail_size_large
}
