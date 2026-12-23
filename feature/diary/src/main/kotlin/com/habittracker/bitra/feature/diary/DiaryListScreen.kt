package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate

@Composable
internal fun DiaryListRoute(
    onBack: () -> Unit,
    onOpenEntry: (LocalDate) -> Unit,
    onOpenFeed: () -> Unit,
    viewModel: DiaryListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnOpenFeed by rememberUpdatedState(onOpenFeed)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is DiaryListSideEffect.NavigateToEntry -> currentOnOpenEntry(effect.date)
                DiaryListSideEffect.NavigateToFeed -> currentOnOpenFeed()
            }
        }
    }
    // 켜 둔 채 자정을 넘겼다 돌아오면 새 오늘로 바꾼다
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(DiaryListIntent.Return) }
    DiaryListScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/** 다이어리 목록 (2026-12-22 사진 시안): 위에는 받침에 기댄 종이 달력, 아래 남은 자리는 고른 날의 노트 한 쪽. */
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
    Surface(
        color = Color.White,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.fillMaxSize(),
    ) {
        val today = state.today
        val selected = state.selected
        DiaryGoalDialog(state = state, onIntent = onIntent)
        BoxWithConstraints(modifier = Modifier.safeDrawingPadding()) {
            if (state.month != null && today != null && selected != null) {
                val fit = calendarFit(maxWidth, maxHeight)
                val calendar = MonthDesk.height * (maxWidth / MonthDesk.width).coerceAtMost(1f) * fit
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .height(maxOf(maxHeight, SceneTop + calendar + PageMinHeight + ButtonArea)),
                ) {
                    DeskCalendar(
                        state = state,
                        onIntent = onIntent,
                        fit = fit,
                        modifier = Modifier.padding(top = SceneTop),
                    )
                    DayPage(
                        state = state,
                        today = today,
                        selected = selected,
                        onIntent = onIntent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            BitraIconButton(
                icon = BitraIcon.Back,
                contentDescription = stringResource(R.string.diary_back),
                onClick = onBack,
                modifier = Modifier.padding(start = BackStart, top = BackTop),
            )
            if (state.entries.isNotEmpty()) {
                FeedLink(
                    onClick = { onIntent(DiaryListIntent.OpenFeed) },
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = BackStart, top = BackTop),
                )
            }
        }
    }
}

/** 종이 오른쪽의 빈 벽에 놓인 작은 글자: 지난 글을 한 줄로 이어 보는 화면으로 간다. */
@Composable
private fun FeedLink(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(LinkHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = LinkPadding),
    ) {
        Text(
            text = stringResource(R.string.diary_feed_open),
            style = MaterialTheme.typography.labelMedium,
            color = WalnutInk,
        )
    }
}

/** 책장이 [PageMinHeight] 는 보이도록 달력을 줄일 배율. [MIN_FIT] 보다 작아져야 하면 거기서 멈추고 스크롤한다. */
private fun calendarFit(width: Dp, height: Dp): Float {
    val calendar = MonthDesk.height * (width / MonthDesk.width).coerceAtMost(1f)
    return ((height - SceneTop - PageMinHeight - ButtonArea) / calendar).coerceIn(MIN_FIT, 1f)
}

/** 달력 아래 남은 자리를 채우는 책장 한 쪽과 버튼. 책장을 눌러도 버튼과 같이 글이 열린다. */
@Composable
private fun DayPage(
    state: DiaryListState,
    today: LocalDate,
    selected: LocalDate,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = state.selectedEntry
    // 쓴 글은 읽기 모드로 열리고(고치기는 그 안에서), 쓸 수 없는 날은 글이 있을 때만 열린다
    val canWrite = DiaryEntry.canEdit(selected, today)
    val canOpen = canWrite || entry != null
    val open = { onIntent(DiaryListIntent.OpenSelected) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        BookPage(
            modifier = Modifier.weight(1f).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = canOpen,
                onClick = open,
            ),
        ) {
            PageDate(date = selected)
            PagePreview(
                text = entry?.body ?: stringResource(
                    if (selected == today) R.string.diary_empty_today else R.string.diary_empty_past,
                ),
                color = if (entry == null) PressSoft else PressInk,
                modifier = Modifier.weight(1f),
            )
        }
        if (canOpen) {
            BitraButton(
                text = stringResource(
                    if (entry == null) R.string.diary_button_write else R.string.diary_button_read,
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

/** 종이에 들어가는 줄까지만 보이는 글. 다 보이지 않으면 끝을 줄임표로 맺는다. */
@Composable
private fun PagePreview(text: String, color: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val line = with(LocalDensity.current) { PageText.lineHeight.toDp() }
        Text(
            text = text,
            style = PageText,
            color = color,
            maxLines = (maxHeight / line).toInt().coerceAtLeast(1),
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val ScreenPadding = 20.dp

/** 뒤로 가기는 종이 왼쪽의 빈 벽에 놓인다. 제목 줄을 따로 두지 않는다. */
private val BackStart = 4.dp
private val BackTop = 4.dp
private val LinkHeight = 48.dp
private val LinkPadding = 6.dp
private val SceneTop = 8.dp
private val PageMinHeight = 250.dp
private val ButtonBottom = 12.dp
private val ButtonArea = 68.dp
private const val MIN_FIT = 0.84f
