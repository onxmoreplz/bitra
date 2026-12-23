package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.format.TextStyle as DayStyle

@Composable
internal fun DiaryFeedRoute(
    onBack: () -> Unit,
    onOpenEntry: (LocalDate) -> Unit,
    viewModel: DiaryFeedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is DiaryFeedSideEffect.NavigateToEntry -> currentOnOpenEntry(effect.date)
            }
        }
    }
    DiaryFeedScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/** 모아보기: 왼쪽에 날짜, 오른쪽에 글. 달이 바뀌는 곳에만 작은 제목을 둔다. 누르면 그 글이 읽기 모드로 열린다. */
@Composable
internal fun DiaryFeedScreen(
    state: DiaryFeedState,
    onIntent: (DiaryFeedIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DiaryTypography {
        Surface(color = Color.White, contentColor = PressInk, modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.safeDrawingPadding()) {
                FeedTopBar(onBack = onBack)
                SearchField(
                    query = state.query,
                    onSearch = { onIntent(DiaryFeedIntent.Search(it)) },
                    modifier = Modifier.padding(horizontal = SidePadding),
                )
                if (!state.isLoading && state.entries.isEmpty()) {
                    Text(
                        text = stringResource(
                            if (state.isSearching) R.string.diary_search_none else R.string.diary_empty_today,
                        ),
                        style = PageText,
                        color = PressSoft,
                        modifier = Modifier.padding(horizontal = SidePadding, vertical = RowPadding),
                    )
                } else {
                    Feed(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FeedTopBar(onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(horizontal = BarPadding)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = stringResource(R.string.diary_feed_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun Feed(state: DiaryFeedState, onIntent: (DiaryFeedIntent) -> Unit, modifier: Modifier = Modifier) {
    val list = rememberLazyListState()
    val loaded by rememberUpdatedState(state.entries.size)
    val nearEnd by remember(list) {
        derivedStateOf {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= loaded - PREFETCH
        }
    }
    val currentOnIntent by rememberUpdatedState(onIntent)
    // 새 쪽을 읽고도 끝에 가까우면 다시 부른다 (화면이 길어 한 쪽이 다 보일 때)
    LaunchedEffect(nearEnd, state.entries.size, state.hasMore) {
        if (nearEnd && state.hasMore) currentOnIntent(DiaryFeedIntent.ScrollNearEnd)
    }
    // 찾는 말이 바뀌면 맨 위부터 보인다. 글을 열었다 돌아온 것이면 보던 자리에 그대로 둔다
    var shownQuery by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(state.query) {
        if (shownQuery != state.query) {
            shownQuery = state.query
            list.scrollToItem(0)
        }
    }
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = ListBottom), modifier = modifier.fillMaxWidth()) {
        if (state.memory != null && !state.isSearching) {
            item(key = MEMORY_KEY) {
                MemoryCard(
                    memory = state.memory,
                    onClick = { onIntent(DiaryFeedIntent.OpenEntry(state.memory.entry.date)) },
                    modifier = Modifier.padding(start = SidePadding, end = SidePadding, top = MemoryTop),
                )
            }
        }
        itemsIndexed(state.entries, key = { _, entry -> entry.date.toString() }) { index, entry ->
            val month = YearMonth.from(entry.date)
            val startsMonth = index == 0 || YearMonth.from(state.entries[index - 1].date) != month
            Column {
                if (startsMonth) MonthLabel(month = month) else FeedDivider()
                FeedRow(
                    entry = entry,
                    query = state.query,
                    onClick = { onIntent(DiaryFeedIntent.OpenEntry(entry.date)) },
                )
            }
        }
    }
}

@Composable
private fun MonthLabel(month: YearMonth) {
    val locale = Locale.getDefault()
    val text = remember(month, locale) {
        month.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale))
    }
    Text(
        text = text,
        style = MonthStyle,
        modifier = Modifier.padding(start = SidePadding, top = MonthTop, bottom = MonthBottom),
    )
}

@Composable
private fun FeedDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = RowLine,
        modifier = Modifier.padding(start = SidePadding + DateWidth, end = SidePadding),
    )
}

@Composable
private fun FeedRow(entry: DiaryEntry, query: String, onClick: () -> Unit) {
    val locale = Locale.getDefault()
    val spoken = rememberLongDate(entry.date)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SidePadding, vertical = RowPadding),
    ) {
        Column(modifier = Modifier.width(DateWidth).clearAndSetSemantics { contentDescription = spoken }) {
            Text(text = entry.date.dayOfMonth.toString(), style = DayNumberStyle)
            Text(text = entry.date.dayOfWeek.getDisplayName(DayStyle.SHORT, locale), style = WeekdayStyle)
        }
        Text(
            text = remember(entry.body, query) { foundText(entry.body, query) },
            style = PageText,
            color = PressInk,
            maxLines = BODY_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private val MonthStyle = TextStyle(
    fontFamily = MaruBuri,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.6.sp,
    color = PressSoft,
)
private val DayNumberStyle = TextStyle(
    fontFamily = MaruBuri,
    fontSize = 21.sp,
    lineHeight = 25.sp,
    color = PressInk,
)
private val WeekdayStyle = TextStyle(
    fontFamily = MaruBuri,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    color = Color(0xFFA98B72),
)
private val RowLine = Color(0xFFEFECE8)
private val TopBarHeight = 56.dp
private val BarPadding = 10.dp
private val SidePadding = 24.dp
private val DateWidth = 52.dp
private val RowPadding = 18.dp
private val MonthTop = 22.dp
private val MonthBottom = 2.dp
private val ListBottom = 32.dp
private val MemoryTop = 16.dp
private const val MEMORY_KEY = "memory"

/** 한 편은 이만큼만 보이고 나머지는 눌러서 읽는다. */
private const val BODY_LINES = 6

/** 끝에서 이만큼 남았을 때 다음 쪽을 미리 읽는다. */
private const val PREFETCH = 5
