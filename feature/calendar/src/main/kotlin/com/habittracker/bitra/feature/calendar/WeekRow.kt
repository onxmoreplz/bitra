package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.CalendarPieceArt
import com.habittracker.bitra.core.designsystem.component.WEEK_DAYS
import com.habittracker.bitra.core.designsystem.theme.Pretendard
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.LocalDate

/** 한 주. 여러 날 일정과 연휴의 막대를 뒤에 깔고, 그 위에 날짜 칸을 놓는다. */
@Composable
internal fun WeekRow(
    week: MonthWeek,
    marks: MonthMarks,
    today: LocalDate,
    selected: LocalDate,
    art: CalendarPieceArt,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout = remember(week, marks) { marks.layoutOf(week) }
    Box(modifier = modifier.fillMaxWidth().height(WEEK_HEIGHT)) {
        layout.bars.forEach { bar -> PlanBar(bar = bar, week = week, isPast = bar.plan.end < today) }
        Row {
            week.days.forEachIndexed { column, day ->
                val content = layout.days[column]
                val cell = Modifier.weight(1f).fillMaxHeight()
                if (day == null || content == null) {
                    Spacer(modifier = cell)
                } else {
                    DayCell(
                        look = DayLook(day, marks[day], content, day == selected, today),
                        art = art,
                        onSelect = onSelectDay,
                        modifier = cell,
                    )
                }
            }
        }
    }
}

/** 여러 날을 잇는 막대. 앞뒤 주로 이어지는 쪽은 모서리를 둥글리지 않고 칸 끝까지 낸다. 읽어 주는 글은 날짜 칸이 맡는다. */
@Composable
private fun PlanBar(bar: WeekBar, week: MonthWeek, isPast: Boolean) {
    val opensStart = week.days[bar.first] != bar.plan.start
    val opensEnd = week.days[bar.last] != bar.plan.end
    val left = if (opensStart) 0.dp else BAR_CORNER
    val right = if (opensEnd) 0.dp else BAR_CORNER
    Row(
        modifier = Modifier
            .offset(y = FIRST_BAR_TOP + LANE_STEP * bar.lane)
            .height(BAR_HEIGHT)
            .alpha(if (isPast) PAST_ALPHA else 1f)
            .clearAndSetSemantics {},
    ) {
        Gap(bar.first)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight((bar.last - bar.first + 1).toFloat())
                .fillMaxHeight()
                .padding(start = if (opensStart) 0.dp else BAR_INSET, end = if (opensEnd) 0.dp else BAR_INSET)
                .background(
                    color = if (bar.plan.isHoliday) HolidayFill else PlanFill,
                    shape = RoundedCornerShape(topStart = left, bottomStart = left, topEnd = right, bottomEnd = right),
                ),
        ) {
            bar.nameAt?.let { at ->
                Gap(at.first - bar.first)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight((at.last - at.first + 1).toFloat()).padding(horizontal = 2.dp),
                ) {
                    PlanName(name = bar.plan.name, color = if (bar.plan.isHoliday) HolidayInk else PlanInk)
                }
                Gap(bar.last - at.last)
            }
        }
        Gap(WEEK_DAYS - 1 - bar.last)
    }
}

/** 비워 두는 [cells] 칸. */
@Composable
private fun RowScope.Gap(cells: Int) {
    if (cells > 0) Spacer(modifier = Modifier.weight(cells.toFloat()))
}

/** 칸과 막대에 적는 작은 이름. 길면 줄임표로 끊는다. */
@Composable
internal fun PlanName(name: DayName, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = when (name) {
            is DayName.OfHoliday -> stringResource(HolidayLabels.getValue(name.name))
            is DayName.Title -> name.text
        },
        style = NameStyle,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** 한 주의 높이: 숫자, 아이콘이나 막대, 이름. */
internal val WEEK_HEIGHT = 66.dp

/** 첫 막대의 위와, 둘째 막대까지의 거리. */
internal val FIRST_BAR_TOP = 32.dp
internal val LANE_STEP = 18.dp
internal val BAR_HEIGHT = 16.dp

/** 지나간 날과 끝난 일정의 옅기. */
internal const val PAST_ALPHA = 0.6f

/** 쉬는 날의 붉은 글자. */
internal val HolidayInk = Color(0xFFB04A3A)

private val BAR_INSET = 2.dp
private val BAR_CORNER = 5.dp
internal val PlanFill = Color(0xFFEFE6DA)
internal val PlanInk = Color(0xFF5E4736)
private val HolidayFill = Color(0xFFF8E4DF)

private val NameStyle = TextStyle(
    fontFamily = Pretendard,
    fontWeight = FontWeight.Medium,
    fontSize = 10.textDp,
    lineHeight = 13.textDp,
)
