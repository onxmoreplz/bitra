package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * 한 해 보기: 화면 전체를 덮는 페이지. 위에서부터 해 넘기기 → 요약 네 칸 → 나무 기록판 → 고른 날의 카드.
 * 상세 화면의 상태([HabitDetailState.boardYear])로 열고 닫으므로 따로 화면 이동(내비게이션)을 두지 않는다.
 */
@Composable
internal fun YearBoardDialog(
    state: HabitDetailState,
    beadDays: BeadDays,
    onIntent: (HabitDetailIntent) -> Unit,
) {
    if (state.boardYear == null) return
    Dialog(
        onDismissRequest = { onIntent(HabitDetailIntent.CloseYearBoard) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        YearBoardPage(state = state, beadDays = beadDays, onIntent = onIntent)
    }
}

@Composable
internal fun YearBoardPage(
    state: HabitDetailState,
    beadDays: BeadDays,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val year = state.boardYear ?: return
    val today = state.today ?: return
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            YearTopBar(state = state, year = year, onIntent = onIntent)
            YearStatsRow(stats = state.boardStats, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            YearBoard(
                year = year,
                beadDays = beadDays,
                today = today,
                selectedDay = state.selectedBoardDay,
                onSelectDay = { onIntent(HabitDetailIntent.SelectBoardDay(it)) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            DayCard(state = state, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        }
    }
}

@Composable
private fun YearTopBar(
    state: HabitDetailState,
    year: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TOP_BAR_HEIGHT)
            .padding(horizontal = 8.dp),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.habit_detail_back_description),
            onClick = { onIntent(HabitDetailIntent.CloseYearBoard) },
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Row(modifier = Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            BitraIconButton(
                icon = BitraIcon.Back,
                contentDescription = stringResource(R.string.habit_detail_board_previous),
                onClick = { onIntent(HabitDetailIntent.ShowPreviousYear) },
                enabled = year > (state.firstBoardYear ?: year),
            )
            Text(
                text = stringResource(R.string.habit_detail_board_year, year),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            BitraIconButton(
                icon = BitraIcon.Forward,
                contentDescription = stringResource(R.string.habit_detail_board_next),
                onClick = { onIntent(HabitDetailIntent.ShowNextYear) },
                enabled = year < (state.today?.year ?: year),
            )
        }
    }
}

/** 요약 네 칸: 그 해 담은 구슬, 담은 날, 지금 연속, 가장 긴 연속. */
@Composable
private fun YearStatsRow(stats: YearStats, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(16.dp))
            .padding(vertical = 14.dp, horizontal = 4.dp),
    ) {
        StatCell(stats.beads, stringResource(R.string.habit_detail_stat_beads), Modifier.weight(1f))
        StatCell(stats.days, stringResource(R.string.habit_detail_stat_days), Modifier.weight(1f))
        StatCell(stats.currentStreak, stringResource(R.string.habit_detail_stat_current), Modifier.weight(1f))
        StatCell(stats.bestStreak, stringResource(R.string.habit_detail_stat_best), Modifier.weight(1f))
    }
}

@Composable
private fun StatCell(value: Int, label: String, modifier: Modifier = Modifier) {
    // TalkBack이 숫자와 이름을 한 번에 읽도록 묶는다
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value.toString(), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** 고른 날의 카드: 날짜, 담은 수, 담은 시각들. 고른 날이 없으면 판을 눌러보라는 안내만 둔다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayCard(state: HabitDetailState, modifier: Modifier = Modifier) {
    val day = state.selectedBoardDay
    val times = state.selectedDayBeads
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        if (day != null) {
            DayCardHeader(day = day, isToday = day == state.today, beads = times.size)
            if (times.isNotEmpty()) {
                val timeFormat = remember(state.zone) {
                    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(state.zone)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    times.forEach { TimeChip(timeFormat.format(it)) }
                }
            }
        }
        Text(
            text = stringResource(R.string.habit_detail_board_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = if (day != null) 10.dp else 0.dp),
        )
    }
}

@Composable
private fun DayCardHeader(day: LocalDate, isToday: Boolean, beads: Int, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    // 기기 언어에 맞는 "요일, 월 일" (영어 "Thursday, Dec 3", 한국어 "12월 3일 목요일")
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = if (beads == 0) {
        stringResource(R.string.habit_detail_day_empty)
    } else {
        pluralStringResource(R.plurals.habit_detail_day_beads, beads, beads)
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = dateFormat.format(day), style = MaterialTheme.typography.titleMedium)
        Text(
            text = if (isToday) stringResource(R.string.habit_detail_day_today, count) else count,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimeChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(TIME_CHIP_CORNER),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val TOP_BAR_HEIGHT = 56.dp
private val TIME_CHIP_CORNER = 16.dp

@Preview(widthDp = 390, heightDp = 1100)
@Composable
internal fun YearBoardPagePreview() {
    val today = LocalDate.of(2026, 12, 3)
    val zone = ZoneId.of("Asia/Seoul")
    val days = (0 until 337 step 3).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }
    val drops = days.map { it.atTime(7, 12).atZone(zone).toInstant() } + Instant.parse("2026-12-03T03:40:00Z")
    val state = HabitDetailState(
        isLoading = false,
        today = today,
        zone = zone,
        boardYear = 2026,
        selectedBoardDay = today,
        beadsByDay = days.associateWith { 1 },
        drops = drops.mapIndexed { i, at -> BeadDrop("b$i", "h", at) },
    )
    HabitTrackerTheme {
        YearBoardPage(state = state, beadDays = BeadDays(state.beadsByDay.keys), onIntent = {})
    }
}
