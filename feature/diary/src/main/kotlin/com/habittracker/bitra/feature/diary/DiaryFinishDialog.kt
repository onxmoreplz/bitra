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

/** 작성 완료를 묻는 창 (2026-12-22 요청). 글은 쓰는 동안 이미 자동 저장되므로 "계속 쓰기"를 눌러도 잃는 것이 없다. */
@Composable
internal fun DiaryFinishDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        FixedFontScale { DiaryFinishCard(onConfirm = onConfirm, onDismiss = onDismiss) }
    }
}

@Composable
internal fun DiaryFinishCard(onConfirm: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = stringResource(R.string.diary_finish_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.diary_finish_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 24.dp)) {
                BitraSecondaryButton(
                    text = stringResource(R.string.diary_finish_keep),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                BitraButton(
                    text = stringResource(R.string.diary_done),
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
