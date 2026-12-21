package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import java.time.YearMonth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.theme.GowunDodum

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
 * 글 한 편 (2026-12-21 시안 "일기 작성"): 위에 탁상 달력, 아래에 점 노트. 오늘이면 쓰고, 지난 날이면 읽기만 한다.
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
            EditorTopBar(
                canEdit = state.canEdit,
                onBack = onBack,
                onDone = {
                    onIntent(DiaryEditorIntent.Flush)
                    onBack()
                },
            )
            HorizontalDivider(color = PaperLine)
            if (!state.isLoading) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    DeskCalendar(
                        month = YearMonth.from(state.date),
                        today = state.today,
                        selected = state.date,
                        written = remember(state.dotted) { WrittenDays(state.dotted) },
                        modifier = Modifier.padding(top = SectionGap),
                    )
                    Paper(state = state, onIntent = onIntent)
                }
            }
        }
    }
}

/** 위쪽 줄 (2026-12-21 시안): 뒤로 가기, 가운데 "일기 작성"(지난 날은 "일기 보기"), 오른쪽 "완료"(쓸 수 있을 때만). */
@Composable
private fun EditorTopBar(canEdit: Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(TopBarHeight).padding(horizontal = SidePadding / 2)) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = stringResource(if (canEdit) R.string.diary_editor_title_write else R.string.diary_button_read),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
        if (canEdit) {
            Text(
                text = stringResource(R.string.diary_editor_done),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = BitraWalnut,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clickable(role = Role.Button, onClick = onDone)
                    .padding(horizontal = SidePadding / 2, vertical = DonePadding),
            )
        }
    }
}

/** 점 노트 한 장: 날짜 제목, 줄마다 점선이 받치는 본문, 아래에 저장 상태와 글자 수. */
@Composable
private fun Paper(state: DiaryEditorState, onIntent: (DiaryEditorIntent) -> Unit) {
    val textStyle = TextStyle(
        fontFamily = GowunDodum,
        fontSize = BodySize,
        lineHeight = LineHeightSp,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Column(modifier = Modifier.padding(horizontal = SidePadding).padding(top = SectionGap, bottom = SidePadding)) {
        DiaryNotebook {
            Text(
                text = rememberLongDate(state.date),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = WalnutInk,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = SectionGap / 2)
                    .heightIn(min = MinInputHeight)
                    .drawBehind { dashedRules(LineHeightSp.toPx(), RuleLift.toPx()) },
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
            EditorFooter(state = state)
        }
    }
}

@Composable
private fun EditorFooter(state: DiaryEditorState) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = SectionGap / 2),
    ) {
        val note = when {
            !state.canEdit -> stringResource(R.string.diary_editor_read_only)
            state.saved -> stringResource(R.string.diary_editor_saved)
            else -> stringResource(R.string.diary_editor_saving)
        }
        Text(text = note, style = MaterialTheme.typography.labelMedium, color = WalnutInk)
        if (state.canEdit) {
            Text(
                text = stringResource(R.string.diary_editor_chars, state.text.length),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val SidePadding = 24.dp
private val SectionGap = 16.dp
private val TopBarHeight = 56.dp
private val DonePadding = 12.dp
private val MinInputHeight = 150.dp
private val BodySize = 17.sp
private val LineHeightSp = 30.sp
private val RuleLift = 6.dp
