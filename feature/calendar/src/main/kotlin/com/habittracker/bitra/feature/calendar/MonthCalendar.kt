package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.MAX_WEEKS
import com.habittracker.bitra.core.designsystem.component.WEEK_DAYS
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.designsystem.component.rememberCalendarPieceArt
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.HolidaySpan
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale
import java.time.format.TextStyle as DateNameStyle

/**
 * 한 달 달력 (2026-12-25 사용자 요청 "다 빼고 달력 기능에 집중", 도자기 벽걸이 그림을 바꿈): 흰 바탕에 날짜와 일정만 놓는다.
 * 위에 달 이름과 앞뒤 화살표, 그 아래 요일과 주([WeekRow]). 옆으로 밀어도 달이 넘어간다. 첫 요일은 기기 지역 설정을 따른다.
 */
@Composable
internal fun MonthCalendar(
    marks: MonthMarks,
    today: LocalDate,
    selected: LocalDate,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val month = marks.month
    val art = rememberCalendarPieceArt()
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val currentOnIntent by rememberUpdatedState(onIntent)
    Column(modifier = modifier.fillMaxWidth().turnMonths { currentOnIntent(it) }.padding(horizontal = GRID_SIDE)) {
        MonthHeader(month = month, locale = locale, onIntent = onIntent)
        WeekdayRow(firstDay = firstDay, locale = locale)
        AnimatedContent(
            targetState = month,
            transitionSpec = { turnTo(forward = targetState > initialState) },
            label = "month",
        ) { shown ->
            val weeks = remember(shown, firstDay) { monthWeeks(shown, firstDay).map(::MonthWeek) }
            val own = rememberMarksOf(shown, marks)
            Column {
                weeks.forEach { week ->
                    WeekRow(
                        week = week,
                        marks = own,
                        today = today,
                        selected = selected,
                        art = art,
                        onSelectDay = { onIntent(CalendarIntent.SelectDay(it)) },
                    )
                }
            }
        }
    }
}

/** 넘어가 사라지는 달은 제 일정을 그대로 단 채 물러난다. */
@Composable
private fun rememberMarksOf(shown: YearMonth, marks: MonthMarks): MonthMarks {
    val kept = remember(shown) { arrayOf(marks) }
    if (marks.month == shown) kept[0] = marks
    return kept[0]
}

/** 왼쪽에 해와 달(언어마다 제 차례로), 오른쪽에 앞뒤 달. */
@Composable
private fun MonthHeader(month: YearMonth, locale: Locale, onIntent: (CalendarIntent) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(HEADER_HEIGHT).padding(start = HEADER_START),
    ) {
        Text(
            text = remember(month, locale) { dayFormatter(locale, MONTH_PATTERN).format(month) },
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.calendar_previous_month),
            onClick = { onIntent(CalendarIntent.ShowPreviousMonth) },
            tint = LabelInk,
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.calendar_next_month),
            onClick = { onIntent(CalendarIntent.ShowNextMonth) },
            tint = LabelInk,
        )
    }
}

/** 요일 한 글자씩. 날짜를 읽을 때 요일도 함께 읽으므로 따로 읽어 주지 않는다. */
@Composable
private fun WeekdayRow(firstDay: DayOfWeek, locale: Locale) {
    Row(modifier = Modifier.height(WEEKDAY_HEIGHT).clearAndSetSemantics {}) {
        repeat(WEEK_DAYS) { column ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                Text(
                    text = firstDay.plus(column.toLong()).getDisplayName(DateNameStyle.NARROW_STANDALONE, locale),
                    style = MaterialTheme.typography.bodySmall,
                    color = LabelInk,
                )
            }
        }
    }
}

/** 한 주(첫 요일부터 7칸). 달 밖의 칸은 null. Compose 가 안정적으로 다루도록 목록을 감싼다. */
@Immutable
internal class MonthWeek(val days: List<LocalDate?>)

/** 날짜마다 표시할 것과 연휴 기간. Compose 가 안정적으로 다루도록 감싼다. */
@Immutable
internal class MonthMarks(
    val month: YearMonth,
    private val marks: Map<LocalDate, DayMarks>,
    val spans: List<HolidaySpan>,
) {
    operator fun get(day: LocalDate): DayMarks = marks[day] ?: DayMarks.NONE
}

private const val MONTH_PATTERN = "yMMMM"
private val GRID_SIDE = 12.dp

/** 달을 아래 목록의 글줄과 같은 세로줄(24dp)에 맞춘다. */
private val HEADER_START = 12.dp
private val HEADER_HEIGHT = 56.dp
private val WEEKDAY_HEIGHT = 26.dp

/** 달력이 차지하는 높이. 달마다 스크롤 여부가 오락가락하지 않게 늘 여섯 줄로 잰다. */
internal val MonthCalendarHeight: Dp = HEADER_HEIGHT + WEEKDAY_HEIGHT + WEEK_HEIGHT * MAX_WEEKS
