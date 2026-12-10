package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * 월 보기 아래에 붙은 시트 (2026-12-11 시안): 위쪽 손잡이, 고른 날짜와 담은 수, "터치하여 상세 보기",
 * 그 아래 한 줄 요약(첫 구슬의 시각·메모와 "외 N건"). 시트를 누르면([expanded]) 줄 요약 대신 구슬마다 줄이 펼쳐져
 * 메모를 쓰거나 고칠 수 있다. 고른 날이 없으면 판을 눌러 보라는 안내만 둔다.
 */
@Composable
internal fun MonthDaySheet(
    state: HabitDetailState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val beads = state.selectedDayBeads
    val day = state.selectedBoardDay
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .shadow(SHEET_ELEVATION, SheetShape, ambientColor = SheetShadow, spotColor = SheetShadow)
            .background(SheetFill, SheetShape)
            .heightIn(min = SHEET_MIN_HEIGHT),
    ) {
        Box(
            modifier = Modifier
                .padding(top = HANDLE_TOP)
                .size(width = HANDLE_WIDTH, height = HANDLE_HEIGHT)
                .background(HandleFill, CircleShape),
        )
        if (day == null || beads.isEmpty()) {
            Text(
                text = stringResource(R.string.habit_detail_month_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = HINT_SIDE, vertical = HINT_VERTICAL),
            )
        } else {
            DaySummary(day = day, state = state, expanded = expanded, onToggle = onToggle, onIntent = onIntent)
        }
    }
}

@Composable
private fun DaySummary(
    day: LocalDate,
    state: HabitDetailState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val beads = state.selectedDayBeads
    val dateText = dateFormat.format(day)
    val countText = pluralStringResource(R.plurals.habit_detail_day_beads, beads.size, beads.size)
    val tapLabel = stringResource(R.string.habit_detail_sheet_tap_hint)
    val toggle = Modifier.clickable(onClickLabel = tapLabel, role = Role.Button, onClick = onToggle)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = toggle.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.habit_detail_joined, dateText, countText),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = TITLE_SIZE),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = TITLE_TOP, start = HINT_SIDE, end = HINT_SIDE),
            )
            if (!expanded) {
                Text(
                    text = tapLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = HINT_TOP, bottom = TITLE_BOTTOM),
                )
            } else {
                Box(modifier = Modifier.height(TITLE_BOTTOM))
            }
        }
        SheetDivider()
        if (expanded) {
            DayBeadList(
                state = state,
                onIntent = onIntent,
                modifier = Modifier
                    .heightIn(max = LIST_MAX_HEIGHT)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ROW_SIDE),
            )
        } else {
            CollapsedSummary(state = state, dateText = dateText, modifier = toggle)
        }
        SheetDivider()
    }
}

/** 접힌 시트의 한 줄: 첫 구슬의 시각과 메모, 구슬이 더 있으면 "외 N건". */
@Composable
private fun CollapsedSummary(state: HabitDetailState, dateText: String, modifier: Modifier = Modifier) {
    val timeFormat = remember(state.zone) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(state.zone)
    }
    val beads = state.selectedDayBeads
    val first = beads.first()
    val time = timeFormat.format(first.droppedAt)
    val head = first.note?.takeIf { it.isNotBlank() }
        ?.let { stringResource(R.string.habit_detail_joined, time, it) } ?: time
    val summary = if (beads.size > 1) {
        "$head ${stringResource(R.string.habit_detail_sheet_others, beads.size - 1)}"
    } else {
        head
    }
    SummaryRow(dateText = dateText, summary = summary, modifier = modifier)
}

/** 날짜 | 첫 구슬의 시각 · 메모 외 N건 ›. */
@Composable
private fun SummaryRow(dateText: String, summary: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(SUMMARY_HEIGHT)
            .padding(horizontal = ROW_SIDE),
    ) {
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .padding(horizontal = SUMMARY_GAP)
                .width(1.dp)
                .height(SUMMARY_RULE_HEIGHT)
                .background(SheetLine),
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        BitraIconImage(
            icon = BitraIcon.Chevron,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = SUMMARY_GAP),
        )
    }
}

@Composable
private fun SheetDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(horizontal = DIVIDER_SIDE)
            .fillMaxWidth()
            .height(1.dp)
            .background(SheetLine),
    )
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val TITLE_SIZE = 20.sp
private val SHEET_ELEVATION = 8.dp
private val SHEET_MIN_HEIGHT = 150.dp
private val SheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
private val SheetFill = Color(0xFFF9F8F3)
private val SheetShadow = Color(0xFF2A1C10).copy(alpha = 0.5f)
private val SheetLine = Color(0xFFE9E5DC)
private val HandleFill = Color(0xFFDBD4CA)
private val HANDLE_TOP = 8.dp
private val HANDLE_WIDTH = 36.dp
private val HANDLE_HEIGHT = 4.dp
private val TITLE_TOP = 14.dp
private val TITLE_BOTTOM = 14.dp
private val HINT_TOP = 4.dp
private val HINT_SIDE = 20.dp
private val HINT_VERTICAL = 36.dp
private val ROW_SIDE = 20.dp
private val DIVIDER_SIDE = 16.dp
private val SUMMARY_HEIGHT = 52.dp
private val SUMMARY_GAP = 14.dp
private val SUMMARY_RULE_HEIGHT = 18.dp
private val LIST_MAX_HEIGHT = 280.dp
