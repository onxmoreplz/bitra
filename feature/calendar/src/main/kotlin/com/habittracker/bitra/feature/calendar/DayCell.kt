package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.CalendarDayArt
import com.habittracker.bitra.core.designsystem.component.DayLook
import com.habittracker.bitra.core.designsystem.component.ink
import com.habittracker.bitra.core.designsystem.component.drawDayDisc
import com.habittracker.bitra.core.designsystem.component.drawDayHole
import com.habittracker.bitra.core.designsystem.component.drawDayPiece
import com.habittracker.bitra.core.designsystem.component.drawPickedArea
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.BeadColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 달력 칸 하나: 나무 원판 위의 날짜.
 * - 오늘은 호두나무 원판, 일요일·쉬는 날은 붉은 숫자, 토요일은 푸른 숫자.
 * - 특별한 날은 호두나무 링과 작은 조각(케이크·반지…), 명절은 조각만.
 * - 보통 일정이 있으면 원판 아래에 작은 구슬.
 * 고른 날은 칸 뒤에 옅은 그림자색 바탕을 깐다. 모든 날을 누를 수 있다.
 */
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
    Box(
        modifier = modifier
            // 바탕은 판 위에 깔리는 것이라 옆 칸의 그림자보다 아래에 둔다
            .zIndex(if (selected) -1f else 0f)
            .drawWithContent {
                if (selected) drawPickedArea(PICKED_CORNER.toPx())
                drawDayDisc(art, look, discCenter, unit)
                drawContent()
                drawDayPiece(art, marks, discCenter, unit)
            }
            .clickable(role = Role.Button) { onSelect(day) }
            .semantics {
                contentDescription = description
                this.selected = selected
            },
    ) {
        // 위에 붙인 이 상자의 가운데가 원판의 가운데다
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().aspectRatio(NUMBER_BOX_ASPECT),
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = NUMBER_SIZE,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
                fontWeight = FontWeight.SemiBold,
                color = look.ink(),
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        if (marks.hasPlans) {
            BeadDot(
                color = BeadColor.WHITE,
                size = PLAN_BEAD,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = -PLAN_BEAD_BOTTOM),
            )
        }
    }
}

/** 날짜가 없는 칸: 작은 구멍만 있다. */
@Composable
internal fun EmptyDay(art: CalendarDayArt, modifier: Modifier = Modifier) {
    Spacer(modifier = modifier.drawBehind { drawDayHole(art, discCenter, unit) })
}

private val DrawScope.unit: Float get() = size.width / CalendarDayArt.CELL_WIDTH

private val DrawScope.discCenter: Offset get() = Offset(center.x, CalendarDayArt.DISC_CENTER * unit)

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

/** 칸의 폭 : 높이. */
internal const val DAY_CELL_ASPECT = CalendarDayArt.CELL_WIDTH / CalendarDayArt.CELL_HEIGHT
private const val NUMBER_BOX_ASPECT = CalendarDayArt.CELL_WIDTH / (CalendarDayArt.DISC_CENTER * 2)
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val NUMBER_SIZE = 17.sp
private val PICKED_CORNER = 10.dp
private val PLAN_BEAD = 6.dp
private val PLAN_BEAD_BOTTOM = 4.5.dp
