package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.TimeWheel
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle

/**
 * 시작과 종료를 양쪽에 놓고, 그 사이에 여러 날이면 며칠인지 적는다 (2026-12-25).
 * 날짜를 누르면 바로 아래에 작은 달력이, 시각을 누르면 휠이 펼쳐진다.
 */
@Composable
internal fun WhenSection(
    form: ScheduleForm,
    today: LocalDate?,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
    initiallyOpen: WhenPart? = null,
) {
    var open by rememberSaveable { mutableStateOf(initiallyOpen) }
    val toggle = { part: WhenPart -> open = if (open == part) null else part }
    Column(modifier = modifier.padding(top = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            WhenEnd(
                end = EndOfForm(R.string.calendar_form_start, form.date, form.time, isStart = true),
                open = open,
                onToggle = toggle,
                modifier = Modifier.weight(1f),
            )
            Between(moreDays = form.moreDays)
            WhenEnd(
                end = EndOfForm(R.string.calendar_form_end, form.endDate, form.endTime, isStart = false),
                open = open,
                onToggle = toggle,
                modifier = Modifier.weight(1f),
            )
        }
        DatePart(form = form, today = today, open = open, onIntent = onIntent)
        TimePart(form = form, open = open, onIntent = onIntent)
        ChoiceLine(
            stringResource(R.string.calendar_form_time),
            Choices(
                Choice(stringResource(R.string.calendar_all_day), selected = form.time == null) {
                    if (open == WhenPart.START_TIME || open == WhenPart.END_TIME) open = null
                    onIntent(ScheduleFormIntent.TurnTime(false))
                },
                Choice(stringResource(R.string.calendar_form_time_set), selected = form.time != null) {
                    // 켜자마자 시작 시각을 고를 수 있게 휠을 펼친다
                    if (form.time == null) open = WhenPart.START_TIME
                    onIntent(ScheduleFormIntent.TurnTime(true))
                },
            ),
        )
    }
}

/** 시작이나 종료 한쪽에 보일 것. */
private class EndOfForm(val label: Int, val date: LocalDate, val time: LocalTime?, isStart: Boolean) {
    val datePart = if (isStart) WhenPart.START_DATE else WhenPart.END_DATE
    val timePart = if (isStart) WhenPart.START_TIME else WhenPart.END_TIME
    val side = if (isStart) Alignment.Start else Alignment.End
}

/** 시작은 왼쪽 끝, 종료는 오른쪽 끝에 맞춘다. */
@Composable
private fun WhenEnd(end: EndOfForm, open: WhenPart?, onToggle: (WhenPart) -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(end.date, locale) { dayFormatter(locale, DATE_PATTERN).format(end.date) }
    val weekday = remember(end.date, locale) { end.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }
    Column(horizontalAlignment = end.side, modifier = modifier) {
        Text(
            text = stringResource(end.label) + DETAIL_SEPARATOR + weekday,
            style = MaterialTheme.typography.bodySmall,
            color = LabelInk,
        )
        EndText(text = dateText, size = DATE_SIZE, active = open == end.datePart) { onToggle(end.datePart) }
        end.time?.let { time ->
            EndText(text = rememberTimeText(time), size = TIME_SIZE, active = open == end.timePart) {
                onToggle(end.timePart)
            }
        }
    }
}

/** 날짜나 시각. 지금 고르는 중이면 붉은 흙색이다. */
@Composable
private fun EndText(text: String, size: Int, active: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = size.textDp, lineHeight = (size + LEADING).textDp),
        color = if (active) ClayInk else MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 5.dp),
    )
}

/** 하루면 꺾쇠, 여러 날이면 달력의 막대와 같은 색의 날 수. */
@Composable
private fun Between(moreDays: Long) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(top = BETWEEN_TOP).size(BETWEEN_WIDTH, BETWEEN_HEIGHT),
    ) {
        if (moreDays > 0) {
            val days = moreDays.toInt() + 1
            Text(
                text = pluralStringResource(R.plurals.calendar_form_days, days, days),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = PlanInk,
                modifier = Modifier
                    .background(PlanFill, RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        } else {
            BitraIconImage(icon = BitraIcon.Chevron, tint = FaintInk)
        }
    }
}

@Composable
private fun DatePart(form: ScheduleForm, today: LocalDate?, open: WhenPart?, onIntent: (CalendarIntent) -> Unit) {
    val start = open == WhenPart.START_DATE
    AnimatedVisibility(visible = start || open == WhenPart.END_DATE) {
        RangePicker(
            range = PickedRange(form.date, form.endDate),
            showing = if (start) form.date else form.endDate,
            today = today,
            onPick = { day ->
                onIntent(if (start) ScheduleFormIntent.ChooseStart(day) else ScheduleFormIntent.ChooseEnd(day))
            },
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/** 휠을 끝까지 돌린 손짓이 창을 끌어내리지 않게 여기서 멈춘다. */
@Composable
private fun TimePart(form: ScheduleForm, open: WhenPart?, onIntent: (CalendarIntent) -> Unit) {
    AnimatedVisibility(visible = open == WhenPart.START_TIME && form.time != null) {
        TimeWheel(
            time = form.time ?: ScheduleFormReducer.DEFAULT_TIME,
            onTimeChange = { onIntent(ScheduleFormIntent.ChooseStartTime(it)) },
            modifier = Modifier.nestedScroll(KeepScrollInside).padding(top = 10.dp),
        )
    }
    AnimatedVisibility(visible = open == WhenPart.END_TIME && form.endTime != null) {
        TimeWheel(
            time = form.endTime ?: ScheduleFormReducer.DEFAULT_TIME,
            onTimeChange = { onIntent(ScheduleFormIntent.ChooseEndTime(it)) },
            modifier = Modifier.nestedScroll(KeepScrollInside).padding(top = 10.dp),
        )
    }
}

private object KeepScrollInside : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

private const val DATE_PATTERN = "MMMd"

private const val DATE_SIZE = 20
private const val TIME_SIZE = 16
private const val LEADING = 6

/** 두 날짜 사이. 날짜 글줄 한가운데 높이에 맞춘다. */
private val BETWEEN_TOP = 19.dp
private val BETWEEN_WIDTH = 104.dp
private val BETWEEN_HEIGHT = 32.dp
