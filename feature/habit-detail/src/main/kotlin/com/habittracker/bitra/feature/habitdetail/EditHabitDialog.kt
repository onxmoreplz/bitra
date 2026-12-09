package com.habittracker.bitra.feature.habitdetail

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

/** 습관 수정: 이름, 병 크기(키우기만 가능), 하루 한도, 알림. */
@Composable
internal fun EditHabitDialog(
    form: HabitEditForm,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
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
                BitraButton(
                    text = stringResource(R.string.habit_detail_edit_save),
                    onClick = { onIntent(HabitDetailIntent.SaveEditHabit) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                )
                BitraSecondaryButton(
                    text = stringResource(R.string.habit_detail_edit_cancel),
                    onClick = { onIntent(HabitDetailIntent.CancelEditHabit) },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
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
