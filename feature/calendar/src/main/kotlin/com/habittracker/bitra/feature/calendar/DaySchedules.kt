package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.Schedule
import java.time.LocalDate
import java.time.format.TextStyle as DateNameStyle

/**
 * 고른 날의 큰 숫자와 요일, 그날의 공휴일·기념일, 내 일정. 날짜 옆 + 나 안내 글줄을 누르면 이날 일정을 적는다.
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
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = GRID_SIDE)) {
        DayHeader(day = day, onAdd = { onIntent(CalendarIntent.AddSchedule) })
        val list = if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(modifier = list.navigationBarsPadding().padding(bottom = 12.dp)) {
            marks.holidays.forEach { HolidayRow(it) }
            marks.schedules.forEach { schedule ->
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
private fun DayHeader(day: LocalDate, onAdd: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val spoken = remember(day, locale) { dayFormatter(locale, DAY_PATTERN).format(day) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f).clearAndSetSemantics {
                contentDescription = spoken
                heading()
            },
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = day.dayOfWeek.getDisplayName(DateNameStyle.FULL_STANDALONE, locale),
                style = MaterialTheme.typography.bodyMedium,
                color = LabelInk.now,
                modifier = Modifier.alignByBaseline().padding(start = 10.dp),
            )
        }
        BitraIconButton(
            icon = BitraIcon.Plus,
            contentDescription = stringResource(R.string.calendar_add),
            onClick = onAdd,
            modifier = Modifier.offset(x = 12.dp),
        )
    }
}

@Composable
private fun EmptyRow(onAdd: () -> Unit) {
    Text(
        text = stringResource(R.string.calendar_empty),
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.textDp),
        color = FaintInk.now,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onAdd).padding(vertical = 18.dp),
    )
}

/** 공휴일·모두의 기념일 한 줄. 누를 수 없다. */
@Composable
private fun HolidayRow(holiday: Holiday) {
    val kind = if (holiday.type.isDayOff) R.string.calendar_holiday else R.string.calendar_observance
    DayRow(
        lines = DayLines(lead = stringResource(kind), title = holidayLabel(holiday)),
        piece = CalendarPiece.of(holiday.name).takeIf { holiday.type != HolidayType.SUBSTITUTE },
        leadInk = (if (holiday.type.isDayOff) HolidayInk else LabelInk).now,
    )
}

/** 내 일정 한 줄. 누르면 고치는 화면이 열린다. */
@Composable
private fun ScheduleRow(schedule: Schedule, day: LocalDate, onClick: () -> Unit) {
    DayRow(lines = scheduleLines(schedule, day), piece = CalendarPiece.of(schedule.kind), onClick = onClick)
}

/**
 * 왼쪽에 언제인지, 그다음 이름, 끝에 아이콘. 상자와 구분선 없이 여백으로만 나눈다.
 * 첫 줄(시각·이름)과 둘째 줄(끝나는 시각·작은 글)을 줄마다 글자의 밑선으로 맞춰, 줄 수가 다른 일정이 이어져도 나란하다 (2026-12-27).
 */
@Composable
private fun DayRow(
    lines: DayLines,
    piece: CalendarPiece?,
    modifier: Modifier = Modifier,
    leadInk: Color = LabelInk.now,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .heightIn(min = 48.dp)
            .padding(vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            DayRowLine(
                lead = lines.lead,
                leadInk = leadInk,
                body = lines.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.textDp),
            )
            if (lines.until != null || lines.detail != null) {
                DayRowLine(
                    lead = lines.until.orEmpty(),
                    leadInk = FaintInk.now,
                    body = lines.detail.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(color = LabelInk.now),
                )
            }
        }
        if (piece != null) {
            // 그림이 커도 줄 사이 간격이 달라지지 않게 자리는 글 한 줄 높이만 차지한다
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(start = 12.dp).size(PIECE_SIZE, 24.dp),
            ) {
                Image(
                    painter = painterResource(piece.image),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(PIECE_SIZE),
                )
            }
        }
    }
}

/** 시각 칸과 이름 칸의 한 줄. 글자 크기가 달라도 밑선이 같다. */
@Composable
private fun DayRowLine(lead: String, leadInk: Color, body: String, style: TextStyle) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = lead,
            style = MaterialTheme.typography.bodySmall,
            color = leadInk,
            modifier = Modifier.width(LEAD_WIDTH).padding(end = 8.dp).alignByBaseline(),
        )
        Text(text = body, style = style, modifier = Modifier.weight(1f).alignByBaseline())
    }
}

/** 주와 주, 달력과 그날의 일정을 나누는 가는 선. */
@Composable
internal fun SheetLine() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(LineFill.now))
}

private val PIECE_SIZE = 36.dp
private val LEAD_WIDTH = 84.dp
private const val DAY_PATTERN = "EEEEMMMd"
internal val LineFill = DayNight(Color(0xFFECE8E3), NightTones.Line)
