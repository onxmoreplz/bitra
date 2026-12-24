package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import com.habittracker.bitra.core.designsystem.R as DesignR

/**
 * 고른 날짜, 그날의 공휴일·기념일, 내 일정. 일정이 없으면 안내 글줄을 누르거나 위쪽 + 로 적는다.
 * 폰에서는 판 아래에 붙은 시트이고, 펼친 폴드에서 판 옆에 놓이면([beside]) 네 모서리가 둥근 카드다.
 */
@Composable
internal fun DaySchedules(
    day: LocalDate,
    marks: DayMarks,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
    beside: Boolean = false,
) {
    val locale = LocalConfiguration.current.locales[0]
    val shape = if (beside) CardShape else SheetShape
    val elevation = if (beside) CARD_ELEVATION else SHEET_ELEVATION
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation, shape, ambientColor = SheetShadow, spotColor = SheetShadow)
            .background(Color.White, shape)
            .then(if (beside) Modifier.padding(top = 6.dp, bottom = CARD_BOTTOM) else Modifier.navigationBarsPadding())
            .heightIn(min = SHEET_MIN_HEIGHT)
            .padding(horizontal = SHEET_SIDE),
    ) {
        Text(
            text = remember(day, locale) { dayFormatter(locale, SHEET_PATTERN).format(day) },
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.textDp),
            modifier = Modifier.padding(top = 22.dp, bottom = 14.dp),
        )
        SheetLine()
        val list = if (beside) Modifier else Modifier.heightIn(max = LIST_MAX_HEIGHT)
        Column(modifier = list.verticalScroll(rememberScrollState())) {
            marks.holidays.forEach { holiday ->
                HolidayRow(holiday)
                SheetLine()
            }
            marks.schedules.forEachIndexed { index, schedule ->
                if (index > 0) SheetLine()
                ScheduleRow(schedule = schedule, onClick = { onIntent(CalendarIntent.OpenSchedule(schedule.id)) })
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
            // 조각이 없는 공휴일은 달력에 걸치는 연휴 막대와 같은 색의 짧은 막대
            if (piece == null) Box(Modifier.size(16.dp, 4.dp).background(ClayInk, CircleShape)) else Piece(piece.image)
        },
        title = holidayLabel(holiday),
        detail = stringResource(kind),
    )
}

/** 내 일정 한 줄. 누르면 고치는 창이 열린다. */
@Composable
internal fun ScheduleRow(schedule: Schedule, onClick: () -> Unit) {
    DayRow(
        lead = {
            val piece = CalendarPiece.of(schedule.kind)
            if (piece == null) Piece(DesignR.drawable.day_bud, BUD_SIZE) else Piece(piece.image)
        },
        title = schedule.title,
        detail = scheduleDetail(schedule),
        onClick = onClick,
    )
}

/** 이름 아래 작은 글: 시각(없으면 하루 종일), 매년 반복, 알림. */
@Composable
private fun scheduleDetail(schedule: Schedule): String = listOfNotNull(
    schedule.time?.let { rememberTimeText(it) } ?: stringResource(R.string.calendar_all_day),
    if (schedule.yearly) stringResource(R.string.calendar_detail_yearly) else null,
    when (schedule.reminder) {
        ScheduleReminder.NONE -> null
        ScheduleReminder.SAME_DAY -> stringResource(R.string.calendar_detail_same_day)
        ScheduleReminder.DAY_BEFORE -> stringResource(R.string.calendar_detail_day_before)
    },
).joinToString(DETAIL_SEPARATOR)

/** 앞에는 달력에 걸린 것과 같은 표시([lead]), 그다음 이름과 작은 글. [onClick] 이 있으면 끝에 꺾쇠가 붙는다. */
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

/** 기기 언어의 "12월 24일 목요일" / "Thursday, Dec 24". [skeleton] 은 넣을 항목이다. */
internal fun dayFormatter(locale: Locale, skeleton: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

@Composable
internal fun rememberTimeText(time: LocalTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(time, locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time)
    }
}

/** 날짜·구분선·일정 한 줄이 들어가는 높이. 화면이 스크롤로 넘어갈 기준도 이 값이다. */
internal val SHEET_MIN_HEIGHT = 140.dp
private val LIST_MAX_HEIGHT = 280.dp
private val PIECE_SIZE = 38.dp
private val BUD_SIZE = 20.dp
private const val DETAIL_SEPARATOR = " · "
private const val SHEET_PATTERN = "EEEEMMMd"
private val SHEET_SIDE = 24.dp
private val SHEET_ELEVATION = 8.dp
private val CARD_ELEVATION = 5.dp

/** 줄 안쪽 여백(8dp)과 더해 날짜 위 여백과 비슷해진다. 일정 이름이 두 줄이어도 카드 끝에 붙지 않는다. */
private val CARD_BOTTOM = 16.dp
private val CardShape = RoundedCornerShape(18.dp)
private val SheetShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
private val SheetShadow = Color(0xFF2A1C10).copy(alpha = 0.5f)
private val LineFill = Color(0xFFE9E5DC)
