package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 월 보기 아래에 붙은 시트 (2026-12-11 시안): 위쪽 손잡이, 고른 날짜와 담은 수, 그 아래에 구슬마다 한 줄
 * (몇 번째·시각·메모·꺾쇠)이 바로 펼쳐져 있어 눌러서 메모를 쓰거나 고친다. 고른 날이 없으면 판을 눌러 보라는 안내만 둔다.
 */
@Composable
internal fun MonthDaySheet(
    state: HabitDetailState,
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
            DaySummary(day = day, state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun DaySummary(
    day: LocalDate,
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = state.selectedDayBeads.size
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(
                R.string.habit_detail_joined,
                dateFormat.format(day),
                pluralStringResource(R.plurals.habit_detail_day_beads, count, count),
            ),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = TITLE_SIZE),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = TITLE_TOP, bottom = TITLE_BOTTOM, start = HINT_SIDE, end = HINT_SIDE),
        )
        SheetDivider()
        DayBeadList(
            state = state,
            onIntent = onIntent,
            showNotePlaceholder = false,
            modifier = Modifier
                .heightIn(max = LIST_MAX_HEIGHT)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ROW_SIDE),
        )
        SheetDivider()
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
private val SHEET_MIN_HEIGHT = 120.dp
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
private val HINT_SIDE = 20.dp
private val HINT_VERTICAL = 36.dp
private val ROW_SIDE = 20.dp
private val DIVIDER_SIDE = 16.dp
private val LIST_MAX_HEIGHT = 280.dp
