package com.habittracker.bitra.feature.diary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.model.DiaryEntry

@Composable
internal fun DiaryEditorRoute(
    onBack: () -> Unit,
    viewModel: DiaryEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnIntent by rememberUpdatedState(viewModel::onIntent)
    // 앱이 멈추거나 화면이 닫힐 때 기다리던 글을 바로 저장한다
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { currentOnIntent(DiaryEditorIntent.Flush) }
    DisposableEffect(viewModel) { onDispose { currentOnIntent(DiaryEditorIntent.Flush) } }
    DiaryEditorScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}

/**
 * 글 한 편 (2026-12-22): 위에는 그날 하루를 찍은 작은 탁상 달력, 아래에는 가까이 들여다본 줄 노트 한 쪽. 쓸 수 없는 날이면 읽기만 한다.
 * 키보드가 올라오거나 화면이 낮으면 달력을 치워 책장을 넓게 쓴다. 본문 글꼴은 고운돋움이다.
 */
@Composable
internal fun DiaryEditorScreen(
    state: DiaryEditorState,
    onIntent: (DiaryEditorIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DiaryTypography { DiaryEditorContent(state, onIntent, onBack, modifier) }
}

@Composable
private fun DiaryEditorContent(
    state: DiaryEditorState,
    onIntent: (DiaryEditorIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    Surface(
        color = Color.White,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.fillMaxSize(),
    ) {
        // 키보드 높이를 뺀 나머지 높이로 달력을 둘지 정한다
        BoxWithConstraints(modifier = Modifier.safeDrawingPadding().imePadding()) {
            val roomForCalendar = maxHeight >= CalendarMinHeight
            Column {
                EditorTopBar(canEdit = state.canEdit, isLoading = state.isLoading, onBack = onBack)
                AnimatedVisibility(visible = roomForCalendar) { DayCalendar(date = state.date) }
                if (!state.isLoading) {
                    BookPage(modifier = Modifier.weight(1f), scrolled = { scroll.value }) {
                        Text(
                            text = rememberLongDate(state.date),
                            style = PageText,
                            color = PressInk,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Page(state = state, scroll = scroll, onIntent = onIntent, modifier = Modifier.weight(1f))
                        PageFooter(state = state)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTopBar(canEdit: Boolean, isLoading: Boolean, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(horizontal = BarPadding)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        if (!isLoading) {
            Text(
                text = stringResource(if (canEdit) R.string.diary_button_write else R.string.diary_button_read),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

/** 책장의 글. 짧은 글이어도 종이 어디를 눌러도 쓸 수 있게 입력칸이 남은 높이를 채운다. */
@Composable
private fun Page(
    state: DiaryEditorState,
    scroll: ScrollState,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = PageText.copy(color = PressInk)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val page = Modifier.fillMaxWidth().heightIn(min = maxHeight)
        Box(modifier = Modifier.fillMaxSize().verticalScroll(scroll)) {
            if (state.canEdit) {
                BasicTextField(
                    value = state.text,
                    onValueChange = { onIntent(DiaryEditorIntent.ChangeText(it)) },
                    textStyle = style,
                    cursorBrush = SolidColor(BitraWalnut),
                    modifier = page,
                    decorationBox = { inner ->
                        if (state.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.diary_editor_hint),
                                style = PageText,
                                color = PressSoft,
                            )
                        }
                        inner()
                    },
                )
            } else {
                Text(text = state.text, style = style, modifier = page)
            }
        }
    }
}

/** 종이 맨 아래: 저장 상태와 글자 수. 아무것도 쓰지 않은 종이에는 저장 상태를 두지 않는다. */
@Composable
private fun PageFooter(state: DiaryEditorState) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(FooterHeight).padding(top = FooterGap),
    ) {
        val note = when {
            !state.canEdit -> stringResource(R.string.diary_editor_read_only)
            !state.saved -> stringResource(R.string.diary_editor_saving)
            state.text.isBlank() -> ""
            else -> stringResource(R.string.diary_editor_saved)
        }
        Text(text = note, style = MaterialTheme.typography.labelMedium, color = WalnutInk)
        if (state.canEdit) {
            Text(
                text = stringResource(R.string.diary_editor_count, state.text.length, DiaryEntry.MAX_LENGTH),
                style = MaterialTheme.typography.labelMedium,
                color = PressSoft,
            )
        }
    }
}

private val TopBarHeight = 56.dp
private val BarPadding = 10.dp
private val FooterGap = 8.dp
private val CalendarMinHeight = 560.dp
