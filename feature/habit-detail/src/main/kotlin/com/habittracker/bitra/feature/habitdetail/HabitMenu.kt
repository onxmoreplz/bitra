package com.habittracker.bitra.feature.habitdetail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.JarFormLine
import com.habittracker.bitra.core.designsystem.motion.pressFeedback
import com.habittracker.bitra.core.designsystem.motion.rememberPressFeedback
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
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        BitraRoundButton(
            symbol = stringResource(R.string.habit_detail_menu_symbol),
            contentDescription = stringResource(R.string.habit_detail_menu_description),
            onClick = { open = true },
            contentAlignment = Alignment.CenterEnd,
        )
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
            MenuRow(
                picture = R.drawable.menu_envelope,
                title = stringResource(R.string.habit_detail_menu_invite),
                onClick = { onChoose(HabitDetailSharedIntent.OpenInvite) },
            )
            JarFormLine()
        }
        MenuRow(
            picture = R.drawable.menu_pencil,
            title = stringResource(R.string.habit_detail_menu_edit),
            onClick = { onChoose(HabitDetailIntent.StartEditHabit) },
        )
        JarFormLine()
        if (shared) {
            MenuRow(
                picture = R.drawable.menu_arrow,
                title = stringResource(R.string.habit_detail_menu_leave),
                onClick = { onChoose(HabitDetailSharedIntent.AskLeave) },
                ink = DangerInk,
            )
        } else {
            MenuRow(
                picture = R.drawable.menu_basket,
                title = stringResource(R.string.habit_detail_menu_delete),
                onClick = { onChoose(HabitDetailIntent.AskDeleteHabit) },
                ink = DangerInk,
            )
        }
    }
}

/** 할 일 한 줄: 작은 실물 그림(`scripts/menu/render_menu_props.py`)과 마루부리 글자. */
@Composable
private fun MenuRow(
    @DrawableRes picture: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ink: Color = MaterialTheme.colorScheme.onBackground,
) {
    val interaction = remember { MutableInteractionSource() }
    val feedback = rememberPressFeedback(interaction.collectIsPressedAsState())
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .pressFeedback(feedback)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Image(painter = painterResource(picture), contentDescription = null, modifier = Modifier.size(52.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = ink)
    }
}

private val DangerInk = Color(0xFFA4513F)
