package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
internal fun DiaryListRoute(
    onBack: () -> Unit,
    onOpenEntry: (LocalDate) -> Unit,
    viewModel: DiaryListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is DiaryListSideEffect.NavigateToEntry -> currentOnOpenEntry(effect.date)
            }
        }
    }
    DiaryListScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/** 다이어리 목록 (2026-12-13 시안): 위쪽 줄, 월 달력, 고른 날의 글과 아래 버튼. */
@Composable
internal fun DiaryListScreen(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            val month = state.month
            val today = state.today
            val selected = state.selected
            DiaryGoalDialog(state = state, onIntent = onIntent)
            DiaryTopBar(year = month?.year, onBack = onBack, onAdd = { onIntent(DiaryListIntent.OpenToday) })
            HorizontalDivider(color = PaperLine)
            if (month != null && today != null && selected != null) {
                GoalCard(
                    month = month,
                    goals = state.goals,
                    onEdit = { onIntent(DiaryListIntent.EditGoal(it)) },
                    modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = SectionGap),
                )
                MonthNavigator(month = month, state = state, onIntent = onIntent)
                CalendarGrid(month = month, state = state, today = today, selected = selected, onIntent = onIntent)
                HorizontalDivider(color = PaperLine, modifier = Modifier.padding(top = GridBottomGap))
                DayPanel(state = state, today = today, selected = selected, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun DiaryTopBar(year: Int?, onBack: () -> Unit, onAdd: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(horizontal = ScreenPadding / 2)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        year?.let {
            Text(
                text = stringResource(R.string.diary_title_year, it),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        BitraIconButton(
            icon = BitraIcon.Plus,
            contentDescription = stringResource(R.string.diary_add),
            onClick = onAdd,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun MonthNavigator(month: YearMonth, state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val locale = Locale.getDefault()
    val label = remember(month, locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "yMMMM")
        month.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(top = SectionGap),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_previous_month),
            onClick = { onIntent(DiaryListIntent.PreviousMonth) },
            enabled = state.canGoPrevious,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = SectionGap),
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.diary_next_month),
            onClick = { onIntent(DiaryListIntent.NextMonth) },
            enabled = state.canGoNext,
        )
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    onIntent: (DiaryListIntent) -> Unit,
) {
    val locale = Locale.getDefault()
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDay) { monthWeeks(month, firstDay) }
    val written = remember(state.entries) { state.entries.map { it.date }.toSet() }
    Column(modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = SectionGap)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            for (offset in 0 until DAYS_IN_WEEK) {
                val day = firstDay.plus(offset.toLong())
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                )
            }
        }
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(CELL_RATIO), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                isToday = date == today,
                                isSelected = date == selected,
                                isFuture = date > today,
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

/** 한 칸: 날짜 숫자, 오늘은 가는 갈색 테, 고른 날은 주색 바탕. 글이 있으면 숫자 아래에 점. */
@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    isFuture: Boolean,
    hasEntry: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(DaySize)
                .clip(CircleShape)
                .background(if (isSelected) OakChip else Color.Transparent, CircleShape)
                .then(if (isToday) Modifier.border(1.dp, OakDark, CircleShape) else Modifier)
                .clickable(enabled = !isFuture, role = Role.Button, onClick = onClick),
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isFuture) MaterialTheme.colorScheme.outline else WalnutInk,
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(DotSize)
                .background(if (hasEntry) WalnutInk else Color.Transparent, CircleShape),
        )
    }
}

/** 고른 날의 글: 날짜(글이 있으면 오른쪽에 쓴 시각), 미리보기 또는 안내, 아래 버튼. */
@Composable
private fun DayPanel(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    onIntent: (DiaryListIntent) -> Unit,
) {
    val entry = state.selectedEntry
    val isToday = selected == today
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = ScreenPadding, vertical = SectionGap)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = rememberLongDate(selected),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = WalnutInk,
                modifier = Modifier.weight(1f),
            )
            if (entry != null) {
                Text(
                    text = rememberTimeOfDay(entry.updatedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = entry?.body
                ?: stringResource(if (isToday) R.string.diary_empty_today else R.string.diary_empty_past),
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = GowunDodum),
            color = if (entry == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = PREVIEW_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = CardGap).weight(1f),
        )
        // 빈 지난 날은 열 것이 없어 버튼을 두지 않는다
        if (isToday || entry != null) {
            BitraButton(
                text = stringResource(
                    when {
                        !isToday -> R.string.diary_button_read
                        entry == null -> R.string.diary_button_write
                        else -> R.string.diary_button_edit
                    },
                ),
                onClick = { onIntent(DiaryListIntent.OpenSelected) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** [month] 의 주 단위 칸. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

/** 기기 언어에 맞는 긴 날짜: "12월 12일 토요일" / "Saturday, December 12". */
@Composable
internal fun rememberLongDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    return remember(date, locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "MMMMdEEEE")
        date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

@Composable
private fun rememberTimeOfDay(instant: Instant): String {
    val locale = Locale.getDefault()
    return remember(instant, locale) {
        val formatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
        formatter.format(instant.atZone(ZoneId.systemDefault()))
    }
}

private val ScreenPadding = 20.dp
private val SectionGap = 16.dp
private val CardGap = 8.dp
private val TopBarHeight = 56.dp
private val GridBottomGap = 8.dp
private val DaySize = 34.dp
private val DotSize = 5.dp
private const val DAYS_IN_WEEK = 7
private const val CELL_RATIO = 1.2f
private const val PREVIEW_LINES = 4
