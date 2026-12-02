package com.habittracker.bitra.feature.habitdetail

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.habittracker.bitra.core.designsystem.component.BitraTextLink

/** 습관 삭제 확인. 지우면 되돌릴 수 없어서 바깥을 눌러도 취소로 처리한다. */
@Composable
internal fun DeleteHabitDialog(
    title: String,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(onDismissRequest = { onIntent(HabitDetailIntent.CancelDeleteHabit) }) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.habit_detail_delete_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.habit_detail_delete_message, title),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.End),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    BitraTextLink(
                        text = stringResource(R.string.habit_detail_delete_cancel),
                        onClick = { onIntent(HabitDetailIntent.CancelDeleteHabit) },
                    )
                    BitraTextLink(
                        text = stringResource(R.string.habit_detail_delete_confirm),
                        onClick = { onIntent(HabitDetailIntent.ConfirmDeleteHabit) },
                    )
                }
            }
        }
    }
}
