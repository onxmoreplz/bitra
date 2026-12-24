package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraSwitch
import com.habittracker.bitra.core.designsystem.component.BitraTextField
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.CalendarDayArt
import com.habittracker.bitra.core.designsystem.component.DayLook
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.TimeWheel
import com.habittracker.bitra.core.designsystem.component.drawDayTile
import com.habittracker.bitra.core.model.Schedule
import java.time.format.DateTimeFormatter

/**
 * 날짜를 누르면 올라오는 그날의 창 (2026-12-23): 맨 위에 그날의 도자기 타일, 이미 적은 일정, 그 아래에 새 일정을 적는 칸.
 * 타일은 지금 고르는 대로(아이콘·고리) 바로 바뀌어, 저장하면 달력에 어떻게 걸릴지 보여 준다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DaySheet(
    state: CalendarState,
    form: ScheduleForm,
    art: CalendarDayArt,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        sheetMaxWidth = MAX_CONTENT_WIDTH_DP.dp,
        onDismissRequest = { onIntent(ScheduleFormIntent.Close) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        modifier = modifier,
    ) {
        DaySheetContent(state = state, form = form, art = art, onIntent = onIntent)
    }
}

/** 저장 버튼은 늘 아래에 붙어 있고, 넘치는 내용은 그 위에서 스크롤한다. */
@Composable
internal fun DaySheetContent(
    state: CalendarState,
    form: ScheduleForm,
    art: CalendarDayArt,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SIDE),
        ) {
            val look = DayLook(form.date, isToday = form.date == state.today, marks = state.formPreview)
            DayHeader(look = look, art = art, onIntent = onIntent)
            // 하나를 고치는 동안에는 그것만 보인다
            if (form.id == null) {
                state.formDay.schedules.forEach { schedule ->
                    ScheduleRow(schedule = schedule, onClick = { onIntent(CalendarIntent.OpenSchedule(schedule.id)) })
                    SheetLine()
                }
            }
            FormTitle(isNew = form.id == null, onDelete = { onIntent(ScheduleFormIntent.Delete) })
            FormFields(form = form, onIntent = onIntent)
        }
        FormButtons(canSave = form.canSave, onIntent = onIntent)
    }
}

/** 그날의 타일과 날짜. 화살표로 하루씩 옮긴다 (고치는 중이면 그 일정의 날짜가 바뀐다). */
@Composable
private fun DayHeader(look: DayLook, art: CalendarDayArt, onIntent: (CalendarIntent) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val holidays = look.marks.holidays.map { holidayLabel(it) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).background(ClayFill, HeaderShape),
    ) {
        Spacer(
            modifier = Modifier
                .size(TILE_SIZE)
                .drawBehind { drawDayTile(art, look, center, size.width / TILE_UNITS) },
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = remember(look.day, locale) { dayFormatter(locale, "MMMd").format(look.day) },
                style = MaterialTheme.typography.titleLarge,
            )
            // 기기 형식은 영어를 "2026 Thursday" 로 늘어놓아 순서를 언어팩에서 정한다 (2026-12-24)
            val yearPattern = stringResource(R.string.calendar_form_year_pattern)
            Text(
                text = remember(look.day, locale, yearPattern) {
                    DateTimeFormatter.ofPattern(yearPattern, locale).format(look.day)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (holidays.isNotEmpty()) {
                Text(text = holidays.joinToString(), style = MaterialTheme.typography.bodyMedium, color = HolidayInk)
            }
        }
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.calendar_form_day_before),
            onClick = { onIntent(ScheduleFormIntent.MoveDate(-1)) },
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.calendar_form_day_after),
            onClick = { onIntent(ScheduleFormIntent.MoveDate(1)) },
        )
    }
}

@Composable
private fun FormTitle(isNew: Boolean, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(
            text = stringResource(if (isNew) R.string.calendar_form_new else R.string.calendar_form_edit),
            style = MaterialTheme.typography.titleMedium,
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

/** 내용 · 아이콘 · 시간 · 반복 · 알림. */
@Composable
private fun ColumnScope.FormFields(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    BitraTextField(
        value = form.title,
        onValueChange = { onIntent(ScheduleFormIntent.TypeTitle(it)) },
        label = null,
        placeholder = stringResource(form.kind.hint),
        imeAction = ImeAction.Done,
        maxLength = Schedule.MAX_LENGTH,
    )
    FormSwitch(
        text = stringResource(R.string.calendar_form_icon),
        on = form.kind.isSpecial,
        onChange = { onIntent(ScheduleFormIntent.TurnIcon(it)) },
        modifier = Modifier.padding(top = 8.dp),
    )
    AnimatedVisibility(visible = form.kind.isSpecial) {
        IconPicker(selected = form.kind, onChoose = { onIntent(ScheduleFormIntent.ChooseKind(it)) })
    }
    SheetLine()
    FormSwitch(
        text = stringResource(R.string.calendar_form_time),
        on = form.time != null,
        onChange = { onIntent(ScheduleFormIntent.TurnTime(it)) },
    )
    form.time?.let { time ->
        // 휠을 끝까지 돌린 손짓이 창을 끌어내리지 않게 여기서 멈춘다
        Box(modifier = Modifier.nestedScroll(KeepScrollInside)) {
            TimeWheel(time = time, onTimeChange = { onIntent(ScheduleFormIntent.ChooseTime(it)) })
        }
    }
    SheetLine()
    FormSwitch(
        text = stringResource(R.string.calendar_form_yearly),
        on = form.yearly,
        onChange = { onIntent(ScheduleFormIntent.TurnYearly(it)) },
    )
    SheetLine()
    ReminderPicker(selected = form.reminder, onChoose = { onIntent(ScheduleFormIntent.ChooseReminder(it)) })
}

@Composable
private fun FormButtons(canSave: Boolean, onIntent: (CalendarIntent) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = SIDE, vertical = 14.dp),
    ) {
        BitraSecondaryButton(
            text = stringResource(R.string.calendar_form_cancel),
            onClick = { onIntent(ScheduleFormIntent.Close) },
            modifier = Modifier.weight(1f),
        )
        BitraButton(
            text = stringResource(R.string.calendar_form_save),
            onClick = { onIntent(ScheduleFormIntent.Save) },
            enabled = canSave,
            containerColor = BitraWalnut,
            contentColor = Color.White,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FormSwitch(text: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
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

private object KeepScrollInside : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

private val SIDE = 22.dp
private val TILE_SIZE = 96.dp

/** 타일 그림 칸을 [TILE_SIZE] 안에 몇 단위로 담을지. 붙은 조각까지 들어오는 크기다. */
private const val TILE_UNITS = 58f
private val HeaderShape = RoundedCornerShape(18.dp)

/** 달력 판과 같은 백유 색. 배경이 흰색이어야 한다는 규칙의 예외로, 타일이 놓이는 자리에만 쓴다. */
private val ClayFill = Color(0xFFF1ECE2)
private val HolidayInk = Color(0xFFA83426)
