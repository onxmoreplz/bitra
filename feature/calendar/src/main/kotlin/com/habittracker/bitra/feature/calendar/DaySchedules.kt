package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.model.Schedule
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** 판 아래에 붙은 시트: 고른 날짜와 그날의 일정. 일정이 없으면 안내 글줄을 누르거나 위쪽 + 로 적는다. */
@Composable
internal fun DaySchedules(
    state: CalendarState,
    day: LocalDate,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val schedules = state.selectedSchedules
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(SHEET_ELEVATION, SheetShape, ambientColor = SheetShadow, spotColor = SheetShadow)
            .background(Color.White, SheetShape)
            .navigationBarsPadding()
            .heightIn(min = SHEET_MIN_HEIGHT)
            .padding(horizontal = SHEET_SIDE),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
                .size(width = 36.dp, height = 4.dp)
                .background(HandleFill, CircleShape),
        )
        Text(
            text = remember(day, locale) { dayFormatter(locale).format(day) },
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            modifier = Modifier.padding(vertical = 14.dp),
        )
        SheetLine()
        if (schedules.isEmpty()) {
            Text(
                text = stringResource(R.string.calendar_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onIntent(CalendarIntent.AddSchedule) }
                    .padding(vertical = 18.dp),
            )
        } else {
            Column(modifier = Modifier.heightIn(max = LIST_MAX_HEIGHT).verticalScroll(rememberScrollState())) {
                schedules.forEachIndexed { index, schedule ->
                    if (index > 0) SheetLine()
                    ScheduleRow(schedule = schedule, onClick = { onIntent(CalendarIntent.OpenSchedule(schedule.id)) })
                }
            }
        }
    }
}

/** 일정 한 줄: 시각(없으면 하루 종일)과 이름. 누르면 고치는 창이 열린다. */
@Composable
private fun ScheduleRow(schedule: Schedule, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(vertical = 10.dp),
    ) {
        Text(
            text = schedule.time?.let { rememberTimeText(it) } ?: stringResource(R.string.calendar_all_day),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = TIME_WIDTH).padding(end = 12.dp),
        )
        Text(
            text = schedule.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        BitraIconImage(
            icon = BitraIcon.Chevron,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun SheetLine() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(LineFill))
}

/** 기기 언어의 "12월 24일 목요일" / "Thursday, Dec 24". */
internal fun dayFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEMMMd"), locale)

@Composable
private fun rememberTimeText(time: LocalTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(time, locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time)
    }
}

/** 손잡이·날짜·구분선·일정 한 줄이 들어가는 높이. 화면이 스크롤로 넘어갈 기준도 이 값이다. */
internal val SHEET_MIN_HEIGHT = 140.dp
private val LIST_MAX_HEIGHT = 280.dp
private val TIME_WIDTH = 84.dp
private val SHEET_SIDE = 22.dp
private val SHEET_ELEVATION = 8.dp
private val SheetShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
private val SheetShadow = Color(0xFF2A1C10).copy(alpha = 0.5f)
private val LineFill = Color(0xFFE9E5DC)
private val HandleFill = Color(0xFFDBD4CA)
