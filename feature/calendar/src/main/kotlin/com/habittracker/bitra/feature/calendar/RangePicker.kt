package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraAccent
import com.habittracker.bitra.core.designsystem.component.BitraOnAccent
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 날짜를 고르는 작은 달력 (2026-12-24). 시작과 끝은 달력의 고른 날과 같은 호두색 동그라미, 그 사이는 막대와 같은 베이지 띠로 잇는다.
 * [showing] 이 바뀌면 그 달을 펴고, 화살표로 다른 달을 넘겨 본다.
 */
@Composable
internal fun RangePicker(
    range: PickedRange,
    showing: LocalDate,
    today: LocalDate?,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    var month by remember(showing) { mutableStateOf(YearMonth.from(showing)) }
    Column(modifier = modifier.fillMaxWidth()) {
        PickerHeader(month = month, locale = locale, onMove = { month = month.plusMonths(it) })
        WeekdayLetters(firstDay = firstDay, locale = locale)
        remember(month, firstDay) { monthWeeks(month, firstDay) }
            .filter { week -> week.any { it != null } }
            .forEach { week ->
                Row {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            PickerDay(day, range, isToday = day == today, onPick, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
    }
}

@Composable
private fun PickerHeader(month: YearMonth, locale: Locale, onMove: (Long) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.calendar_previous_month),
            onClick = { onMove(-1) },
            tint = LabelInk.now,
        )
        Text(
            text = remember(month, locale) { dayFormatter(locale, MONTH_PATTERN).format(month) },
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.textDp),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.calendar_next_month),
            onClick = { onMove(1) },
            tint = LabelInk.now,
        )
    }
}

@Composable
private fun WeekdayLetters(firstDay: DayOfWeek, locale: Locale) {
    Row(modifier = Modifier.clearAndSetSemantics {}) {
        DayOfWeek.entries.indices.forEach { i ->
            Text(
                text = firstDay.plus(i.toLong()).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                style = MaterialTheme.typography.bodySmall,
                color = FaintInk.now,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PickerDay(
    day: LocalDate,
    range: PickedRange,
    isToday: Boolean,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val description = remember(day, locale) { dayFormatter(locale, READ_PATTERN).format(day) }
    val picked = day == range.start || day == range.end
    val band = PlanFill.now
    val mark = BitraAccent.now
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(DAY_HEIGHT)
            .selectable(
                selected = picked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = { onPick(day) },
            )
            .semantics { contentDescription = description }
            .drawBehind { drawRange(day, range, band, mark) },
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.textDp),
            color = when {
                picked -> BitraOnAccent.now
                isToday -> BitraAccent.now
                else -> MaterialTheme.colorScheme.onBackground
            },
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** 고른 기간의 띠와 양 끝 동그라미. */
private fun DrawScope.drawRange(day: LocalDate, range: PickedRange, band: Color, mark: Color) {
    if (day < range.start || day > range.end) return
    val radius = DOT_SIZE.toPx() / 2
    if (range.start != range.end) {
        val from = if (day == range.start) center.x else 0f
        val to = if (day == range.end) center.x else size.width
        drawRect(band, Offset(from, center.y - radius), Size(to - from, radius * 2))
    }
    if (day == range.start || day == range.end) drawCircle(mark, radius)
}

private const val MONTH_PATTERN = "yMMMM"
private const val READ_PATTERN = "yMMMMdEEEE"
private val DAY_HEIGHT = 42.dp
private val DOT_SIZE = 34.dp
