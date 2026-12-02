package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.component.BitraMenu
import com.habittracker.bitra.core.designsystem.component.BitraMenuDivider
import com.habittracker.bitra.core.designsystem.component.BitraMenuItem
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton

/** 우측 상단 ⋯ 메뉴: 수정 / 삭제. 펼침 여부는 화면 안에서만 쓰는 값이라 State에 두지 않는다. */
@Composable
internal fun HabitMenu(
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        BitraRoundButton(
            symbol = stringResource(R.string.habit_detail_menu_symbol),
            contentDescription = stringResource(R.string.habit_detail_menu_description),
            onClick = { expanded = true },
            contentAlignment = Alignment.CenterEnd,
        )
        BitraMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            BitraMenuItem(
                text = stringResource(R.string.habit_detail_menu_edit),
                onClick = {
                    expanded = false
                    onIntent(HabitDetailIntent.StartEditHabit)
                },
            )
            BitraMenuDivider()
            BitraMenuItem(
                text = stringResource(R.string.habit_detail_menu_delete),
                destructive = true,
                onClick = {
                    expanded = false
                    onIntent(HabitDetailIntent.AskDeleteHabit)
                },
            )
        }
    }
}
