package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton

/**
 * 작성 완료를 묻는 창 (2026-12-22 요청). 글은 쓰는 동안 이미 자동 저장되므로 "계속 쓰기"를 눌러도 잃는 것이 없다.
 * 이미 쓴 글을 고쳤으면 고치기 전으로 되돌릴 수 있고, 모두 지웠으면 그날의 일기를 지울지 묻는다.
 */
@Composable
internal fun DiaryFinishDialog(state: DiaryEditorState, onIntent: (DiaryEditorIntent) -> Unit) {
    Dialog(onDismissRequest = { onIntent(DiaryEditorIntent.KeepWriting) }) {
        FixedFontScale { DiaryFinishCard(state = state, onIntent = onIntent) }
    }
}

@Composable
internal fun DiaryFinishCard(
    state: DiaryEditorState,
    onIntent: (DiaryEditorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val erased = state.isErased
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
            Text(
                text = stringResource(if (erased) R.string.diary_erase_title else R.string.diary_finish_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(if (erased) R.string.diary_erase_message else R.string.diary_finish_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 24.dp)) {
                BitraSecondaryButton(
                    text = stringResource(R.string.diary_finish_keep),
                    onClick = { onIntent(DiaryEditorIntent.KeepWriting) },
                    modifier = Modifier.weight(1f),
                )
                BitraButton(
                    text = stringResource(if (erased) R.string.diary_erase_confirm else R.string.diary_done),
                    onClick = { onIntent(DiaryEditorIntent.ConfirmFinish) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (state.canRevert) {
                RevertLink(onClick = { onIntent(DiaryEditorIntent.Revert) })
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun RevertLink(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .height(48.dp)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = stringResource(R.string.diary_revert),
            style = MaterialTheme.typography.labelLarge,
            color = WalnutInk,
        )
    }
}
