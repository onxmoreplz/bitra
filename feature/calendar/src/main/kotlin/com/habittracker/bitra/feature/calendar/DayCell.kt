package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.CalendarPieceArt
import com.habittracker.bitra.core.designsystem.component.CalendarPieceImage
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DayMarks
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 날짜 칸 하나: 숫자, 그 아래 아이콘, 그 아래 이름 하나. 다 적지 못한 일정은 점으로 센다. */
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
            Box(modifier = Modifier.fillMaxSize().alpha(if (look.isPast) PAST_ALPHA else 1f)) {
                Pieces(content = look.content, art = art)
                NameAndDots(content = look.content)
            }
        }
    }
}

/** 고른 날은 호두색 동그라미에 흰 숫자, 오늘은 같은 색 가는 고리 (기록 화면의 오늘과 같다). */
@Composable
private fun BoxScope.DayNumber(look: DayLook) {
    val mark = when {
        look.isSelected -> Modifier.background(BitraWalnut, CircleShape)
        look.isToday -> Modifier.border(1.dp, BitraWalnut, CircleShape)
        else -> Modifier
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 1.dp).size(NUMBER_SIZE).then(mark),
    ) {
        Text(
            text = look.day.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.textDp, lineHeight = 20.textDp),
            color = if (look.isSelected) Color.White else numberInk(look),
            modifier = Modifier.alpha(if (look.isPast && !look.isSelected) PAST_ALPHA else 1f),
        )
    }
}

/** 일요일과 쉬는 날은 붉게. 토요일을 푸르게 적는 것은 한국 달력의 관습이라 한국어에서만 한다. */
@Composable
private fun numberInk(look: DayLook): Color {
    val isKorean = LocalConfiguration.current.locales[0].language == "ko"
    return when {
        look.marks.isDayOff || look.day.dayOfWeek == DayOfWeek.SUNDAY -> HolidayInk
        isKorean && look.day.dayOfWeek == DayOfWeek.SATURDAY -> SaturdayInk
        else -> MaterialTheme.colorScheme.onBackground
    }
}

/** 명절과 내 아이콘이 겹치는 날은 조금 작게 나란히 놓는다. */
@Composable
private fun BoxScope.Pieces(content: DayContent, art: CalendarPieceArt) {
    val pair = content.holidayPiece != null && content.myPiece != null && content.myLane == 0
    val size = if (pair) PAIR_SIZE else PIECE_SIZE
    val top = FIRST_BAR_TOP + (BAR_HEIGHT - size) / 2
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.align(Alignment.TopCenter).offset(y = top),
    ) {
        content.holidayPiece?.let { CalendarPieceImage(art, it, Modifier.size(size)) }
        if (content.myLane == 0) content.myPiece?.let { CalendarPieceImage(art, it, Modifier.size(size)) }
    }
    if (content.myLane > 0) {
        content.myPiece?.let {
            val place = Modifier.align(Alignment.TopCenter).offset(y = top + LANE_STEP * content.myLane)
            CalendarPieceImage(art, it, place.size(PIECE_SIZE))
        }
    }
}

@Composable
private fun BoxScope.NameAndDots(content: DayContent) {
    val top = if (content.nameIsLow) LOW_NAME_TOP else HIGH_NAME_TOP
    content.name?.let { name ->
        PlanName(
            name = name,
            color = if (name is DayName.OfHoliday) HolidayInk else LabelInk,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = top).padding(horizontal = 1.dp),
        )
    }
    if (content.rest > 0) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.align(Alignment.TopCenter).offset(y = top + NAME_HEIGHT),
        ) {
            repeat(content.rest.coerceAtMost(MAX_DOTS)) {
                Box(modifier = Modifier.size(DOT_SIZE).background(BitraWalnut, CircleShape))
            }
        }
    }
}

@Composable
private fun dayDescription(day: LocalDate, marks: DayMarks, isToday: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    // 칸에는 이름이 하나만 보이지만 읽을 때는 모두 읽는다
    val plans = marks.schedules.map { it.title }.ifEmpty { listOf(stringResource(R.string.calendar_day_empty)) }
    val today = if (isToday) listOf(stringResource(R.string.calendar_today)) else emptyList()
    return (today + formatter.format(day) + marks.holidays.map { holidayLabel(it) } + plans).joinToString()
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private const val MAX_DOTS = 3
private val NUMBER_SIZE = 28.dp
private val PIECE_SIZE = 22.dp
private val PAIR_SIZE = 19.dp

/** 이름의 위: 아이콘이나 막대가 있으면 그 아래, 없으면 숫자 바로 아래. */
private val LOW_NAME_TOP = 50.dp
private val HIGH_NAME_TOP = 33.dp
private val NAME_HEIGHT = 13.dp
private val DOT_SIZE = 2.5.dp
private val SaturdayInk = Color(0xFF4A6A94)
