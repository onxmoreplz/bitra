package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraAccent
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.TimeWheel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle

/**
 * 시작과 종료를 나란히 놓고 날짜를 크게 보인다. 여러 날이면 종료 옆에 며칠인지 적는다 (2026-12-27).
 * 날짜를 누르면 바로 아래에 작은 달력이, 시각을 누르면 휠이 펼쳐진다. 그 아래에 하루 종일과 매년 반복이 같은 두 칸에 선다.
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
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP), modifier = Modifier.fillMaxWidth()) {
            WhenEnd(
                end = EndOfForm(R.string.calendar_form_start, form.date, form.time, isStart = true),
                open = open,
                onToggle = toggle,
                modifier = Modifier.weight(1f),
            )
            WhenEnd(
                end = EndOfForm(R.string.calendar_form_end, form.endDate, form.endTime, isStart = false, form.moreDays),
                open = open,
                onToggle = toggle,
                modifier = Modifier.weight(1f),
            )
        }
        DatePart(form = form, today = today, open = open, onIntent = onIntent)
        TimePart(form = form, open = open, onIntent = onIntent)
        Row(
            horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        ) {
            BeadCheck(
                text = stringResource(R.string.calendar_all_day),
                checked = form.time == null,
                onCheckedChange = { allDay ->
                    // 시각을 켜자마자 시작 시각을 고를 수 있게 휠을 펼친다
                    val picking = open == WhenPart.START_TIME || open == WhenPart.END_TIME
                    if (allDay && picking) open = null
                    if (!allDay) open = WhenPart.START_TIME
                    onIntent(ScheduleFormIntent.TurnTime(!allDay))
                },
                modifier = Modifier.weight(1f),
            )
            BeadCheck(
                text = stringResource(R.string.calendar_form_yearly),
                checked = form.yearly,
                onCheckedChange = { onIntent(ScheduleFormIntent.TurnYearly(it)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 시작이나 종료 한쪽에 보일 것. */
private class EndOfForm(
    val label: Int,
    val date: LocalDate,
    val time: LocalTime?,
    isStart: Boolean,
    val moreDays: Long = 0,
) {
    val datePart = if (isStart) WhenPart.START_DATE else WhenPart.END_DATE
    val timePart = if (isStart) WhenPart.START_TIME else WhenPart.END_TIME
}

/** 이름, 큰 날짜, 시각, 그 아래 가는 선. 지금 고르는 쪽은 선이 호두색으로 굵어진다. */
@Composable
private fun WhenEnd(end: EndOfForm, open: WhenPart?, onToggle: (WhenPart) -> Unit, modifier: Modifier = Modifier) {
    val active = open == end.datePart || open == end.timePart
    val line = (if (active) BitraAccent else LineFill).now
    val days = end.moreDays.toInt() + 1
    val length = if (end.moreDays > 0) pluralStringResource(R.plurals.calendar_form_days, days, days) else null
    Column(
        modifier = modifier.drawBehind {
            val stroke = if (active) 2.dp.toPx() else 1.dp.toPx()
            val y = size.height - stroke / 2
            drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
        },
    ) {
        Text(
            text = listOfNotNull(stringResource(end.label), length).joinToString(DETAIL_SEPARATOR),
            style = MaterialTheme.typography.bodySmall,
            color = LabelInk.now,
        )
        BigDate(date = end.date, label = stringResource(end.label), onClick = { onToggle(end.datePart) })
        end.time?.let { time ->
            Text(
                text = rememberTimeText(time),
                style = MaterialTheme.typography.titleMedium,
                color = if (open == end.timePart) BitraAccent.now else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth().quietClickable { onToggle(end.timePart) }.padding(vertical = 10.dp),
            )
        }
        Spacer(modifier = Modifier.height(if (end.time == null) 12.dp else 4.dp))
    }
}

/** 크고 가는 날짜와, 그 옆에 달과 요일. 읽을 때는 "시작, 12월 24일 목요일" 로 읽는다. */
@Composable
private fun BigDate(date: LocalDate, label: String, onClick: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val spoken = remember(date, locale) { dayFormatter(locale, SPOKEN_PATTERN).format(date) }
    val number = if (isNarrow()) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .quietClickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = "$label, $spoken" }
            .padding(top = 4.dp),
    ) {
        Text(text = date.dayOfMonth.toString(), style = number)
        Column(modifier = Modifier.padding(start = 10.dp, top = 8.dp)) {
            Text(
                text = date.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
            )
            Text(
                text = date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                style = MaterialTheme.typography.bodySmall,
                color = LabelInk.now,
                maxLines = 1,
            )
        }
    }
}

/** 물결 없이 누르는 자리. 앱의 다른 누름과 같다. */
@Composable
private fun Modifier.quietClickable(onClick: () -> Unit): Modifier = clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    role = Role.Button,
    onClick = onClick,
)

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

/** 휠을 끝까지 돌린 손짓에 화면이 함께 밀리지 않게 여기서 멈춘다. */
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

private const val SPOKEN_PATTERN = "yMMMMdEEEE"

/** 시작과 종료, 하루 종일과 매년 반복이 같은 두 칸에 선다. */
private val COLUMN_GAP = 20.dp
