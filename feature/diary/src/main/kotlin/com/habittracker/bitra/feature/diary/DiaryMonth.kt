package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.WEEK_DAYS
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.theme.Fraunces
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale
import java.time.format.TextStyle as DateNameStyle

/**
 * 종이에 바로 인쇄된 한 달 (2026-12-28, 받침에 기댄 탁상 달력을 바꿈). 큰 달 이름과 작은 해, 요일, 날짜.
 * 글을 쓴 날에는 숫자 아래 구슬이 놓이고, 고른 날은 호두색 동그라미, 오늘은 같은 색 가는 고리다.
 * 칸의 높이([dayHeight])는 부르는 쪽이 화면에 맞춰 정한다 ([MonthHeadHeight] 를 뺀 나머지를 주의 수로 나눈다).
 */
@Composable
internal fun DiaryMonth(
    month: YearMonth,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    dayHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        MonthHeading(month = month, state = state, onIntent = onIntent)
        WeekdayRow()
        val written = remember(state.entries) { state.entries.mapTo(HashSet()) { it.date } }
        rememberWeeks(month).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth().height(dayHeight)) {
                week.forEach { date ->
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                state = state,
                                hasEntry = date in written,
                                height = dayHeight,
                                onClick = { onIntent(DiaryListIntent.SelectDate(date)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberWeeks(month: YearMonth): List<List<LocalDate?>> {
    val locale = Locale.getDefault()
    return remember(month, locale) { monthWeeks(month, WeekFields.of(locale).firstDayOfWeek) }
}

@Composable
private fun MonthHeading(month: YearMonth, state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val locale = Locale.getDefault()
    val spoken = rememberDateFormat("yMMMM").format(month)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(HeadingHeight)) {
        Row(
            modifier = Modifier.weight(1f).padding(start = GridInset).clearAndSetSemantics {
                contentDescription = spoken
                heading()
            },
        ) {
            Text(
                text = month.month.getDisplayName(DateNameStyle.FULL_STANDALONE, locale).asDateTitle(locale),
                style = MonthStyle,
                color = PressInk,
                maxLines = 1,
                // 달 이름이 길어도 해가 먼저 제 폭을 갖는다
                modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
            )
            Text(
                text = month.year.toString(),
                style = YearStyle,
                color = PressSoft,
                maxLines = 1,
                modifier = Modifier.alignByBaseline().padding(start = 8.dp),
            )
        }
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_previous_month),
            enabled = state.canGoPrevious,
            onClick = { onIntent(DiaryListIntent.PreviousMonth) },
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.diary_next_month),
            enabled = state.canGoNext,
            onClick = { onIntent(DiaryListIntent.NextMonth) },
        )
    }
}

@Composable
private fun WeekdayRow() {
    val locale = Locale.getDefault()
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    Row(modifier = Modifier.fillMaxWidth().height(WeekdayHeight).clearAndSetSemantics {}) {
        repeat(WEEK_DAYS) { column ->
            Text(
                text = firstDay.plus(column.toLong()).getDisplayName(DateNameStyle.SHORT, locale),
                style = WeekdayStyle,
                color = PressSoft,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, state: DiaryListState, hasEntry: Boolean, height: Dp, onClick: () -> Unit) {
    val isSelected = date == state.selected
    val isFuture = state.today?.let { date > it } == true
    val entryLabel = stringResource(R.string.diary_has_entry)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = !isFuture, role = Role.Button, onClick = onClick)
            .semantics {
                selected = isSelected
                if (hasEntry) stateDescription = entryLabel
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(height * MARK_SHARE).then(
                when {
                    isSelected -> Modifier.background(BitraWalnut, CircleShape)
                    date == state.today -> Modifier.border(1.dp, BitraWalnut, CircleShape)
                    else -> Modifier
                },
            ),
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = DigitStyle,
                color = when {
                    isSelected -> Color.White
                    isFuture -> PressFaint
                    else -> PressInk
                },
                softWrap = false,
            )
        }
        // 고른 날의 글은 바로 아래에 보인다
        if (hasEntry && !isSelected) {
            BeadDot(color = BeadColor.WOOD, size = EntryBead, modifier = Modifier.offset(y = height * BEAD_SHARE))
        }
    }
}

/** 가장 좁은 화면(320dp)에서도 가장 긴 달 이름(스페인어 Septiembre)과 해가 꺾쇠 옆에 다 들어가는 크기다. */
private val MonthStyle = TextStyle(fontFamily = MaruBuri, fontSize = 26.textDp, lineHeight = 34.textDp)
private val YearStyle = TextStyle(fontFamily = Fraunces, fontSize = 14.textDp, lineHeight = 18.textDp)
private val WeekdayStyle = TextStyle(fontFamily = GowunDodum, fontSize = 12.textDp, lineHeight = 16.textDp)
private val DigitStyle = TextStyle(fontFamily = Fraunces, fontSize = 19.textDp, lineHeight = 24.textDp)

/** 첫 칸의 숫자가 칸 가운데 있어, 달 이름과 글은 칸의 왼쪽 끝보다 이만큼 안쪽에서 시작한다. */
internal val GridInset = 14.dp
private val HeadingHeight = 76.dp
private val WeekdayHeight = 28.dp

/** 달 이름과 요일이 차지하는 높이. */
internal val MonthHeadHeight = HeadingHeight + WeekdayHeight
private val EntryBead = 6.dp

/** 칸 높이에 대한 동그라미의 크기와, 칸 가운데에서 구슬까지의 거리. */
private const val MARK_SHARE = 0.8f
private const val BEAD_SHARE = 0.43f
