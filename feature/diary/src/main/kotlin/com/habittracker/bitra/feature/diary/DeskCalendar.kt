package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.model.BeadColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 목록 화면 위쪽의 탁상 달력 (2026-12-22 사진 시안): 나무 받침에 꽂힌 종이에 해·달·날짜를 눌러 찍고,
 * 종이 아래쪽에 이 달의 목표를 적는다 (시안의 할 일 줄 자리, 예전 목표 카드를 대신한다).
 */
@Composable
internal fun DeskCalendar(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val month = state.month ?: return
    PaperOnStand(
        card = ImageBitmap.imageResource(R.drawable.diary_card),
        stand = ImageBitmap.imageResource(R.drawable.diary_stand),
        desk = MonthDesk,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = PaperSide)) {
            MonthHeading(month = month, state = state, onIntent = onIntent)
            WeekdayRow()
            MonthDays(month = month, state = state, onIntent = onIntent)
            Spacer(Modifier.weight(1f))
            GoalLine(month = month, state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun MonthHeading(month: YearMonth, state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val locale = Locale.getDefault()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(top = HeadingTop).height(HeadingHeight),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_previous_month),
            onClick = { onIntent(DiaryListIntent.PreviousMonth) },
            enabled = state.canGoPrevious,
            tint = PressSoft,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(HeadingWidth)) {
            Text(
                text = month.year.toString(),
                style = MaterialTheme.typography.labelMedium.copy(shadow = Pressed, letterSpacing = YearSpacing),
                color = PressSoft,
            )
            Text(
                text = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                style = MaterialTheme.typography.titleLarge.copy(shadow = Pressed),
                color = PressInk,
                maxLines = 1,
            )
        }
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.diary_next_month),
            onClick = { onIntent(DiaryListIntent.NextMonth) },
            enabled = state.canGoNext,
            tint = PressSoft,
        )
    }
}

@Composable
private fun WeekdayRow() {
    val locale = Locale.getDefault()
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    Row(modifier = Modifier.fillMaxWidth().height(WeekdayHeight)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDay.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.labelSmall.copy(shadow = Pressed),
                color = PressSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MonthDays(month: YearMonth, state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val locale = Locale.getDefault()
    val weeks = remember(month, locale) { monthWeeks(month, WeekFields.of(locale).firstDayOfWeek) }
    val written = remember(state.entries) { state.entries.mapTo(HashSet()) { it.date } }
    Column {
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth().height(DayHeight)) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                state = state,
                                hasEntry = date in written,
                                onClick = { onIntent(DiaryListIntent.SelectDate(date)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 한 칸: 고른 날은 표지색 도장, 오늘은 연필로 두른 동그라미, 글이 있는 날은 숫자 아래 구슬. */
@Composable
private fun DayCell(date: LocalDate, state: DiaryListState, hasEntry: Boolean, onClick: () -> Unit) {
    val isSelected = date == state.selected
    val isFuture = state.today?.let { date > it } == true
    val entryLabel = stringResource(R.string.diary_has_entry)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(CellShape)
            .clickable(enabled = !isFuture, role = Role.Button, onClick = onClick)
            .semantics {
                selected = isSelected
                if (hasEntry) stateDescription = entryLabel
            }
            .drawBehind {
                if (isSelected) drawInkStamp() else if (date == state.today) drawPencilRing()
            },
    ) {
        val style = MaterialTheme.typography.bodyMedium
        Text(
            text = date.dayOfMonth.toString(),
            style = if (isSelected) style else style.copy(shadow = Pressed),
            color = when {
                isSelected -> Color.White
                isFuture -> PressFaint
                else -> PressInk
            },
            modifier = Modifier.padding(bottom = if (hasEntry) DigitLift else 0.dp),
        )
        if (hasEntry) {
            BeadDot(
                color = if (isSelected) BeadColor.WHITE else BeadColor.WOOD,
                size = EntryBead,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = EntryBeadBottom),
            )
        }
    }
}

/** 종이 아래쪽의 이 달 목표. 누르면 고치는 창이 열린다. */
@Composable
private fun GoalLine(month: YearMonth, state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val locale = Locale.getDefault()
    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
    val goal = state.monthGoal
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(GoalHeight)
            .clip(CellShape)
            .clickable(role = Role.Button) { onIntent(DiaryListIntent.EditGoal) },
    ) {
        Text(
            text = stringResource(R.string.diary_goal_month, name),
            style = MaterialTheme.typography.labelSmall.copy(shadow = Pressed),
            color = PressSoft,
        )
        Text(
            text = goal.ifEmpty { stringResource(R.string.diary_goal_hint_month) },
            style = MaterialTheme.typography.bodyMedium.copy(shadow = Pressed),
            color = if (goal.isEmpty()) PressFaint else PressInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** [month] 의 주 단위 칸. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

private val MonthDesk = DeskSize(
    width = 365.3.dp,
    height = 477.7.dp,
    standTop = 351.7.dp,
    paperLeft = 33.dp,
    paperTop = 12.dp,
    paperWidth = 299.5.dp,
    paperHeight = 360.dp,
)
private val PaperSide = 12.dp
private val HeadingTop = 12.dp
private val HeadingHeight = 54.dp
private val HeadingWidth = 136.dp
private val YearSpacing = 1.5.sp
private val WeekdayHeight = 22.dp
private val DayHeight = 36.dp
private val DigitLift = 5.dp
private val EntryBead = 6.dp
private val EntryBeadBottom = 5.dp
private val GoalHeight = 48.dp
private val CellShape = RoundedCornerShape(8.dp)
private const val DAYS_IN_WEEK = 7
