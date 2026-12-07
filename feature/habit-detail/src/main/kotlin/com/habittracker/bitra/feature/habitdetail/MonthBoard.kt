package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 달 단위 달력: 요일 줄 아래에 날짜가 7열로 깔린다. 구슬을 담은 날엔 원목색 구슬이 놓이고(누르면 그날 카드),
 * 오늘은 가는 테두리, 시작한 날 이전과 앞으로 올 날은 흐리게만 보인다 (구슬 판과 같이 담은 날만 고를 수 있다).
 * 한 주의 첫 요일은 기기 지역 설정을 따른다.
 */
@Composable
internal fun MonthBoard(
    month: YearMonth,
    beadCounts: BeadCounts,
    today: LocalDate,
    startDate: LocalDate?,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDayOfWeek) { monthWeeks(month, firstDayOfWeek) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MonthBoardWood, RoundedCornerShape(BOARD_CORNER))
            .padding(horizontal = BOARD_PADDING, vertical = BOARD_PADDING),
    ) {
        WeekdayHeader(firstDayOfWeek = firstDayOfWeek, locale = locale)
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    DayCell(
                        day = day,
                        beads = day?.let { beadCounts[it] } ?: 0,
                        today = today,
                        startDate = startDate,
                        selected = day != null && day == selectedDay,
                        onSelect = onSelectDay,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader(firstDayOfWeek: DayOfWeek, locale: Locale, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.NARROW, locale),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate?,
    beads: Int,
    today: LocalDate,
    startDate: LocalDate?,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.heightIn(min = CELL_HEIGHT)) {
        if (day == null) return@Box
        val done = beads > 0
        val muted = day.isAfter(today) || (startDate != null && day.isBefore(startDate))
        val label = dayDescription(day, beads)
        val cellModifier = Modifier
            .size(BEAD_SIZE)
            .then(if (done) Modifier.clickable(role = Role.Button) { onSelect(day) } else Modifier)
            .dayCellSemantics(label, selected, done)
        Box(
            contentAlignment = Alignment.Center,
            modifier = cellModifier.dayLook(done = done, selected = selected, isToday = day == today),
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (day == today || done) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    done -> BeadInk
                    muted -> MaterialTheme.colorScheme.onSurface.copy(alpha = MUTED_ALPHA)
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun dayDescription(day: LocalDate, beads: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = if (beads == 0) {
        stringResource(R.string.habit_detail_day_empty)
    } else {
        pluralStringResource(R.plurals.habit_detail_day_beads, beads, beads)
    }
    return "${formatter.format(day)}, $count"
}

private fun Modifier.dayCellSemantics(label: String, selected: Boolean, done: Boolean): Modifier =
    clearAndSetSemantics {
        contentDescription = label
        this.selected = selected
        if (done) role = Role.Button
    }

/** 구슬이 놓인 날은 원목색 원, 고른 날은 진한 테두리, 오늘은 가는 테두리. */
private fun Modifier.dayLook(done: Boolean, selected: Boolean, isToday: Boolean): Modifier = when {
    selected -> background(BeadFill, CircleShape).border(BorderStroke(SELECT_BORDER, BeadSelectedLine), CircleShape)
    done -> background(BeadFill, CircleShape)
    isToday -> border(BorderStroke(TODAY_BORDER, BeadSelectedLine), CircleShape)
    else -> this
}

/** [month] 를 한 주씩(첫 요일부터 7칸) 나눈다. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

private const val DAYS_IN_WEEK = 7
private const val MUTED_ALPHA = 0.35f
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val CELL_HEIGHT = 48.dp
private val BEAD_SIZE = 38.dp
private val BOARD_CORNER = 16.dp
private val BOARD_PADDING = 8.dp
private val SELECT_BORDER = 2.dp
private val TODAY_BORDER = 1.dp
private val MonthBoardWood = Color(0xFFF6EEE2)
private val BeadFill = Color(0xFFE6CDB0)
private val BeadInk = Color(0xFF5B4330)
private val BeadSelectedLine = Color(0xFF967A5C)
