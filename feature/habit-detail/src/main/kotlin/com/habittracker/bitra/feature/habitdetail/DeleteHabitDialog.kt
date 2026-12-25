package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.component.BitraConfirmDialog

/** 습관 삭제 확인. 지우면 되돌릴 수 없어서 바깥을 눌러도 취소로 처리한다. */
@Composable
internal fun DeleteHabitDialog(
    title: String,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BitraConfirmDialog(
        title = stringResource(R.string.habit_detail_delete_title),
        message = stringResource(R.string.habit_detail_delete_message, title),
        confirmText = stringResource(R.string.habit_detail_delete_confirm),
        dismissText = stringResource(R.string.habit_detail_delete_cancel),
        onConfirm = { onIntent(HabitDetailIntent.ConfirmDeleteHabit) },
        onDismiss = { onIntent(HabitDetailIntent.CancelDeleteHabit) },
        modifier = modifier,
    )
}
