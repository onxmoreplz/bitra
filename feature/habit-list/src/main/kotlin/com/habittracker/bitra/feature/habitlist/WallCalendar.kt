package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.CalendarDayArt
import com.habittracker.bitra.core.designsystem.component.CalendarLayout
import com.habittracker.bitra.core.designsystem.component.DayLook
import com.habittracker.bitra.core.designsystem.component.drawCentered
import com.habittracker.bitra.core.designsystem.component.drawDayTile
import com.habittracker.bitra.core.designsystem.component.monthPlaque
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.designsystem.component.rememberCalendarDayArt
import com.habittracker.bitra.core.model.DayMarks
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import kotlin.math.roundToInt

/**
 * 맨 위 선반 왼쪽 벽에 걸린 작은 도자기 달력 (2026-12-23, 선반에 세워 둔 탁상 달력을 바꿈). 달력 화면을 그대로 줄인 것이라
 * 이번 달 타일과 특별한 날의 고리·조각이 같은 그림([CalendarDayArt])으로 걸린다. 누르는 자리 하나이고, 읽는 곳은 달력 화면이다.
 */
@Composable
internal fun WallCalendar(calendar: ShelfCalendarUi?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val board = ImageBitmap.imageResource(R.drawable.wall_calendar)
    val art = rememberCalendarDayArt(small = true)
    val locale = LocalConfiguration.current.locales[0]
    val label = stringResource(R.string.habit_list_calendar)
    val plaque = calendar?.let { ImageBitmap.imageResource(monthPlaque(it.today.month)) }
    val days = remember(calendar?.today, locale) {
        calendar?.let { monthWeeks(YearMonth.from(it.today), WeekFields.of(locale).firstDayOfWeek).flatten() }
    }
    Canvas(
        modifier = modifier
            .size(WallCalendarWidth, WallCalendarHeight)
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = label },
    ) {
        drawImage(
            image = board,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.High,
        )
        if (plaque != null) drawPlaque(plaque)
        if (calendar != null && days != null) drawDays(calendar, days, art)
    }
}

private fun DrawScope.drawPlaque(plaque: ImageBitmap) {
    val unit = size.width / CalendarLayout.WIDTH
    drawCentered(
        image = plaque,
        center = Offset(center.x, CalendarLayout.PLAQUE_CENTER * unit),
        target = Size(CalendarLayout.PLAQUE_WIDTH, CalendarLayout.PLAQUE_HEIGHT) * unit,
    )
}

private fun DrawScope.drawDays(calendar: ShelfCalendarUi, days: List<LocalDate?>, art: CalendarDayArt) {
    val unit = size.width / CalendarLayout.WIDTH
    days.forEachIndexed { index, day ->
        if (day == null) return@forEachIndexed
        val center = Offset(
            CalendarLayout.GRID_LEFT + CalendarLayout.CELL_WIDTH * (index % CalendarLayout.COLUMNS + HALF),
            CalendarLayout.GRID_TOP + CalendarLayout.CELL_HEIGHT * (index / CalendarLayout.COLUMNS + HALF),
        ) * unit
        drawDayTile(art, DayLook(day, day == calendar.today, calendar.marks[day] ?: DayMarks.NONE), center, unit)
    }
}

private const val HALF = 0.5f
private val WallCalendarWidth = 124.dp
internal val WallCalendarHeight = WallCalendarWidth * (CalendarLayout.HEIGHT / CalendarLayout.WIDTH)
