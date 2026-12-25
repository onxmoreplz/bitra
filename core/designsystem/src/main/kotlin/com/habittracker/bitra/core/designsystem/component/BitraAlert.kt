package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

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
        AlertCard(title = title, message = message, modifier = modifier) {
            BitraButton(text = confirmText, onClick = onConfirm, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * 물어보는 창 (2026-12-25, 화면마다 따로 그리던 것을 하나로). 왼쪽은 보조 버튼, 오른쪽은 주 버튼이다.
 * 바깥을 누르거나 뒤로 가면 [onDismissRequest] (기본은 왼쪽 버튼과 같다). [working] 이면 닫을 수 없고 주 버튼만 남는다.
 */
@Composable
fun BitraConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit = onDismiss,
    error: String? = null,
    working: Boolean = false,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnBackPress = !working, dismissOnClickOutside = !working),
    ) {
        BitraConfirmCard(
            title = title,
            message = message,
            confirmText = confirmText,
            dismissText = dismissText,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            modifier = modifier,
            error = error,
            working = working,
        )
    }
}

/** [BitraConfirmDialog] 의 내용. 창 없이 그려야 하는 곳(미리 보기, 다이어리의 창)에서만 직접 쓴다. */
@Composable
fun BitraConfirmCard(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    working: Boolean = false,
) {
    AlertCard(title = title, message = message, error = error, modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!working) {
                BitraSecondaryButton(text = dismissText, onClick = onDismiss, modifier = Modifier.weight(1f))
            }
            BitraButton(text = confirmText, onClick = onConfirm, loading = working, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AlertCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    actions: @Composable () -> Unit,
) {
    Surface(shape = RoundedCornerShape(ALERT_CORNER), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(modifier = Modifier.padding(ALERT_PADDING)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
            )
            if (error != null) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
            actions()
        }
    }
}

private val ALERT_CORNER = 24.dp
private val ALERT_PADDING = 24.dp

@Preview
@Composable
internal fun BitraConfirmCardPreview() {
    HabitTrackerTheme {
        BitraConfirmCard(
            title = "Turn on reminders?",
            message = "Android will ask for permission next.",
            confirmText = "Continue",
            dismissText = "Not now",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
