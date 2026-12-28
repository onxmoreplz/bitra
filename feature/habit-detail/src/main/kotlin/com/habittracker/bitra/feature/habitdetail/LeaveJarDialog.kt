package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.component.BitraConfirmDialog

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
    val stays = if (partner != null) {
        pluralStringResource(R.plurals.habit_detail_leave_stays, myBeads, myBeads, partner.displayLabel())
    } else {
        stringResource(R.string.habit_detail_leave_alone)
    }
    val copy = if (myBeads > 0) "\n" + stringResource(R.string.habit_detail_leave_own_jar) else ""
    BitraConfirmDialog(
        title = stringResource(R.string.habit_detail_leave_title, state.title),
        message = stays + copy,
        confirmText = stringResource(
            if (leaving) R.string.habit_detail_leave_leaving else R.string.habit_detail_leave_confirm,
        ),
        dismissText = stringResource(R.string.habit_detail_delete_cancel),
        onConfirm = { onIntent(HabitDetailSharedIntent.ConfirmLeave) },
        onDismiss = { onIntent(HabitDetailSharedIntent.CancelLeave) },
        modifier = modifier,
        error = if (leave == LeaveDialog.Failed) stringResource(R.string.habit_detail_leave_failed) else null,
        working = leaving,
    )
}
