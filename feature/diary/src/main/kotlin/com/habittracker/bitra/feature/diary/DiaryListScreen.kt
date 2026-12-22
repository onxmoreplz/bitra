package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.Instant
import java.time.LocalDate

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

/** 다이어리 목록 (2026-12-22 사진 시안): 위에는 받침에 꽂힌 종이 달력, 아래에는 고른 날의 노트와 버튼. */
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
            val today = state.today
            val selected = state.selected
            DiaryGoalDialog(state = state, onIntent = onIntent)
            DiaryTopBar(onBack = onBack, onAdd = { onIntent(DiaryListIntent.OpenToday) })
            if (state.month != null && today != null && selected != null) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    DeskCalendar(state = state, onIntent = onIntent)
                    DayPage(state = state, today = today, selected = selected, onIntent = onIntent)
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

/** 고른 날의 노트 한 장: 날짜, 쓴 시각, 글 앞부분 또는 안내. 노트를 눌러도 아래 버튼과 같이 글이 열린다. */
@Composable
private fun DayPage(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    onIntent: (DiaryListIntent) -> Unit,
) {
    val entry = state.selectedEntry
    // 쓸 수 있는 날이면 쓰기·수정, 쓸 수 없는 날은 글이 있을 때만 열린다
    val canWrite = DiaryEntry.canEdit(selected, today)
    val canOpen = canWrite || entry != null
    val open = { onIntent(DiaryListIntent.OpenSelected) }
    Column {
        DiaryNotebook(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = canOpen,
                onClick = open,
            ),
        ) {
            PageDate(date = selected, writtenAt = entry?.updatedAt)
            val lineHeight = with(LocalDensity.current) { NoteText.lineHeight.toPx() }
            Text(
                text = entry?.body
                    ?: stringResource(if (selected == today) R.string.diary_empty_today else R.string.diary_empty_past),
                style = NoteText,
                color = if (entry == null) PressFaint else PressInk,
                minLines = PREVIEW_LINES,
                maxLines = PREVIEW_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().ruled(lineHeight),
            )
        }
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(bottom = ButtonBottom),
            )
        }
    }
}

/** 노트 첫 줄: 날짜와 (글이 있으면) 쓴 시각. */
@Composable
internal fun PageDate(date: LocalDate, modifier: Modifier = Modifier, writtenAt: Instant? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().padding(bottom = DateGap)) {
        Text(
            text = rememberLongDate(date),
            style = MaterialTheme.typography.titleMedium,
            color = WalnutInk,
            modifier = Modifier.weight(1f),
        )
        if (writtenAt != null) {
            Text(
                text = rememberTimeOfDay(writtenAt),
                style = MaterialTheme.typography.labelMedium,
                color = PressSoft,
            )
        }
    }
}

private val ScreenPadding = 20.dp
private val TopBarHeight = 56.dp
private val DateGap = 4.dp
private val ButtonBottom = 16.dp
private const val PREVIEW_LINES = 3
