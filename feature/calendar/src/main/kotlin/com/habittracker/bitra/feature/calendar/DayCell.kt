package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.habittracker.bitra.core.designsystem.component.CalendarDayArt
import com.habittracker.bitra.core.designsystem.component.CalendarLayout
import com.habittracker.bitra.core.designsystem.component.DayLook
import com.habittracker.bitra.core.designsystem.component.drawDayTile
import com.habittracker.bitra.core.designsystem.component.drawPickedArea
import com.habittracker.bitra.core.model.DayMarks
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 달력 칸 하나: 못에 걸린 도자기 타일 ([drawDayTile]). 고른 날은 칸 뒤 판에 옅은 그림자색 바탕을 깐다. */
@Composable
internal fun DayCell(
    day: LocalDate,
    art: CalendarDayArt,
    marks: DayMarks,
    isToday: Boolean,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = DayLook(day, isToday, marks)
    val description = dayDescription(day, marks, isToday)
    Spacer(
        modifier = modifier
            // 바탕은 판 위에 깔리는 것이라 옆 칸의 그림자보다 아래에 둔다
            .zIndex(if (selected) -1f else 0f)
            .drawBehind {
                if (selected) drawPickedArea(PICKED_CORNER.toPx())
                drawDayTile(art, look, center, size.width / CalendarLayout.CELL_WIDTH)
            }
            .clickable(role = Role.Button) { onSelect(day) }
            .semantics {
                contentDescription = description
                this.selected = selected
            },
    )
}

@Composable
private fun dayDescription(day: LocalDate, marks: DayMarks, isToday: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = marks.schedules.size
    val plans = if (count == 0) {
        stringResource(R.string.calendar_day_empty)
    } else {
        pluralStringResource(R.plurals.calendar_day_schedules, count, count)
    }
    val today = if (isToday) listOf(stringResource(R.string.calendar_today)) else emptyList()
    return (today + formatter.format(day) + marks.holidays.map { holidayLabel(it) } + plans).joinToString()
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val PICKED_CORNER = 8.dp
