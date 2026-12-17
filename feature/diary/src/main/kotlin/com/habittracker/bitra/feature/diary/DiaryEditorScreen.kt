package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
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
 * 글 한 편: 흰 종이에 아주 옅은 나무색 줄, 위에 얇은 오크 판자 띠. 오늘이면 쓰고, 지난 날이면 읽기만 한다.
 * 본문 글꼴은 고운돋움이다.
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
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.safeDrawingPadding().imePadding()) {
            BitraScreenHeader(
                backDescription = stringResource(R.string.diary_back),
                onBack = onBack,
                title = rememberLongDate(state.date),
                modifier = Modifier.padding(horizontal = SidePadding),
            )
            OakPlankStrip()
            if (!state.isLoading) {
                Box(modifier = Modifier.weight(1f)) {
                    Paper(state = state, onIntent = onIntent)
                }
                EditorFooter(state = state)
            }
        }
    }
}

@Composable
private fun Paper(state: DiaryEditorState, onIntent: (DiaryEditorIntent) -> Unit) {
    val textStyle = TextStyle(
        fontFamily = GowunDodum,
        fontSize = BodySize,
        lineHeight = LineHeightSp,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .drawBehind {
                // 아주 옅은 줄 종이: 글 한 줄 높이마다 가는 선
                val step = LineHeight.toPx()
                var y = step + RuleOffset.toPx()
                while (y < size.height) {
                    drawLine(PaperLine, Offset(SidePadding.toPx(), y), Offset(size.width - SidePadding.toPx(), y), 1f)
                    y += step
                }
            }
            .padding(horizontal = SidePadding, vertical = PaperPadding),
    ) {
        if (state.canEdit) {
            BasicTextField(
                value = state.text,
                onValueChange = { onIntent(DiaryEditorIntent.ChangeText(it)) },
                textStyle = textStyle,
                cursorBrush = SolidColor(WalnutInk),
                modifier = Modifier.fillMaxWidth().heightIn(min = MinInputHeight),
                decorationBox = { inner ->
                    if (state.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.diary_editor_hint),
                            style = textStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
        } else {
            Text(text = state.text, style = textStyle, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun EditorFooter(state: DiaryEditorState) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = SidePadding, vertical = FooterPadding),
    ) {
        val note = when {
            !state.canEdit -> stringResource(R.string.diary_editor_read_only)
            state.saved -> stringResource(R.string.diary_editor_saved)
            else -> stringResource(R.string.diary_editor_saving)
        }
        Text(text = note, style = MaterialTheme.typography.labelMedium, color = WalnutInk)
        if (state.canEdit) {
            Text(
                text = stringResource(R.string.diary_editor_count, state.text.length, DiaryEntry.MAX_LENGTH),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val SidePadding = 24.dp
private val PaperPadding = 16.dp
private val FooterPadding = 10.dp
private val MinInputHeight = 240.dp
private val BodySize = 17.sp
private val LineHeight = 32.dp
private val LineHeightSp = 32.sp
private val RuleOffset = (-6).dp
