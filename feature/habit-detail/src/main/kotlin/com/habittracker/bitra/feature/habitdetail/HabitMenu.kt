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
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraMenu
import com.habittracker.bitra.core.designsystem.component.BitraMenuDivider
import com.habittracker.bitra.core.designsystem.component.BitraMenuItem
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton

/** 우측 상단 ⋯ 메뉴: (초대) / 수정 / 삭제(개인 병만). 펼침 여부는 화면 안에서만 쓰는 값이라 State에 두지 않는다. */
@Composable
internal fun HabitMenu(
    shared: Boolean,
    canInvite: Boolean,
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
            // 함께 채우는 병: 빈자리가 있으면 초대, 지우기는 없다 (한 사람이 지우면 상대 기록도 사라지므로 떠나기만)
            if (canInvite) {
                BitraMenuItem(
                    text = stringResource(R.string.habit_detail_menu_invite),
                    onClick = {
                        expanded = false
                        onIntent(HabitDetailSharedIntent.OpenInvite)
                    },
                )
            }
            BitraMenuItem(
                text = stringResource(R.string.habit_detail_menu_edit),
                icon = BitraIcon.Edit,
                onClick = {
                    expanded = false
                    onIntent(HabitDetailIntent.StartEditHabit)
                },
            )
            if (shared) {
                BitraMenuDivider()
                BitraMenuItem(
                    text = stringResource(R.string.habit_detail_menu_leave),
                    destructive = true,
                    onClick = {
                        expanded = false
                        onIntent(HabitDetailSharedIntent.AskLeave)
                    },
                )
            } else {
                BitraMenuDivider()
                BitraMenuItem(
                    text = stringResource(R.string.habit_detail_menu_delete),
                    icon = BitraIcon.Trash,
                    destructive = true,
                    onClick = {
                        expanded = false
                        onIntent(HabitDetailIntent.AskDeleteHabit)
                    },
                )
            }
        }
    }
}
