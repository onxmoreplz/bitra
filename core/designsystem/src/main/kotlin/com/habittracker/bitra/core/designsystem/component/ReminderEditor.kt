package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 습관 알림 설정 (시안 17번): 켜기·끄기, 시각, 요일. 습관 만들기 화면과 습관 고치기 창이 같이 쓴다.
 * 알림 권한 요청은 Activity 가 필요해 각 화면(Route)이 [NotificationPermissionGate] 로 한다.
 */
@Composable
fun ReminderEditor(
    settings: ReminderSettings,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = settings.enabled, role = Role.Switch, onValueChange = onEnabledChange),
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(text = stringResource(R.string.reminder_title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.reminder_detail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BitraSwitch(checked = settings.enabled, onCheckedChange = null)
        }
        if (settings.enabled) {
            ReminderSchedule(settings = settings, onTimeChange = onTimeChange, onDayToggle = onDayToggle)
        }
    }
}

@Composable
private fun ReminderSchedule(
    settings: ReminderSettings,
    onTimeChange: (LocalTime) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.reminder_time),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            BitraChip(text = settings.time.label(), selected = true, onClick = { pickingTime = true })
        }
        Text(
            text = stringResource(R.string.reminder_days),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            weekInLocaleOrder().forEach { day ->
                BitraChip(
                    text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    selected = day in settings.days,
                    onClick = { onDayToggle(day) },
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 0.dp,
                )
            }
        }
        Text(
            text = stringResource(R.string.reminder_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        // 창은 화면 배치에 자리를 차지하지 않는다
        if (pickingTime) {
            ReminderTimeDialog(
                initial = settings.time,
                onPick = {
                    pickingTime = false
                    onTimeChange(it)
                },
                onDismiss = { pickingTime = false },
            )
        }
    }
}

/** 시각 고르기 창 (2026-12-14): 시스템 AlertDialog 대신 앱의 흰 카드·나무색 버튼으로 맞춘다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour)
    val scheme = MaterialTheme.colorScheme
    val colors = TimePickerDefaults.colors(
        clockDialColor = scheme.surfaceVariant,
        clockDialSelectedContentColor = scheme.onPrimary,
        clockDialUnselectedContentColor = scheme.onBackground,
        selectorColor = scheme.primary,
        containerColor = scheme.surface,
        periodSelectorBorderColor = scheme.outlineVariant,
        periodSelectorSelectedContainerColor = scheme.primary,
        periodSelectorSelectedContentColor = scheme.onPrimary,
        periodSelectorUnselectedContainerColor = scheme.surface,
        periodSelectorUnselectedContentColor = scheme.onSurfaceVariant,
        timeSelectorSelectedContainerColor = scheme.primary,
        timeSelectorSelectedContentColor = scheme.onPrimary,
        timeSelectorUnselectedContainerColor = scheme.surfaceVariant,
        timeSelectorUnselectedContentColor = scheme.onBackground,
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(DIALOG_RADIUS), color = scheme.surface) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.reminder_pick_time),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 20.dp).align(Alignment.Start),
                )
                TimePicker(state = state, colors = colors)
                BitraButton(
                    text = stringResource(R.string.reminder_ok),
                    onClick = { onPick(LocalTime.of(state.hour, state.minute)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                )
                BitraSecondaryButton(
                    text = stringResource(R.string.reminder_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** 기기 언어·지역에 맞는 시각 표기 ("8:00 PM", "오후 8:00", "20:00"). */
@Composable
private fun LocalTime.label(): String = remember(this) {
    format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()))
}

/** 지역의 한 주 시작 요일부터 (한국·미국 일요일, 유럽 월요일). */
internal fun weekInLocaleOrder(): List<DayOfWeek> {
    val first = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    return (0L until DAYS_IN_WEEK).map { first.plus(it) }
}

private const val DAYS_IN_WEEK = 7L
private val DIALOG_RADIUS = 24.dp
