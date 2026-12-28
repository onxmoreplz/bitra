package com.habittracker.bitra.feature.diary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.NightSystemBars
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.model.DiaryEntry

@Composable
internal fun DiaryEditorRoute(
    light: RoomLight,
    onBack: () -> Unit,
    viewModel: DiaryEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnIntent by rememberUpdatedState(viewModel::onIntent)
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                DiaryEditorSideEffect.Close -> currentOnBack()
            }
        }
    }
    // 글을 모두 지웠을 때만 시스템 뒤로 가기를 가로채 그날 일기를 지울지 묻는다
    BackHandler(enabled = state.asksBeforeFinishing) { currentOnIntent(DiaryEditorIntent.Leave) }
    // 앱이 멈추거나 화면이 닫힐 때 기다리던 글을 바로 저장한다
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { currentOnIntent(DiaryEditorIntent.Flush) }
    DisposableEffect(viewModel) { onDispose { currentOnIntent(DiaryEditorIntent.Flush) } }
    DiaryEditorScreen(state = state, onIntent = viewModel::onIntent, light = light)
    // 종이는 밤에도 밝다
    NightSystemBars(night = false)
}

/**
 * 글 한 편 (2026-12-28): 목록과 같은 종이 한 쪽에 큰 날짜와 글만 있다. 이미 쓴 글은 읽기 모드로 열려 키보드가 뜨지 않고, "수정"을
 * 누르면 편집 모드가 된다. "완료"나 뒤로 가기는 묻지 않고 저장하며, 글을 모두 지웠을 때만 묻는다. 본문 글꼴은 고운돋움이다.
 */
@Composable
internal fun DiaryEditorScreen(
    state: DiaryEditorState,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
    light: RoomLight = rememberCloseUpLight(null),
) {
    PaperScreen(light = light, modifier = modifier) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            PageHeader(state = state, onIntent = onIntent)
            if (!state.isLoading) {
                // 다른 글로 넘기면 맨 위부터 읽는다
                key(state.date) { PageBody(state = state, onIntent = onIntent, modifier = Modifier.weight(1f)) }
            }
        }
    }
    // 묻는 창은 종이 밖이라 밤에는 어둡다
    if (state.question != null) {
        DiaryTypography { DiaryQuestionDialog(question = state.question, onIntent = onIntent) }
    }
}

/**
 * 종이 위쪽 여백: 뒤로 가기, 편집 중이면 글자 수, 읽는 중이면 "수정", 쓰는 중이면 "완료".
 * 이미 쓴 글을 고쳤으면 "완료" 왼쪽에 "되돌리기"가 생긴다.
 */
@Composable
private fun PageHeader(state: DiaryEditorState, onIntent: (DiaryEditorIntent) -> Unit) {
    BitraScreenHeader(
        backDescription = stringResource(R.string.diary_back),
        onBack = { onIntent(DiaryEditorIntent.Leave) },
        middle = {
            if (state.isEditing) {
                Text(
                    text = stringResource(R.string.diary_editor_count, state.text.length, DiaryEntry.MAX_LENGTH),
                    style = MaterialTheme.typography.labelMedium,
                    color = PressSoft,
                )
            }
        },
        actions = {
            if (state.isEditing && state.canRevert) {
                BitraTextButton(
                    text = stringResource(R.string.diary_revert),
                    onClick = { onIntent(DiaryEditorIntent.AskRevert) },
                )
            }
            if (state.hasAction) {
                BitraTextButton(
                    text = stringResource(if (state.isEditing) R.string.diary_done else R.string.diary_edit),
                    onClick = {
                        onIntent(if (state.isEditing) DiaryEditorIntent.Finish else DiaryEditorIntent.StartEditing)
                    },
                )
            }
        },
    )
}

/** 날짜와 글. 함께 스크롤되어, 키보드가 올라와 자리가 좁아지면 날짜가 먼저 위로 물러난다. */
@Composable
private fun PageBody(
    state: DiaryEditorState,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val turning = if (state.isEditing) Modifier else Modifier.turnsPages(onIntent)
    BoxWithConstraints(modifier = modifier.fillMaxWidth().then(turning)) {
        // 짧은 글이어도 종이 어디를 눌러도 쓸 수 있게 입력칸이 남은 높이를 채운다
        val rest = (maxHeight - DateHeight).coerceAtLeast(0.dp)
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(modifier = Modifier.fillMaxWidth().height(DateHeight).padding(start = PageStart, end = TurnsEnd)) {
                BigDate(date = state.date, modifier = Modifier.padding(top = DateTop))
                if (!state.isEditing) {
                    PageTurns(state = state, onIntent = onIntent, modifier = Modifier.align(Alignment.CenterEnd))
                }
            }
            PageWords(
                state = state,
                onIntent = onIntent,
                modifier = Modifier.fillMaxWidth().heightIn(min = rest).pageSides().padding(bottom = WordsBottom),
            )
        }
    }
}

/** 종이의 글. 읽기 모드에서는 글만, 편집 모드에서는 같은 자리에 입력칸을 둔다. */
@Composable
private fun PageWords(
    state: DiaryEditorState,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isEditing -> BodyField(
            text = state.text,
            hint = writingHint(state.date, state.isToday),
            onIntent = onIntent,
            modifier = modifier,
        )
        state.text.isBlank() -> Text(
            text = stringResource(R.string.diary_empty_past),
            style = PageText,
            color = PressSoft,
            modifier = modifier,
        )
        // 길게 눌러 한 구절을 복사할 수 있다
        else -> SelectionContainer {
            Text(text = state.text, style = PageText, color = PressInk, modifier = modifier)
        }
    }
}

/** 편집 모드가 되면 바로 커서를 글 끝에 두고 키보드를 연다. */
@Composable
private fun BodyField(
    text: String,
    hint: String,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    BasicTextField(
        value = field,
        onValueChange = { typed ->
            val clipped = DiaryEntry.clip(typed.text)
            val changed = clipped != field.text
            field = if (clipped == typed.text) typed else typed.copy(text = clipped)
            if (changed) onIntent(DiaryEditorIntent.ChangeText(clipped))
        },
        textStyle = PageText.copy(color = PressInk),
        cursorBrush = SolidColor(BitraWalnut),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier.focusRequester(focus),
        decorationBox = { inner ->
            if (field.text.isEmpty()) {
                Text(text = hint, style = PageText, color = PressSoft)
            }
            inner()
        },
    )
}

/** 날짜가 차지하는 높이. 짧은 글이면 글이 화면의 위쪽 1/3 쯤에서 시작한다. */
private val DateHeight = 148.dp
private val DateTop = 18.dp
private val WordsBottom = 24.dp

/** 꺾쇠의 끝이 위의 글자 버튼 끝과 맞는다. */
private val TurnsEnd = 10.dp
