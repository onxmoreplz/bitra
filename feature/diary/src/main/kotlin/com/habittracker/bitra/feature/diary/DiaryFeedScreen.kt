package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.diaryHalfName
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun DiaryFeedRoute(
    light: RoomLight,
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
    DiaryFeedScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack, light = light)
    DiarySystemBars()
}

/**
 * 모아보기: "12/23 (수)" 한 줄 아래에 글. 해가 바뀌는 곳에만 작은 제목을 둔다. 누르면 그 글이 읽기 모드로 열린다.
 * 찾기 칸은 머리줄의 돋보기를 눌러야 열리고, 다시 누르거나 뒤로 가면 닫힌다.
 */
@Composable
internal fun DiaryFeedScreen(
    state: DiaryFeedState,
    onIntent: (DiaryFeedIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
) {
    BackHandler(enabled = state.isSearchOpen) { onIntent(DiaryFeedIntent.ToggleSearch) }
    DiaryWall(light = light, modifier = modifier) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .imePadding(),
        ) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.diary_back),
                onBack = onBack,
                title = state.book?.let { stringResource(R.string.diary_feed_title_book, diaryHalfName(it)) }
                    ?: stringResource(R.string.diary_feed_title),
                actions = {
                    SearchToggle(
                        isOpen = state.isSearchOpen,
                        onClick = { onIntent(DiaryFeedIntent.ToggleSearch) },
                    )
                },
            )
            Box(modifier = Modifier.fillMaxWidth().animateContentSize()) {
                if (state.isSearchOpen) {
                    SearchField(
                        query = state.query,
                        onSearch = { onIntent(DiaryFeedIntent.Search(it)) },
                        modifier = Modifier.pageSides(),
                    )
                }
            }
            if (!state.isLoading && state.entries.isEmpty()) {
                Text(
                    text = stringResource(
                        if (state.isSearching) R.string.diary_search_none else R.string.diary_empty_today,
                    ),
                    style = PageSmallText,
                    color = PressSoft,
                    modifier = Modifier.pageSides().padding(vertical = RowPadding),
                )
            } else {
                Feed(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SearchToggle(isOpen: Boolean, onClick: () -> Unit) {
    BitraIconButton(
        icon = if (isOpen) BitraIcon.Close else BitraIcon.Search,
        contentDescription = stringResource(if (isOpen) R.string.diary_search_close else R.string.diary_search_open),
        onClick = onClick,
    )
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
    val bottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = list,
        contentPadding = PaddingValues(bottom = ListBottom + bottomBar),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (state.memory != null && !state.isSearching) {
            item(key = MEMORY_KEY) {
                MemoryCard(
                    memory = state.memory,
                    onClick = { onIntent(DiaryFeedIntent.OpenEntry(state.memory.entry.date)) },
                    modifier = Modifier.padding(top = MemoryTop),
                )
            }
        }
        itemsIndexed(state.entries, key = { _, entry -> entry.date.toString() }) { index, entry ->
            val startsYear = index == 0 || state.entries[index - 1].date.year != entry.date.year
            Column {
                if (startsYear) YearLabel(date = entry.date) else FeedDivider()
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
private fun YearLabel(date: LocalDate) {
    val locale = Locale.getDefault()
    val text = remember(date.year, locale) {
        date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "y"), locale))
    }
    Text(
        text = text,
        style = YearStyle,
        color = PressSoft,
        modifier = Modifier.pageSides().padding(top = YearTop, bottom = YearBottom),
    )
}

@Composable
private fun FeedDivider() {
    PaperLine(modifier = Modifier.pageSides())
}

@Composable
private fun FeedRow(entry: DiaryEntry, query: String, onClick: () -> Unit) {
    val spoken = rememberLongDate(entry.date)
    Column(
        verticalArrangement = Arrangement.spacedBy(DateGap),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .pageSides()
            .padding(vertical = RowPadding),
    ) {
        Text(
            text = shortDate(entry.date),
            style = DayStyle,
            color = PressSoft,
            modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
        )
        if (query.isBlank()) {
            // 글자색을 섞지 않은 글은 어절 안에서 줄이 끊기지 않는다 (CMP-07)
            Text(
                text = entry.body,
                style = PageSmallText,
                color = PressInk,
                maxLines = BODY_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            val found = FoundInk.now
            Text(
                text = remember(entry.body, query, found) { foundText(entry.body, query, found) },
                style = PageSmallText,
                color = PressInk,
                maxLines = BODY_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val YearStyle = TextStyle(
    fontFamily = MaruBuri,
    fontSize = 13.textDp,
    lineHeight = 18.textDp,
    letterSpacing = 0.6.textDp,
)
private val DayStyle = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 12.textDp,
    lineHeight = 16.textDp,
)
private val DateGap = 6.dp
private val RowPadding = 18.dp
private val YearTop = 22.dp
private val YearBottom = 2.dp
private val ListBottom = 32.dp
private val MemoryTop = 16.dp
private const val MEMORY_KEY = "memory"

/** 한 편은 이만큼만 보이고 나머지는 눌러서 읽는다. */
private const val BODY_LINES = 6

/** 끝에서 이만큼 남았을 때 다음 쪽을 미리 읽는다. */
private const val PREFETCH = 5
