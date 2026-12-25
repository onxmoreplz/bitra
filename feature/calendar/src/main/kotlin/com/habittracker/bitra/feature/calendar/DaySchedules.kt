package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.layout.offset
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.model.Schedule
import java.time.LocalDate
import com.habittracker.bitra.core.designsystem.R as DesignR

/**
 * 고른 날짜, 그날의 공휴일·기념일, 내 일정. 날짜 옆 + 나 안내 글줄을 누르면 이날 일정을 적는다.
 * 화면 전체가 스크롤되는 낮은 화면에서는 목록이 따로 스크롤하지 않는다([scrolls]).
 */
@Composable
internal fun DaySchedules(
    day: LocalDate,
    marks: DayMarks,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
    scrolls: Boolean = true,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SIDE)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
        ) {
            Text(
                text = remember(day, locale) { dayFormatter(locale, DAY_PATTERN).format(day) },
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.textDp),
                modifier = Modifier.weight(1f),
            )
            BitraIconButton(
                icon = BitraIcon.Plus,
                contentDescription = stringResource(R.string.calendar_add),
                onClick = { onIntent(CalendarIntent.AddSchedule) },
                modifier = Modifier.offset(x = 14.dp),
            )
        }
        SheetLine()
        val list = if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(modifier = list.navigationBarsPadding().padding(bottom = 12.dp)) {
            marks.holidays.forEach { holiday ->
                HolidayRow(holiday)
                SheetLine()
            }
            marks.schedules.forEachIndexed { index, schedule ->
                if (index > 0) SheetLine()
                ScheduleRow(
                    schedule = schedule,
                    day = day,
                    onClick = { onIntent(CalendarIntent.OpenSchedule(schedule.id)) },
                )
            }
            if (marks.schedules.isEmpty()) EmptyRow(onAdd = { onIntent(CalendarIntent.AddSchedule) })
        }
    }
}

@Composable
private fun EmptyRow(onAdd: () -> Unit) {
    Text(
        text = stringResource(R.string.calendar_empty),
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.textDp),
        color = FaintInk,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onAdd).padding(vertical = 18.dp),
    )
}

/** 공휴일·모두의 기념일 한 줄. 누를 수 없다. */
@Composable
private fun HolidayRow(holiday: Holiday) {
    val kind = if (holiday.type.isDayOff) R.string.calendar_holiday else R.string.calendar_observance
    DayRow(
        lead = {
            val piece = CalendarPiece.of(holiday.name).takeIf { holiday.type != HolidayType.SUBSTITUTE }
            // 조각이 없는 공휴일은 달력의 연휴 막대와 같은 색의 짧은 막대
            if (piece == null) Box(Modifier.size(16.dp, 4.dp).background(ClayInk, CircleShape)) else Piece(piece.image)
        },
        title = holidayLabel(holiday),
        detail = stringResource(kind),
    )
}

/** 내 일정 한 줄. 누르면 고치는 창이 열린다. */
@Composable
private fun ScheduleRow(schedule: Schedule, day: LocalDate, onClick: () -> Unit) {
    DayRow(
        lead = {
            val piece = CalendarPiece.of(schedule.kind)
            if (piece == null) Piece(DesignR.drawable.day_bud, BUD_SIZE) else Piece(piece.image)
        },
        title = schedule.title,
        detail = scheduleDetail(schedule, day),
        onClick = onClick,
    )
}

/** 앞에는 달력에 놓인 것과 같은 표시([lead]), 그다음 이름과 작은 글. [onClick] 이 있으면 끝에 꺾쇠가 붙는다. */
@Composable
private fun DayRow(
    lead: @Composable () -> Unit,
    title: String,
    detail: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(PIECE_SIZE)) { lead() }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.textDp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = LabelInk,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
        if (onClick != null) {
            BitraIconImage(
                icon = BitraIcon.Chevron,
                tint = FaintInk,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

@Composable
private fun Piece(@DrawableRes image: Int, side: Dp = PIECE_SIZE) {
    Image(painter = painterResource(image), contentDescription = null, modifier = Modifier.size(side))
}

@Composable
internal fun SheetLine() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(LineFill))
}

private val PIECE_SIZE = 38.dp
private val BUD_SIZE = 20.dp
private const val DAY_PATTERN = "EEEEMMMd"
private val SIDE = 24.dp
private val LineFill = Color(0xFFECE8E3)
