package com.habittracker.bitra.feature.habitdetail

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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.habittracker.bitra.core.designsystem.component.BitraDestructiveButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton

/**
 * "Leave this jar" 확인 (시안 31). 무엇이 남고 무엇을 가져가는지 먼저 알린다:
 * 내 구슬과 메모는 상대 병에 남고, 나는 내 구슬만 담긴 새 병을 받는다. 혼자 남은 병이면 서버에서 지워진다.
 * 떠나는 중에는 닫을 수 없다 (서버에서는 이미 떠났을 수 있다).
 */
@Composable
internal fun LeaveJarDialog(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val leave = state.leave ?: return
    val shared = state.shared
    // 개인 병으로 가져가는 것은 지금 병만이 아니라 이 병에 담은 내 구슬 전부다
    val myBeads = shared?.let { info -> state.drops.count { it.isActive && info.isMine(it) } } ?: 0
    val partner = shared?.partner?.takeIf { it.isActive }
    val leaving = leave == LeaveDialog.Leaving
    Dialog(
        onDismissRequest = { onIntent(HabitDetailSharedIntent.CancelLeave) },
        properties = DialogProperties(dismissOnBackPress = !leaving, dismissOnClickOutside = !leaving),
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.habit_detail_leave_title, state.title),
                    style = MaterialTheme.typography.titleMedium,
                )
                val stays = if (partner != null) {
                    pluralStringResource(R.plurals.habit_detail_leave_stays, myBeads, myBeads, partner.displayLabel())
                } else {
                    stringResource(R.string.habit_detail_leave_alone)
                }
                val copy = if (myBeads > 0) " " + stringResource(R.string.habit_detail_leave_own_jar) else ""
                Text(
                    text = stays + copy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (leave == LeaveDialog.Failed) {
                    Text(
                        text = stringResource(R.string.habit_detail_leave_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 24.dp)) {
                    if (!leaving) {
                        BitraSecondaryButton(
                            text = stringResource(R.string.habit_detail_delete_cancel),
                            onClick = { onIntent(HabitDetailSharedIntent.CancelLeave) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    BitraDestructiveButton(
                        text = stringResource(
                            if (leaving) R.string.habit_detail_leave_leaving else R.string.habit_detail_leave_confirm,
                        ),
                        onClick = { onIntent(HabitDetailSharedIntent.ConfirmLeave) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
