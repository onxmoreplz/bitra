package com.habittracker.bitra.feature.diary

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraConfirmCard

/**
 * 글을 잃을 수 있을 때만 묻는 창 (2026-12-23: 매번 묻던 "작성을 완료할까요?"를 없앴다): 이미 쓴 글을 모두 지우고 끝낼 때와
 * 고치기 전으로 되돌릴 때.
 */
@Composable
internal fun DiaryQuestionDialog(question: DiaryQuestion, onIntent: (DiaryEditorIntent) -> Unit) {
    Dialog(onDismissRequest = { onIntent(DiaryEditorIntent.KeepWriting) }) {
        FixedFontScale { DiaryQuestionCard(question = question, onIntent = onIntent) }
    }
}

@Composable
internal fun DiaryQuestionCard(
    question: DiaryQuestion,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reverting = question == DiaryQuestion.Revert
    BitraConfirmCard(
        title = stringResource(if (reverting) R.string.diary_revert_title else R.string.diary_erase_title),
        message = stringResource(if (reverting) R.string.diary_revert_message else R.string.diary_erase_message),
        confirmText = stringResource(if (reverting) R.string.diary_revert else R.string.diary_erase_confirm),
        dismissText = stringResource(R.string.diary_keep_writing),
        onConfirm = { onIntent(DiaryEditorIntent.Confirm) },
        onDismiss = { onIntent(DiaryEditorIntent.KeepWriting) },
        modifier = modifier,
    )
}
