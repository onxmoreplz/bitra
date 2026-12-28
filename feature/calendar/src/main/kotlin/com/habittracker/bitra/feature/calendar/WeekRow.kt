package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.CalendarPieceArt
import com.habittracker.bitra.core.designsystem.component.CalendarPieceImage
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.WEEK_DAYS
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.Pretendard
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.LocalDate

/** 한 주. 맨 위에 가는 선, 여러 날 일정과 연휴의 막대를 뒤에 깔고, 그 위에 날짜 칸을 놓는다. */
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
        SheetLine()
        layout.bars.forEach { bar -> PlanBar(bar = bar, week = week, art = art, isPast = bar.plan.end < today) }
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

/**
 * 여러 날을 잇는 막대. 앞뒤 주로 이어지는 쪽은 모서리를 둥글리지 않고, 줄의 끝이면 화면 끝까지 낸다.
 * 읽어 주는 글은 날짜 칸이 맡는다.
 */
@Composable
private fun PlanBar(bar: WeekBar, week: MonthWeek, art: CalendarPieceArt, isPast: Boolean) {
    val opensStart = week.days[bar.first] != bar.plan.start
    val opensEnd = week.days[bar.last] != bar.plan.end
    // 투명도 층은 칸 밖으로 낸 막대를 잘라 버리므로 색을 옅게 한다
    val alpha = if (isPast) PAST_ALPHA else 1f
    val fill = (if (bar.plan.isHoliday) HolidayFill else PlanFill).now.copy(alpha = alpha)
    Row(
        modifier = Modifier
            .offset(y = FIRST_LANE_TOP + LANE_STEP * bar.lane)
            .height(BAR_HEIGHT)
            .clearAndSetSemantics {},
    ) {
        Gap(bar.first)
        Box(
            modifier = Modifier
                .weight((bar.last - bar.first + 1).toFloat())
                .fillMaxHeight()
                .drawBehind {
                    val beyondStart = if (opensStart && bar.first == 0) GRID_SIDE.toPx() else 0f
                    val beyondEnd = if (opensEnd && bar.last == WEEK_DAYS - 1) GRID_SIDE.toPx() else 0f
                    drawBar(
                        color = fill,
                        left = -beyondStart,
                        right = size.width + if (opensEnd) beyondEnd else -BAR_GAP.toPx(),
                        opensStart = opensStart,
                        opensEnd = opensEnd,
                    )
                }
                // 앞 주에서 이어진 막대는 그 칸의 숫자와 같은 줄에서 시작한다
                .padding(start = if (opensStart) 0.dp else NAME_INSET, end = BAR_GAP),
        ) {
            PlanLabel(
                line = bar.plan.line,
                art = art,
                color = (if (bar.plan.isHoliday) HolidayInk else PlanInk).now,
                alpha = alpha,
            )
        }
        Gap(WEEK_DAYS - 1 - bar.last)
    }
}

/** 끝나는 쪽만 모서리를 둥글린다: 이어지는 쪽은 둥근 모서리가 잘려 나가도록 더 길게 그린다. */
private fun DrawScope.drawBar(color: Color, left: Float, right: Float, opensStart: Boolean, opensEnd: Boolean) {
    val corner = BAR_CORNER.toPx()
    val from = if (opensStart) left - corner else left
    val to = if (opensEnd) right + corner else right
    clipRect(left = left, right = right) {
        drawRoundRect(color, Offset(from, 0f), Size(to - from, size.height), CornerRadius(corner))
    }
}

/** 비워 두는 [cells] 칸. */
@Composable
private fun RowScope.Gap(cells: Int) {
    if (cells > 0) Spacer(modifier = Modifier.weight(cells.toFloat()))
}

/** 아이콘과 이름 한 줄 (2026-12-27). 칸이 좁아 줄임표를 두지 않고 칸 끝에서 끊는다: 한두 글자가 더 보인다. */
@Composable
internal fun PlanLabel(
    line: PlanLine,
    art: CalendarPieceArt,
    color: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().height(BAR_HEIGHT)) {
        line.piece?.let {
            // 그림 둘레의 빈 곳만큼 줄 밖으로 넘겨 그려, 작은 줄에서도 알아볼 크기를 지킨다
            Box(contentAlignment = Alignment.Center, modifier = Modifier.width(PIECE_SLOT)) {
                CalendarPieceImage(art, it, Modifier.requiredSize(PIECE_SIZE).alpha(alpha))
            }
        }
        Text(
            text = when (val name = line.name) {
                is DayName.OfHoliday -> stringResource(HolidayLabels.getValue(name.name))
                is DayName.Title -> name.text
            },
            style = PlanStyle,
            color = color.copy(alpha = alpha),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}

/** 한 주의 높이: 숫자와 그 아래 두 줄. */
internal val WEEK_HEIGHT = 70.dp

/** 첫 줄의 위와, 둘째 줄까지의 거리. */
internal val FIRST_LANE_TOP = 33.dp
internal val LANE_STEP = 17.dp
internal val BAR_HEIGHT = 16.dp

/** 지나간 날과 끝난 일정의 옅기. */
internal const val PAST_ALPHA = 0.6f

/** 쉬는 날의 붉은 글자. */
internal val HolidayInk = DayNight(Color(0xFFB04A3A), NightTones.Red)

private val BAR_GAP = 4.dp
private val NAME_INSET = 4.dp
private val PIECE_SLOT = 17.dp
private val PIECE_SIZE = 18.dp
private val BAR_CORNER = 5.dp
internal val PlanFill = DayNight(Color(0xFFEFE6DA), Color(0xFF6B5D4F))
internal val PlanInk = DayNight(Color(0xFF5E4736), Color(0xFFF0E3D1))
private val HolidayFill = DayNight(Color(0xFFF8E4DF), Color(0xFF6E4E47))

internal val PlanStyle = TextStyle(
    fontFamily = Pretendard,
    fontWeight = FontWeight.Medium,
    fontSize = 10.textDp,
    lineHeight = 13.textDp,
)
