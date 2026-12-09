package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * 버튼이 하나뿐인 안내 얼럿 (2026-12-10). "병을 찾을 수 없어요" 처럼 사용자가 할 수 있는 일이 돌아가는 것뿐일 때 쓴다.
 * 바깥을 누르거나 뒤로 가기를 눌러도 [onDismiss] 로 같은 곳(기본은 [onConfirm])으로 보낸다. 막다른 화면을 만들지 않으려는 것이다.
 */
@Composable
fun BitraAlertDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = onConfirm,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(ALERT_CORNER),
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier,
        ) {
            Column(modifier = Modifier.padding(ALERT_PADDING)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                BitraButton(
                    text = confirmText,
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                )
            }
        }
    }
}

private val ALERT_CORNER = 24.dp
private val ALERT_PADDING = 24.dp
