package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.model.BeadDrop

/**
 * 구슬 한 알에 한 줄 메모를 쓰는 창 (2026-12-10 시안). 바닥 시트 대신 병 장면 위에 손으로 찢은 종이 한 장이 떠오르고,
 * 열리면 바로 키보드가 뜬다. 버튼은 "저장" 하나이고 닫기는 오른쪽 위 X 다. 키보드의 완료로도 저장한다.
 * 비워서 저장하면 메모가 지워진다.
 */
@Composable
internal fun BeadNoteSheet(
    form: BeadNoteForm,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(
        onDismissRequest = { onIntent(HabitDetailNoteIntent.CancelBeadNote) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BeadNoteContent(form = form, onIntent = onIntent, modifier = modifier)
    }
}

@Composable
private fun BeadNoteContent(
    form: BeadNoteForm,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    // 이미 남긴 메모를 고칠 때는 키보드를 띄우지 않는다. 새로 쓸 때만 바로 입력할 수 있게 한다 (2026-12-15)
    LaunchedEffect(Unit) { if (!form.isEditing) focusRequester.requestFocus() }
    Box(
        modifier = modifier
            .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
            .fillMaxWidth()
            .padding(horizontal = PaperMargin)
            .drawBehind { drawPaper(seed = PAPER_SEED, white = true) },
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp)) {
            Text(
                text = stringResource(
                    if (form.isEditing) R.string.habit_detail_note_edit_title else R.string.habit_detail_note_title,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = PaperInk,
                modifier = Modifier.padding(end = CloseGap),
            )
            NoteField(text = form.text, focusRequester = focusRequester, onIntent = onIntent)
            BitraButton(
                text = stringResource(R.string.habit_detail_note_save),
                onClick = { onIntent(HabitDetailNoteIntent.SaveBeadNote) },
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            )
        }
        BitraIconButton(
            icon = BitraIcon.Close,
            contentDescription = stringResource(R.string.habit_detail_note_close),
            onClick = { onIntent(HabitDetailNoteIntent.CancelBeadNote) },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp),
        )
    }
}

private val PaperMargin = 20.dp
private val CloseGap = 36.dp
private const val PAPER_SEED = 11

/** 밑줄 한 줄짜리 입력칸과 그 아래 안내·글자 수. */
@Composable
private fun NoteField(
    text: String,
    focusRequester: FocusRequester,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        BasicTextField(
            value = text,
            onValueChange = { onIntent(HabitDetailNoteIntent.TypeBeadNote(it)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = PaperInk, fontFamily = GowunDodum),
            cursorBrush = SolidColor(PaperInk),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onIntent(HabitDetailNoteIntent.SaveBeadNote) }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 10.dp)
                .focusRequester(focusRequester),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.habit_detail_note_placeholder),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = GowunDodum),
                            color = PaperInk.copy(alpha = HINT_ALPHA),
                        )
                    }
                    inner()
                }
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(PaperInk.copy(alpha = LINE_ALPHA)),
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.habit_detail_note_hint),
                style = MaterialTheme.typography.labelSmall,
                color = PaperInk.copy(alpha = HINT_ALPHA),
            )
            Text(
                text = "${text.length}/${BeadDrop.NOTE_MAX_LENGTH}",
                style = MaterialTheme.typography.labelSmall,
                color = PaperInk.copy(alpha = HINT_ALPHA),
            )
        }
    }
}

private const val HINT_ALPHA = 0.55f
private const val LINE_ALPHA = 0.7f
