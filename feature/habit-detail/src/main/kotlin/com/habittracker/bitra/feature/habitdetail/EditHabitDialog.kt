package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraTextLink
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.JarSize

/** 습관 수정: 이름, 병 크기(키우기만 가능), 하루 한도. */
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
                )
                if (form.originalJarSize != JarSize.entries.last()) {
                    JarSizeChoice(form = form, onIntent = onIntent)
                }
                DailyLimitChoice(selected = form.dailyLimit, onIntent = onIntent)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.End),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                ) {
                    BitraTextLink(
                        text = stringResource(R.string.habit_detail_edit_cancel),
                        onClick = { onIntent(HabitDetailIntent.CancelEditHabit) },
                    )
                    BitraTextLink(
                        text = stringResource(R.string.habit_detail_edit_save),
                        onClick = { onIntent(HabitDetailIntent.SaveEditHabit) },
                    )
                }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .selectable(
                            selected = form.jarSize == size,
                            onClick = { onIntent(HabitDetailIntent.ChooseEditJarSize(size)) },
                            role = Role.RadioButton,
                        ),
                ) {
                    RadioButton(selected = form.jarSize == size, onClick = null)
                    Text(
                        text = stringResource(size.labelRes(), size.beads),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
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
    selected: Int?,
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
                FilterChip(
                    selected = selected == limit,
                    onClick = { onIntent(HabitDetailIntent.ChooseEditDailyLimit(limit)) },
                    label = { Text(limit?.toString() ?: stringResource(R.string.habit_detail_edit_no_limit)) },
                )
            }
        }
    }
}

private fun JarSize.labelRes(): Int =
    if (this == JarSize.SMALL) R.string.habit_detail_size_small else R.string.habit_detail_size_large
