package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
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

/** 다이어리 목록 (2026-12-22 사진 시안): 제목은 해와 달, 위에는 받침에 기댄 종이 달력, 아래에는 고른 날을 펼친 줄 노트. */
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
    val scroll = rememberScrollState()
    Surface(
        color = Color.White,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            val today = state.today
            val selected = state.selected
            DiaryGoalDialog(state = state, onIntent = onIntent)
            DiaryTopBar(state = state, onIntent = onIntent, onBack = onBack)
            if (state.month != null && today != null && selected != null) {
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val fit = sceneFit(maxWidth, maxHeight)
                    // 화면이 길면 달력은 위, 책과 버튼은 아래에 붙인다
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.verticalScroll(scroll).heightIn(min = maxHeight),
                    ) {
                        DeskCalendar(state = state, onIntent = onIntent, fit = fit)
                        DayPage(state = state, today = today, selected = selected, onIntent = onIntent, fit = fit)
                    }
                }
            }
        }
    }
}

/** 버튼까지 한 화면에 들어오도록 달력과 책을 줄일 배율. [MIN_FIT] 보다 작아져야 하면 거기서 멈추고 스크롤한다. */
private fun sceneFit(width: Dp, height: Dp): Float {
    val calendar = MonthDesk.height * (width / MonthDesk.width).coerceAtMost(1f)
    val book = BookHeight * (width / BookWidth).coerceAtMost(1f)
    return ((height - ButtonHeight - ButtonBottom) / (calendar + book)).coerceIn(MIN_FIT, 1f)
}

@Composable
private fun DiaryTopBar(state: DiaryListState, onIntent: (DiaryListIntent) -> Unit, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(horizontal = ScreenPadding / 2)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        state.month?.let { month ->
            MonthTitle(month = month, state = state, onIntent = onIntent, modifier = Modifier.align(Alignment.Center))
        }
    }
}

/** 고른 날의 펼친 책과 버튼. 책을 눌러도 버튼과 같이 글이 열린다. */
@Composable
private fun DayPage(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    onIntent: (DiaryListIntent) -> Unit,
    fit: Float,
) {
    val entry = state.selectedEntry
    // 쓸 수 있는 날이면 쓰기·수정, 쓸 수 없는 날은 글이 있을 때만 열린다
    val canWrite = DiaryEntry.canEdit(selected, today)
    val canOpen = canWrite || entry != null
    val open = { onIntent(DiaryListIntent.OpenSelected) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        EntrySpread(
            entry = entry,
            date = selected,
            fit = fit,
            emptyText = stringResource(
                if (selected == today) R.string.diary_empty_today else R.string.diary_empty_past,
            ),
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = canOpen,
                onClick = open,
            ),
        )
        if (canOpen) {
            BitraButton(
                text = stringResource(
                    when {
                        !canWrite -> R.string.diary_button_read
                        entry == null -> R.string.diary_button_write
                        else -> R.string.diary_button_edit
                    },
                ),
                onClick = open,
                containerColor = BitraWalnut,
                contentColor = Color.White,
                modifier = Modifier
                    .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding)
                    .padding(bottom = ButtonBottom),
            )
        }
    }
}

/** 글 앞부분을 왼쪽 쪽에서 오른쪽 쪽으로 이어 적은 펼친 책. */
@Composable
private fun EntrySpread(
    entry: DiaryEntry?,
    date: LocalDate,
    emptyText: String,
    fit: Float,
    modifier: Modifier = Modifier,
) {
    OpenBook(
        modifier = modifier,
        fit = fit,
        left = {
            LeafCorner(text = rememberShortDate(date), color = PressInk, align = TextAlign.Start)
            if (entry == null) {
                Text(text = emptyText, style = LeafText, color = PressSoft)
            } else {
                Text(text = rememberSpread(entry.body).first, style = LeafText, color = PressInk, maxLines = LEFT_LINES)
            }
        },
        right = {
            LeafCorner(
                text = entry?.let { rememberTimeOfDay(it.updatedAt) }.orEmpty(),
                color = PressSoft,
                align = TextAlign.End,
            )
            Text(
                text = entry?.let { rememberSpread(it.body).second }.orEmpty(),
                style = LeafText,
                color = PressInk,
                maxLines = RIGHT_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

/** 왼쪽 쪽에 들어가는 줄까지와 그 나머지. */
@Composable
private fun rememberSpread(body: String): Pair<String, String> {
    val measurer = rememberTextMeasurer()
    val width = with(LocalDensity.current) { LeafWidth.roundToPx() }
    return remember(body, measurer, width) {
        val layout = measurer.measure(body, LeafText, constraints = Constraints(maxWidth = width))
        if (layout.lineCount <= LEFT_LINES) {
            body to ""
        } else {
            val end = layout.getLineEnd(LEFT_LINES - 1)
            body.substring(0, end).trimEnd() to body.substring(end).trimStart()
        }
    }
}

/** 쪽 위쪽 바깥 모서리의 첫 줄에 적은 날짜·시각. */
@Composable
private fun LeafCorner(text: String, color: Color, align: TextAlign) {
    Text(
        text = text,
        style = LeafText,
        color = color,
        textAlign = align,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun rememberShortDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    return remember(date, locale) {
        date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMdEEE"), locale))
    }
}

private val ScreenPadding = 20.dp
private val TopBarHeight = 56.dp
private val ButtonBottom = 12.dp
private val ButtonHeight = 56.dp
private const val MIN_FIT = 0.84f
private const val LEFT_LINES = 8
private const val RIGHT_LINES = 8
