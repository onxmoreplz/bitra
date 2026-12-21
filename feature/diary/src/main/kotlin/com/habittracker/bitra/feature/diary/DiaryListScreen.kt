package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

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

/** 다이어리 목록 (2026-12-13 시안, 2026-12-15 시안으로 다시 맞춤): 위쪽 줄, 월 달력, 고른 날의 글과 아래 버튼. */
@Composable
internal fun DiaryListScreen(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DiaryTypography { DiaryListBody(state, onIntent, onBack, modifier) }
}

@Composable
private fun DiaryListBody(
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
            DiaryTopBar(onBack = onBack, onAdd = { onIntent(DiaryListIntent.OpenToday) })
            HorizontalDivider(color = PaperLine)
            if (month != null && today != null && selected != null) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    GoalCard(
                        month = month,
                        goals = state.goals,
                        onEdit = { onIntent(DiaryListIntent.EditGoal) },
                        modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = SectionGap),
                    )
                    DeskCalendar(
                        month = month,
                        today = today,
                        selected = selected,
                        written = remember(state.entries) { WrittenDays(state.writtenDates) },
                        onSelect = { onIntent(DiaryListIntent.SelectDate(it)) },
                        onPrevious = { onIntent(DiaryListIntent.PreviousMonth) },
                        onNext = { onIntent(DiaryListIntent.NextMonth) },
                        canGoPrevious = state.canGoPrevious,
                        canGoNext = state.canGoNext,
                        modifier = Modifier.padding(top = SectionGap),
                    )
                    DayNotebook(state = state, today = today, selected = selected, onIntent = onIntent)
                }
            }
        }
    }
}

@Composable
private fun DiaryTopBar(onBack: () -> Unit, onAdd: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(horizontal = ScreenPadding / 2)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = stringResource(R.string.diary_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
        BitraIconButton(
            icon = BitraIcon.Plus,
            contentDescription = stringResource(R.string.diary_add),
            onClick = onAdd,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/** 고른 날의 글을 노트 한 장으로: 날짜(글이 있으면 쓴 시각), 미리보기 또는 안내, 아래 버튼. 노트를 눌러도 연다. */
@Composable
private fun DayNotebook(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    onIntent: (DiaryListIntent) -> Unit,
) {
    val entry = state.selectedEntry
    val isToday = selected == today
    val canOpen = isToday || entry != null
    val open = { onIntent(DiaryListIntent.OpenSelected) }
    Column(modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = SectionGap, bottom = SectionGap)) {
        DiaryNotebook(modifier = if (canOpen) Modifier.clickable(role = Role.Button, onClick = open) else Modifier) {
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
            RuledText(
                text = entry?.body
                    ?: stringResource(if (isToday) R.string.diary_empty_today else R.string.diary_empty_past),
                color = if (entry == null) EmptyInk else MaterialTheme.colorScheme.onBackground,
                minLines = PREVIEW_LINES,
            )
        }
        // 빈 지난 날은 열 것이 없어 버튼을 두지 않는다
        if (canOpen) {
            BitraButton(
                text = stringResource(
                    when {
                        !isToday -> R.string.diary_button_read
                        entry == null -> R.string.diary_button_write
                        else -> R.string.diary_button_edit
                    },
                ),
                onClick = open,
                containerColor = BitraWalnut,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth().padding(top = SectionGap),
            )
        }
    }
}

/** 노트 위의 읽기용 글: 줄마다 점선이 받친다. 길면 [PREVIEW_LINES] 줄에서 줄인다. */
@Composable
private fun RuledText(text: String, color: Color, minLines: Int) {
    val style = MaterialTheme.typography.bodyLarge.copy(fontFamily = GowunDodum, lineHeight = NotebookLine)
    Text(
        text = text,
        style = style,
        color = color,
        minLines = minLines,
        maxLines = PREVIEW_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = CardGap)
            .drawBehind { dashedRules(NotebookLine.toPx(), RuleLift.toPx()) },
    )
}

/** [month] 의 주 단위 칸. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

private val ScreenPadding = 20.dp
private val SectionGap = 16.dp
private val CardGap = 8.dp
private val TopBarHeight = 56.dp
private const val DAYS_IN_WEEK = 7
private const val PREVIEW_LINES = 4
private val NotebookLine = 30.sp
private val RuleLift = 6.dp

// 빈 안내 글 색. 버튼 색은 앱 공용 둘 뿐이다 (2026-12-17).
private val EmptyInk = Color(0xFFB0A79E)
