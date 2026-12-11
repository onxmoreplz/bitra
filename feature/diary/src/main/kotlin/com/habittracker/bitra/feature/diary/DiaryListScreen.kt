package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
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

/** 다이어리 목록: 흰 바탕에 나무 판자 띠, 맨 위에 오늘 카드, 아래에 달별 지난 글. */
@Composable
internal fun DiaryListScreen(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.diary_back),
                onBack = onBack,
                title = stringResource(R.string.diary_title),
                modifier = Modifier.padding(horizontal = ScreenPadding),
            )
            OakPlankStrip()
            val today = state.today
            if (!state.isLoading && today != null) {
                DiaryList(state = state, today = today, onIntent = onIntent)
            }
        }
    }
}

@Composable
private fun DiaryList(state: DiaryListState, today: LocalDate, onIntent: (DiaryListIntent) -> Unit) {
    val groups = remember(state.entries, today) { state.pastEntries.groupBy { it.date.withDayOfMonth(1) } }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = ListPadding),
        verticalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        item(key = "today") {
            TodayCard(today = today, entry = state.todayEntry, onClick = { onIntent(DiaryListIntent.OpenToday) })
        }
        if (groups.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.diary_empty),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = GowunDodum),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = SectionGap),
                )
            }
        }
        groups.forEach { (month, entries) ->
            item(key = "month-$month") { MonthHeading(month) }
            items(entries, key = { it.syncId }) { entry ->
                PastEntryRow(entry = entry, onClick = { onIntent(DiaryListIntent.OpenEntry(entry.date)) })
            }
        }
    }
}

/** 오늘 카드: 흰 카드에 오크 테두리와 왼쪽의 나무 책갈피 띠. 글이 있으면 미리보기, 없으면 쓰라는 안내. */
@Composable
private fun TodayCard(today: LocalDate, entry: DiaryEntry?, onClick: () -> Unit) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(width = 1.dp, color = OakBorder),
        shadowElevation = CardElevation,
        modifier = Modifier.fillMaxWidth().clip(CardShape).clickable(role = Role.Button, onClick = onClick),
    ) {
        Row {
            Box(modifier = Modifier.width(BookmarkWidth).height(CardMinHeight).background(OakMid))
            Column(modifier = Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(CardGap)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = CardSpacing) {
                    Text(
                        text = stringResource(R.string.diary_today_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = WalnutInk,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(OakChip)
                            .padding(horizontal = ChipPadding, vertical = 2.dp),
                    )
                    Text(
                        text = rememberLongDate(today),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (entry == null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = CardSpacing) {
                        BitraIconImage(icon = BitraIcon.Edit, tint = WalnutInk)
                        Text(
                            text = stringResource(R.string.diary_today_write),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = GowunDodum),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    EntryPreview(entry.body, lines = TODAY_PREVIEW_LINES)
                    Text(
                        text = stringResource(R.string.diary_today_continue),
                        style = MaterialTheme.typography.labelMedium,
                        color = WalnutInk,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthHeading(month: LocalDate) {
    val locale = Locale.getDefault()
    val label = remember(month, locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "yMMMM")
        month.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = WalnutInk,
        modifier = Modifier.padding(top = SectionGap),
    )
}

@Composable
private fun PastEntryRow(entry: DiaryEntry, onClick: () -> Unit) {
    val locale = Locale.getDefault()
    val weekday = remember(entry.date, locale) { entry.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(RowGap),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RowCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = RowPadding),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.size(DayChipSize).clip(CircleShape).background(OakChip),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = entry.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = WalnutInk,
            )
            Text(text = weekday, style = MaterialTheme.typography.labelSmall, color = WalnutInk)
        }
        EntryPreview(entry.body, lines = PAST_PREVIEW_LINES, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun EntryPreview(body: String, lines: Int, modifier: Modifier = Modifier) {
    Text(
        text = body.ifBlank { stringResource(R.string.diary_entry_empty_preview) },
        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = GowunDodum),
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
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

private val ScreenPadding = 20.dp
private val ListPadding = 20.dp
private val RowGap = 12.dp
private val SectionGap = 16.dp
private val CardShape = RoundedCornerShape(16.dp)
private val CardElevation = 2.dp
private val CardPadding = 16.dp
private val CardGap = 8.dp
private val CardSpacing = Arrangement.spacedBy(CardGap)
private val CardMinHeight = 88.dp
private val BookmarkWidth = 6.dp
private val ChipPadding = 10.dp
private val RowCorner = 12.dp
private val RowPadding = 6.dp
private val DayChipSize = 48.dp
private const val TODAY_PREVIEW_LINES = 3
private const val PAST_PREVIEW_LINES = 2
