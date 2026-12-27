package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraSheetRow
import com.habittracker.bitra.core.designsystem.component.JarFormLine
import com.habittracker.bitra.core.designsystem.component.RoomInk
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import kotlinx.coroutines.launch

/**
 * 우측 상단 ⋯ 와 그것이 여는 시트 (2026-12-22, 버튼 아래에 뜨던 작은 메뉴를 바꿈).
 * 펼침 여부는 화면 안에서만 쓰는 값이라 State에 두지 않는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitMenu(
    shared: Boolean,
    canInvite: Boolean,
    light: RoomLight,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        RoomInk(light) {
            BitraRoundButton(
                symbol = stringResource(R.string.habit_detail_menu_symbol),
                contentDescription = stringResource(R.string.habit_detail_menu_description),
                onClick = { open = true },
                contentAlignment = Alignment.CenterEnd,
            )
        }
        if (open) {
            BitraSheet(onDismissRequest = { open = false }, sheetState = sheet) {
                HabitMenuContent(
                    shared = shared,
                    canInvite = canInvite,
                    // 시트가 내려간 뒤에 다음 화면을 연다
                    onChoose = { intent ->
                        scope.launch {
                            sheet.hide()
                            open = false
                            onIntent(intent)
                        }
                    },
                )
            }
        }
    }
}

/** 시트 안은 할 일만 둔다: 병 수정·병 삭제. 함께 채우는 병이면 (초대)·병 수정·나가기. */
@Composable
internal fun HabitMenuContent(
    shared: Boolean,
    canInvite: Boolean,
    onChoose: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp)) {
        // 함께 채우는 병: 빈자리가 있으면 초대, 지우기는 없다 (한 사람이 지우면 상대 기록도 사라지므로 떠나기만)
        if (canInvite) {
            BitraSheetRow(
                picture = R.drawable.menu_envelope,
                title = stringResource(R.string.habit_detail_menu_invite),
                onClick = { onChoose(HabitDetailSharedIntent.OpenInvite) },
            )
            JarFormLine()
        }
        BitraSheetRow(
            picture = R.drawable.menu_pencil,
            title = stringResource(R.string.habit_detail_menu_edit),
            onClick = { onChoose(HabitDetailIntent.StartEditHabit) },
        )
        JarFormLine()
        if (shared) {
            BitraSheetRow(
                picture = R.drawable.menu_arrow,
                title = stringResource(R.string.habit_detail_menu_leave),
                onClick = { onChoose(HabitDetailSharedIntent.AskLeave) },
                ink = DangerInk.now,
            )
        } else {
            BitraSheetRow(
                picture = R.drawable.menu_basket,
                title = stringResource(R.string.habit_detail_menu_delete),
                onClick = { onChoose(HabitDetailIntent.AskDeleteHabit) },
                ink = DangerInk.now,
            )
        }
    }
}

private val DangerInk = DayNight(Color(0xFFA4513F), NightTones.Red)
