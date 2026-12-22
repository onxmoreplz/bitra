package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraSwitch
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.TimeWheel
import com.habittracker.bitra.core.model.Schedule

/** 일정을 적거나 고치는 창. 고칠 때는 제목 옆에 지우기 단추가 있다. */
@Composable
internal fun ScheduleFormDialog(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    Dialog(
        onDismissRequest = { onIntent(ScheduleFormIntent.Close) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ScheduleFormCard(form = form, onIntent = onIntent)
    }
}

@Composable
internal fun ScheduleFormCard(
    form: ScheduleForm,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        modifier = modifier.widthIn(max = MAX_CONTENT_WIDTH_DP.dp).fillMaxWidth().padding(horizontal = 24.dp),
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
            FormTitle(isNew = form.id == null, onDelete = { onIntent(ScheduleFormIntent.Delete) })
            KindPicker(selected = form.kind, onChoose = { onIntent(ScheduleFormIntent.ChooseKind(it)) })
            DateStepper(form = form, onIntent = onIntent)
            BitraTextField(
                value = form.title,
                onValueChange = { onIntent(ScheduleFormIntent.TypeTitle(it)) },
                label = null,
                placeholder = stringResource(form.kind.hint),
                imeAction = ImeAction.Done,
                maxLength = Schedule.MAX_LENGTH,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (!form.kind.isSpecial) {
                FormSwitch(
                    text = stringResource(R.string.calendar_form_time),
                    on = form.time != null,
                    onChange = { onIntent(ScheduleFormIntent.TurnTime(it)) },
                )
            }
            form.time?.let { time ->
                TimeWheel(time = time, onTimeChange = { onIntent(ScheduleFormIntent.ChooseTime(it)) })
            }
            FormSwitch(
                text = stringResource(R.string.calendar_form_yearly),
                on = form.yearly,
                onChange = { onIntent(ScheduleFormIntent.TurnYearly(it)) },
            )
            ReminderPicker(selected = form.reminder, onChoose = { onIntent(ScheduleFormIntent.ChooseReminder(it)) })
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            ) {
                BitraSecondaryButton(
                    text = stringResource(R.string.calendar_form_cancel),
                    onClick = { onIntent(ScheduleFormIntent.Close) },
                    modifier = Modifier.weight(1f),
                )
                BitraButton(
                    text = stringResource(R.string.calendar_form_save),
                    onClick = { onIntent(ScheduleFormIntent.Save) },
                    enabled = form.canSave,
                    containerColor = BitraWalnut,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun FormTitle(isNew: Boolean, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(
            text = stringResource(if (isNew) R.string.calendar_form_new else R.string.calendar_form_edit),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        if (!isNew) {
            BitraIconButton(
                icon = BitraIcon.Trash,
                contentDescription = stringResource(R.string.calendar_form_delete),
                onClick = onDelete,
            )
        }
    }
}

/** "‹ 2026년 12월 24일 목요일 ›": 하루씩 옮긴다. */
@Composable
private fun DateStepper(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.calendar_form_day_before),
            onClick = { onIntent(ScheduleFormIntent.MoveDate(-1)) },
        )
        Text(
            text = remember(form.date, locale) { dayFormatter(locale, "yEEEEMMMd").format(form.date) },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.calendar_form_day_after),
            onClick = { onIntent(ScheduleFormIntent.MoveDate(1)) },
        )
    }
}

@Composable
private fun FormSwitch(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        BitraSwitch(checked = on, onCheckedChange = null, checkedColor = BitraWalnut)
    }
}
