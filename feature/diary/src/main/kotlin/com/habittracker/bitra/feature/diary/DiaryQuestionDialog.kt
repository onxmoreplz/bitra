package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton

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
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = stringResource(if (reverting) R.string.diary_revert_title else R.string.diary_erase_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(if (reverting) R.string.diary_revert_message else R.string.diary_erase_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 24.dp)) {
                BitraSecondaryButton(
                    text = stringResource(R.string.diary_keep_writing),
                    onClick = { onIntent(DiaryEditorIntent.KeepWriting) },
                    modifier = Modifier.weight(1f),
                )
                BitraButton(
                    text = stringResource(if (reverting) R.string.diary_revert else R.string.diary_erase_confirm),
                    onClick = { onIntent(DiaryEditorIntent.Confirm) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
