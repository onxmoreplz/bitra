package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.ButtonBottomGap
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.component.isUnfolded
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.component.rememberTimeFormat
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DiaryHalf
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@Composable
internal fun DiaryListRoute(
    light: RoomLight,
    onBack: () -> Unit,
    onOpenEntry: (LocalDate) -> Unit,
    onOpenFeed: (book: DiaryHalf?) -> Unit,
    viewModel: DiaryListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnOpenFeed by rememberUpdatedState(onOpenFeed)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is DiaryListSideEffect.NavigateToEntry -> currentOnOpenEntry(effect.date)
                is DiaryListSideEffect.NavigateToFeed -> currentOnOpenFeed(effect.book)
            }
        }
    }
    // 켜 둔 채 자정을 넘겼다 돌아오면 새 오늘로 바꾼다
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(DiaryListIntent.Return) }
    DiaryListScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack, light = light)
    // 종이는 밤에도 밝다
    NightSystemBars(night = false)
}

/**
 * 다이어리 목록 (2026-12-28 사용자 선택 "책 한 쪽"): 화면이 곧 종이 한 쪽이고 그 위에 한 달과 고른 날의 글이 인쇄된 듯 놓인다.
 * 펼친 폴드·태블릿에서는 두 쪽이 된다 ([DiarySpread]).
 */
@Composable
internal fun DiaryListScreen(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
) {
    val spread = isUnfolded()
    DiaryTypography { DiaryGoalDialog(state = state, onIntent = onIntent) }
    PaperScreen(light = light, spread = spread, modifier = modifier) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.diary_back),
                onBack = onBack,
                actions = {
                    // 지난 글을 한 줄로 이어 보는 화면으로 간다
                    if (state.entries.isNotEmpty()) {
                        BitraTextButton(
                            text = stringResource(R.string.diary_feed_open),
                            onClick = { onIntent(DiaryListIntent.OpenFeed) },
                        )
                    }
                },
            )
            val month = state.month
            val selected = state.selected
            if (month != null && selected != null) {
                if (spread) {
                    DiarySpread(month = month, selected = selected, state = state, onIntent = onIntent)
                } else {
                    MonthAndDay(month = month, selected = selected, state = state, onIntent = onIntent)
                }
            }
        }
    }
}

/** 폰: 위에 한 달, 가는 선 아래 고른 날의 글. 낮은 화면에서는 날짜 칸을 좁히고, 그래도 모자라면 스크롤한다. */
@Composable
private fun MonthAndDay(
    month: YearMonth,
    selected: LocalDate,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
) {
    BoxWithConstraints {
        val weeks = rememberWeeks(month).size
        val rest = MonthHeadHeight + LineTop + DayTitleHeight + TextMinHeight + ButtonArea
        val dayHeight = ((maxHeight - rest) / weeks).coerceIn(MinDayHeight, MaxDayHeight)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .height(maxOf(maxHeight, rest + dayHeight * weeks)),
        ) {
            DiaryMonth(
                month = month,
                state = state,
                onIntent = onIntent,
                dayHeight = dayHeight,
                modifier = Modifier.padding(horizontal = PageSide - GridInset),
            )
            PaperLine(modifier = Modifier.padding(top = LineTop).pageSides())
            DayTitle(date = selected, state = state)
            SelectedPreview(state = state, onIntent = onIntent, modifier = Modifier.weight(1f).pageSides())
            if (state.canOpenSelected) {
                OpenButton(state = state, onIntent = onIntent, modifier = Modifier.padding(horizontal = ButtonSide))
            }
        }
    }
}

/** 고른 날: 왼쪽에 "12일 토요일", 오른쪽에 그날 쓴 시각. */
@Composable
private fun DayTitle(date: LocalDate, state: DiaryListState) {
    val spoken = rememberLongDate(date)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(DayTitleHeight).pageSides(),
    ) {
        Text(
            text = rememberDateFormat("dEEEE").format(date).asDateTitle(Locale.getDefault()),
            style = DayTitleStyle,
            color = PressInk,
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { contentDescription = spoken },
        )
        state.writtenAt?.let { at ->
            Text(text = rememberTimeFormat().format(at), style = TimeStyle, color = PressSoft)
        }
    }
}

/** 고른 날의 글, 없으면 빈 종이의 한 마디. 들어가는 줄까지만 보이고 끝은 줄임표로 맺는다. 눌러도 아래 버튼과 같이 열린다. */
@Composable
internal fun SelectedPreview(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = state.selectedEntry
    val empty = if (state.selected == state.today) R.string.diary_empty_today else R.string.diary_empty_past
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().clickable(
            enabled = state.canOpenSelected,
            onClick = { onIntent(DiaryListIntent.OpenSelected) },
        ),
    ) {
        val line = with(LocalDensity.current) { PageText.lineHeight.toDp() }
        Text(
            text = entry?.body ?: stringResource(empty),
            style = PageText,
            color = if (entry == null) PressSoft else PressInk,
            maxLines = (maxHeight / line).toInt().coerceAtLeast(1),
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 글을 여는 하나뿐인 버튼. 쓴 글은 읽기 모드로, 빈 날은 쓰기로 열린다. */
@Composable
internal fun OpenButton(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BitraButton(
        text = stringResource(
            if (state.selectedEntry == null) R.string.diary_button_write else R.string.diary_button_read,
        ),
        onClick = { onIntent(DiaryListIntent.OpenSelected) },
        modifier = modifier.padding(top = ButtonGap, bottom = ButtonBottomGap).buttonWidth(),
    )
}

private val DayTitleStyle = TextStyle(fontFamily = MaruBuri, fontSize = 17.textDp, lineHeight = 24.textDp)
private val TimeStyle = TextStyle(fontFamily = GowunDodum, fontSize = 12.textDp, lineHeight = 16.textDp)

private val LineTop = 14.dp
private val DayTitleHeight = 66.dp
private val TextMinHeight = 124.dp
private val ButtonSide = 24.dp
private val ButtonGap = 12.dp
private val ButtonArea = 82.dp
private val MaxDayHeight = 42.dp
private val MinDayHeight = 34.dp
