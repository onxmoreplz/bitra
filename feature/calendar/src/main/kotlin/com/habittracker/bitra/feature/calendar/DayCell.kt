package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraAccent
import com.habittracker.bitra.core.designsystem.component.BitraOnAccent
import com.habittracker.bitra.core.designsystem.component.CalendarPieceArt
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DayMarks
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 날짜 칸 하나: 숫자와 그 아래 두 줄. 한 줄에 아이콘과 이름을 나란히 적고, 다 적지 못한 일정은 숫자 옆에 "+1" 로 센다. */
@Composable
internal fun DayCell(
    look: DayLook,
    art: CalendarPieceArt,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = dayDescription(look.day, look.marks, look.isToday)
    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
            ) { onSelect(look.day) }
            .semantics {
                contentDescription = description
                selected = look.isSelected
            },
    ) {
        Box(modifier = Modifier.fillMaxSize().clearAndSetSemantics {}) {
            DayNumber(look)
            val alpha = if (look.isPast) PAST_ALPHA else 1f
            look.content.lines.forEach { (lane, line) ->
                PlanLabel(
                    line = line,
                    art = art,
                    color = (if (line.name is DayName.OfHoliday) HolidayInk else LabelInk).now,
                    alpha = alpha,
                    modifier = Modifier.offset(y = FIRST_LANE_TOP + LANE_STEP * lane).padding(end = 1.dp),
                )
            }
            if (look.content.rest > 0) {
                Text(
                    text = stringResource(R.string.calendar_day_more, look.content.rest),
                    style = PlanStyle,
                    color = LabelInk.now.copy(alpha = alpha),
                    modifier = Modifier.offset(x = REST_LEFT, y = NUMBER_TOP + 3.dp),
                )
            }
        }
    }
}

/** 고른 날은 호두색 동그라미에 흰 숫자, 오늘은 같은 색 가는 고리. 동그라미는 숫자 뒤에만 그려 숫자의 줄이 흔들리지 않는다. */
@Composable
private fun DayNumber(look: DayLook) {
    val mark = BitraAccent.now
    Text(
        text = look.day.dayOfMonth.toString(),
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.textDp, lineHeight = 20.textDp),
        color = if (look.isSelected) BitraOnAccent.now else numberInk(look),
        modifier = Modifier
            .padding(top = NUMBER_TOP)
            .drawBehind {
                val radius = MARK_SIZE.toPx() / 2
                if (look.isSelected) {
                    drawCircle(mark, radius)
                } else if (look.isToday) {
                    drawCircle(mark, radius, style = Stroke(1.dp.toPx()))
                }
            }
            .alpha(if (look.isPast && !look.isSelected) PAST_ALPHA else 1f),
    )
}

/** 일요일과 쉬는 날은 붉게. 토요일을 푸르게 적는 것은 한국 달력의 관습이라 한국어에서만 한다. */
@Composable
private fun numberInk(look: DayLook): Color {
    val isKorean = LocalConfiguration.current.locales[0].language == "ko"
    return when {
        look.marks.isDayOff || look.day.dayOfWeek == DayOfWeek.SUNDAY -> HolidayInk.now
        isKorean && look.day.dayOfWeek == DayOfWeek.SATURDAY -> SaturdayInk.now
        else -> MaterialTheme.colorScheme.onBackground
    }
}

@Composable
private fun dayDescription(day: LocalDate, marks: DayMarks, isToday: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    // 칸에는 이름이 둘까지만 보이지만 읽을 때는 모두 읽는다
    val plans = marks.schedules.map { it.title }.ifEmpty { listOf(stringResource(R.string.calendar_day_empty)) }
    val today = if (isToday) listOf(stringResource(R.string.calendar_today)) else emptyList()
    return (today + formatter.format(day) + marks.holidays.map { holidayLabel(it) } + plans).joinToString()
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val NUMBER_TOP = 7.dp
private val MARK_SIZE = 26.dp
private val REST_LEFT = 28.dp
private val SaturdayInk = DayNight(Color(0xFF4A6A94), Color(0xFFB4CBEA))
