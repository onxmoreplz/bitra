package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 월 보기 아래에 붙은 시트 (2026-12-14 시안): 위쪽 손잡이, 왼쪽 정렬한 고른 날짜, 구분선, 그 아래에 구슬마다 한 줄
 * (구슬 색 동그라미·"시각 · 메모"·꺾쇠)이 바로 펼쳐져 있어 눌러서 메모를 쓰거나 고친다. 고른 날이 없으면 판을 눌러 보라는 안내만 둔다.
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
            .navigationBarsPadding()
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
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = dateFormat.format(day),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = TITLE_SIZE),
            modifier = Modifier.padding(top = TITLE_TOP, bottom = TITLE_BOTTOM, start = SHEET_SIDE, end = SHEET_SIDE),
        )
        SheetDivider()
        MonthBeadList(
            state = state,
            onIntent = onIntent,
            modifier = Modifier
                .heightIn(max = LIST_MAX_HEIGHT)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SHEET_SIDE),
        )
    }
}

@Composable
private fun SheetDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(horizontal = SHEET_SIDE)
            .fillMaxWidth()
            .height(1.dp)
            .background(SheetLine),
    )
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val TITLE_SIZE = 20.sp
private val SHEET_ELEVATION = 8.dp
/** 손잡이·날짜·구분선·구슬 한 줄이 들어가는 높이. 월 보기 페이지가 스크롤로 넘어갈 기준도 이 값이다. */
internal val SHEET_MIN_HEIGHT = 140.dp
private val SheetShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
private val SheetFill = Color.White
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
private val SHEET_SIDE = 22.dp
private val LIST_MAX_HEIGHT = 280.dp
